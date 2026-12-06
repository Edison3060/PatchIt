, eligible AS (
    SELECT t.*, b.start_at, b.end_at
    FROM tickets t
    JOIN bounds b ON b.tenant_id = t.tenant_id
    WHERE t.population_kind = 'ELIGIBLE'
), latest_transition AS (
    SELECT DISTINCT ON (t.tenant_id, t.ticket_id)
           t.tenant_id, t.ticket_id, e.to_state, e.revision_after, e.request_id
    FROM eligible t
    JOIN resolve.audit_events e
      ON e.tenant_id = t.tenant_id AND e.ticket_id = t.ticket_id
     AND e.event_type = 'TICKET_STATE_CHANGED' AND e.revision_after IS NOT NULL
     AND e.occurred_at >= t.created_at AND e.occurred_at < t.end_at
    ORDER BY t.tenant_id, t.ticket_id, e.revision_after DESC, e.occurred_at DESC, e.event_id DESC
), states AS (
    SELECT t.*, coalesce(a.to_state, 'TRIAGE') AS state_at_cutoff,
           coalesce(a.revision_after, 0) AS revision_at_cutoff, a.request_id AS state_request
    FROM eligible t
    LEFT JOIN latest_transition a USING (tenant_id, ticket_id)
), verified AS (
    SELECT t.tenant_id, t.ticket_id, v.verification_id, v.ticket_revision, v.recorded_at, t.start_at
    FROM eligible t
    JOIN resolve.verifications v
      ON v.tenant_id = t.tenant_id AND v.ticket_id = t.ticket_id
     AND v.outcome = 'PASSED' AND v.recorded_at >= t.created_at AND v.recorded_at < t.end_at
    JOIN resolve.audit_events e
      ON e.tenant_id = v.tenant_id AND e.ticket_id = v.ticket_id AND e.request_id = v.verification_id
     AND e.actor_principal_id = v.verifier_id AND e.revision_after = v.ticket_revision
     AND e.event_type = 'TICKET_STATE_CHANGED' AND e.from_state = 'AWAITING_RETEST' AND e.to_state = 'RESOLVED'
     AND e.occurred_at >= t.created_at AND e.occurred_at < t.end_at
), period_closures AS (
    SELECT tenant_id, ticket_id, max(recorded_at) AS recorded_at
    FROM verified
    WHERE recorded_at >= start_at
    GROUP BY tenant_id, ticket_id
), classified AS (
    SELECT t.*, closure.recorded_at IS NULL AS is_open, activity.recorded_at AS closed_in_period,
           EXISTS (
               SELECT 1
               FROM resolve.ticket_recurrences r
               JOIN resolve.audit_events e
                 ON e.tenant_id = r.tenant_id AND e.ticket_id = r.ticket_id AND e.event_id = r.audit_event_id
                AND e.event_type = 'TICKET_STATE_CHANGED' AND e.from_state = 'RESOLVED' AND e.to_state = 'IN_PROGRESS'
                AND e.revision_after = r.ticket_revision AND e.request_id = r.occurrence_id
               WHERE r.tenant_id = t.tenant_id AND r.ticket_id = t.ticket_id
                 AND e.occurred_at >= greatest(t.start_at, t.created_at) AND e.occurred_at < t.end_at
           ) AS reopened,
           EXISTS (
               SELECT 1 FROM resolve.sla_history s
               WHERE s.tenant_id = t.tenant_id AND s.ticket_id = t.ticket_id AND s.kind = 'BREACHED' AND s.due_at = t.due_at
                 AND s.recorded_at >= greatest(t.start_at, t.created_at) AND s.recorded_at < t.end_at
           ) AS observed_breach,
           EXISTS (
               SELECT 1 FROM resolve.risk_acceptances r
               WHERE r.tenant_id = t.tenant_id AND r.ticket_id = t.ticket_id
                 AND r.ticket_revision = t.revision_at_cutoff
                 AND r.approved_at >= t.created_at AND r.approved_at < t.end_at AND r.expires_at >= t.end_at
           ) AS accepted_risk
    FROM states t
    LEFT JOIN verified closure
      ON closure.tenant_id = t.tenant_id AND closure.ticket_id = t.ticket_id
     AND closure.ticket_revision = t.revision_at_cutoff AND closure.verification_id = t.state_request
     AND t.state_at_cutoff = 'RESOLVED'
    LEFT JOIN period_closures activity ON activity.tenant_id = t.tenant_id AND activity.ticket_id = t.ticket_id
), summary AS (
    SELECT count(*) FILTER (WHERE is_open) AS open_tickets,
           count(closed_in_period) AS verified_closed,
           count(*) FILTER (WHERE reopened) AS reopened,
           count(*) FILTER (WHERE observed_breach) AS observed_breaches,
           count(*) FILTER (WHERE due_at IS NULL) AS unknown_due,
           count(*) FILTER (WHERE is_open AND accepted_risk) AS accepted_risks,
           count(DISTINCT asset_id) FILTER (WHERE is_open) AS exposed_assets,
           count(*) FILTER (WHERE is_open AND state_at_cutoff = 'RESOLVED') AS unverified_resolutions,
           floor(avg(extract(epoch FROM closed_in_period - created_at)))::bigint AS mttr_seconds,
           count(*) FILTER (WHERE is_open AND severity = 'CRITICAL') AS critical,
           count(*) FILTER (WHERE is_open AND severity = 'HIGH') AS high,
           count(*) FILTER (WHERE is_open AND severity = 'MEDIUM') AS medium,
           count(*) FILTER (WHERE is_open AND severity = 'LOW') AS low,
           count(*) FILTER (WHERE is_open AND severity = 'INFO') AS info
    FROM classified
)
SELECT * FROM asset_population CROSS JOIN ticket_population CROSS JOIN summary
