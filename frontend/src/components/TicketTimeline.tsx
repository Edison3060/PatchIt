import type { TimelineEvent } from '../lib/tickets';

const titles: Record<TimelineEvent['kind'], string> = {
  TICKET_CREATED: 'Ticket created',
  TICKET_STATE_CHANGED: 'State changed',
  TICKET_ACTIVITY_ADDED: 'Activity recorded',
  WORK_NOTE: 'Work note',
  PROPOSED_FIX: 'Proposed fix',
  ATTACHMENT_METADATA: 'Attachment recorded',
  RETEST_REQUESTED: 'Independent retest requested',
  INDEPENDENT_VERIFICATION: 'Independent verification',
  RISK_EXCEPTION_RECORDED: 'Risk exception recorded'
};

export default function TicketTimeline({ events }: { events: TimelineEvent[] }) {
  return <section aria-labelledby="audit-title">
    <h3 id="audit-title">Ticket audit</h3>
    {events.length === 0 && <p>No audit events recorded.</p>}
    <ol className="ticket-timeline">
      {events.map(event => <li key={event.eventId}>
        <strong>{titles[event.kind]}</strong>
        {' · '}<time dateTime={event.occurredAt}>{event.occurredAt}</time>
        {event.fromState && event.toState && <p>{event.fromState.replaceAll('_', ' ')} → {event.toState.replaceAll('_', ' ')}</p>}
        {event.verificationOutcome && <p>Retest outcome: {event.verificationOutcome.toLowerCase()}</p>}
        {event.noteText && <p className="ticket-note">{event.noteText}</p>}
        {event.attachmentName && <p>{event.attachmentName} ({event.attachmentSizeBytes} bytes). Download unavailable.</p>}
      </li>)}
    </ol>
  </section>;
}
