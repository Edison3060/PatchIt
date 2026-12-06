WITH bounds AS (
    SELECT CAST(:tenant AS uuid) AS tenant_id,
           CAST(:start AS timestamptz) AS start_at,
           CAST(:cutoff AS timestamptz) AS end_at
), assets AS (
    SELECT a.tenant_id, a.asset_id,
           CASE WHEN a.external_key IS NULL THEN 'UNENROLLED'
                WHEN d.retired_at < b.end_at THEN 'RETIRED'
                ELSE 'ELIGIBLE' END AS population_kind
    FROM bounds b
    JOIN resolve.assets a ON a.tenant_id = b.tenant_id AND a.created_at < b.end_at
    LEFT JOIN resolve.asset_retirements d ON d.tenant_id = a.tenant_id AND d.asset_id = a.asset_id
), tickets AS (
    SELECT t.tenant_id, t.ticket_id, t.asset_id, t.created_at, t.source_finding_id,
           r.severity, r.due_at,
           CASE WHEN a.population_kind <> 'ELIGIBLE' THEN 'EXCLUDED_ASSET'
                WHEN r.source_finding_id IS NULL THEN 'UNBOUND'
                ELSE 'ELIGIBLE' END AS population_kind
    FROM bounds b
    JOIN resolve.tickets t ON t.tenant_id = b.tenant_id AND t.created_at < b.end_at
    JOIN assets a ON a.tenant_id = t.tenant_id AND a.asset_id = t.asset_id
    LEFT JOIN resolve.asset_finding_links l
      ON l.tenant_id = t.tenant_id AND l.asset_id = t.asset_id AND l.import_batch_id = t.import_batch_id
     AND l.source_finding_id = t.source_finding_id AND l.asset_ref = t.binding_asset_ref AND l.reviewed_at < b.end_at
    LEFT JOIN resolve.source_import_records r
      ON r.tenant_id = l.tenant_id AND r.import_batch_id = l.import_batch_id AND r.source_issuer = t.source_issuer
     AND r.source_finding_id = l.source_finding_id AND r.asset_ref = l.asset_ref AND r.received_at < b.end_at
), asset_population AS (
    SELECT count(*) FILTER (WHERE population_kind = 'ELIGIBLE') AS asset_population,
           count(*) FILTER (WHERE population_kind = 'UNENROLLED') AS excluded_unenrolled_assets,
           count(*) FILTER (WHERE population_kind = 'RETIRED') AS excluded_retired_assets
    FROM assets
), ticket_population AS (
    SELECT count(*) FILTER (WHERE population_kind = 'ELIGIBLE') AS ticket_population,
           count(*) FILTER (WHERE population_kind = 'UNBOUND') AS excluded_unbound_tickets,
           count(*) FILTER (WHERE population_kind = 'EXCLUDED_ASSET') AS excluded_asset_tickets
    FROM tickets
)
