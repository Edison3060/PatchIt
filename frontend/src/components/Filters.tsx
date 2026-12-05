import { useId, useState, type FormEvent } from 'react';
import { type InventoryFilters } from '../lib/inventory';
import { ticketStates, ticketUuid } from '../lib/tickets';

type Props = {
  kind: 'assets' | 'tickets';
  initial: InventoryFilters;
  busy: boolean;
  onApply: (filters: InventoryFilters) => void;
};

export default function Filters({ kind, initial, busy, onApply }: Props) {
  const id = useId();
  const [draft, setDraft] = useState(initial);
  const [error, setError] = useState('');

  function submit(event: FormEvent) {
    event.preventDefault();
    if (busy) return;
    const team = draft.team.trim().toLowerCase();
    if (team && !ticketUuid(team)) {
      setError('Enter a valid owner team ID.');
      return;
    }
    setError('');
    onApply({ ...draft, team });
  }

  return <form className="inventory-filters" onSubmit={submit}>
    <label htmlFor={id + '-search'}>Search {kind}</label>
    <input id={id + '-search'} type="search" value={draft.q} maxLength={120}
      onChange={event => setDraft({ ...draft, q: event.target.value })} />
    <label htmlFor={id + '-team'}>Owner team ID</label>
    <input id={id + '-team'} value={draft.team} maxLength={36}
      onChange={event => { setDraft({ ...draft, team: event.target.value }); setError(''); }}
      aria-invalid={!!error} aria-describedby={error ? id + '-team-error' : undefined} />
    {error && <p id={id + '-team-error'} role="alert">{error}</p>}
    <label htmlFor={id + '-state'}>Ticket state</label>
    <select id={id + '-state'} value={draft.state}
      onChange={event => setDraft({ ...draft, state: event.target.value as InventoryFilters['state'] })}>
      <option value="">Any state</option>
      {ticketStates.map(state => <option key={state} value={state}>{state.replaceAll('_', ' ')}</option>)}
    </select>
    <label htmlFor={id + '-order'}>Sort by ID</label>
    <select id={id + '-order'} value={draft.order}
      onChange={event => setDraft({ ...draft, order: event.target.value === 'DESC' ? 'DESC' : 'ASC' })}>
      <option value="ASC">Ascending</option>
      <option value="DESC">Descending</option>
    </select>
    <button type="submit" aria-disabled={busy}>Apply filters</button>
  </form>;
}
