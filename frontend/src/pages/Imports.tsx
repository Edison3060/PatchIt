import { parseImportPreview } from '../api/import-preview';

const labels = { MATCHED: 'Matched', UNMATCHED: 'Needs asset review', AMBIGUOUS: 'Conflicting asset bindings' };

export default function Imports({ response }: { response: unknown }) {
  let preview;
  try {
    preview = parseImportPreview(response);
  } catch {
    return <section className="status" role="alert">
      <h1>Import preview unavailable</h1>
      <p>Request a fresh preview before reviewing this file.</p>
    </section>;
  }

  if (preview.status === 'REJECTED') {
    return <section className="status" role="alert">
      <h1>File rejected</h1>
      <p>{preview.code === 'INVALID_FILE'
        ? 'Check the export format and request a fresh JudgeIt file.'
        : 'Check that the export is authorized for this PatchIt workspace.'}</p>
    </section>;
  }

  return <section className="status" aria-labelledby="import-preview-title">
    <h1 id="import-preview-title">Import preview</h1>
    <p>Source {preview.sourceIssuer} · Export {preview.exportId}</p>
    <dl>
      <dt>Matched</dt><dd>{preview.accepted}</dd>
      <dt>Needs asset review</dt><dd>{preview.skipped}</dd>
      <dt>Conflicts</dt><dd>{preview.conflicts}</dd>
      <dt>Distinct ticket candidates</dt><dd>{preview.ticketCandidateCount}</dd>
    </dl>
    <table>
      <caption>Source findings</caption>
      <thead><tr><th scope="col">Finding</th><th scope="col">Source logs</th>
        <th scope="col">Status</th><th scope="col">Asset</th></tr></thead>
      <tbody>{preview.findings.map((finding, index) => <tr key={`${finding.sourceFindingId}/${index}`}>
        <td>{finding.sourceFindingId}</td>
        <td>{finding.sourceLogIds.length ? finding.sourceLogIds.join(', ') : 'None supplied'}</td>
        <td>{labels[finding.status]}</td>
        <td>{finding.assetId ?? 'Unresolved'}</td>
      </tr>)}</tbody>
    </table>
  </section>;
}
