import { useCallback, useEffect, useState, type ChangeEvent } from 'react';
import {
  createAsset,
  createTicket,
  linkImportToAsset,
  listAssets,
  listImports,
  uploadImportJson,
  type AssetRow,
  type ImportsOverview,
  type StagedRecordRow,
} from '../api/client.ts';
import type { AuthSession } from '../api/session.ts';

type Props = {
  base: string;
  session: AuthSession;
  onNavigateBoard: () => void;
};

export default function ImportsWorkspace({ base, session, onNavigateBoard }: Props) {
  const [data, setData] = useState<ImportsOverview>({ batches: [], records: [] });
  const [assets, setAssets] = useState<AssetRow[]>([]);
  const [selectedAssetByKey, setSelectedAssetByKey] = useState<Record<string, string>>({});
  const [loading, setLoading] = useState(true);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');
  const [notice, setNotice] = useState('');

  const refresh = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const [imp, assetRows] = await Promise.all([listImports(base), listAssets(base)]);
      setData(imp);
      setAssets(assetRows.filter(a => !a.retired));
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Unable to load imports.');
    } finally {
      setLoading(false);
    }
  }, [base]);

  useEffect(() => {
    void refresh();
  }, [refresh]);

  async function handleFileUpload(event: ChangeEvent<HTMLInputElement>) {
    const file = event.target.files?.[0];
    if (!file) return;
    setBusy(true);
    setError('');
    setNotice('');
    try {
      const text = await file.text();
      const result = await uploadImportJson(base, text);
      setNotice(
        result.replayed
          ? `Batch already imported (${result.stagedRecordCount} staged finding(s)).`
          : `Imported ${result.stagedRecordCount} remediation finding(s) from Rescore.`,
      );
      await refresh();
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Unable to import JSON file.');
    } finally {
      setBusy(false);
      event.target.value = '';
    }
  }

  async function handleQuickEnrollAndLink(rec: StagedRecordRow) {
    setBusy(true);
    setError('');
    setNotice('');
    try {
      const key = `${rec.importBatchId}:${rec.sourceFindingId}:${rec.assetRef}`;
      let assetId = selectedAssetByKey[key];
      if (!assetId) {
        const existing = assets.find(a => a.externalKey === rec.assetRef);
        if (existing) {
          assetId = existing.assetId;
        } else {
          const safeKey = rec.assetRef.replace(/[^A-Za-z0-9._:-]/g, '-').slice(0, 64) || 'asset-1';
          const created = await createAsset(base, {
            externalKey: safeKey,
            displayLabel: rec.assetRef,
            environment: 'PROD',
            classification: 'INTERNAL',
          });
          assetId = created.assetId;
        }
      }
      await linkImportToAsset(base, rec.importBatchId, {
        assetId,
        sourceFindingId: rec.sourceFindingId,
        assetRef: rec.assetRef,
      });
      setNotice(`Linked finding ${rec.sourceFindingId.slice(0, 8)} to asset.`);
      await refresh();
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Unable to link asset.');
    } finally {
      setBusy(false);
    }
  }

  async function handleCreateTicket(rec: StagedRecordRow) {
    if (!rec.linkedAssetId) return;
    setBusy(true);
    setError('');
    setNotice('');
    try {
      const ticket = await createTicket(base, {
        assetId: rec.linkedAssetId,
        importBatchId: rec.importBatchId,
        sourceFindingId: rec.sourceFindingId,
        assetRef: rec.assetRef,
      });
      setNotice(`Ticket ${ticket.ticketId.slice(0, 8)} is now in ${ticket.state}.`);
      await refresh();
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Unable to create ticket.');
    } finally {
      setBusy(false);
    }
  }

  return (
    <div className="flex flex-col gap-6">
      <section className="panel">
        <p className="eyebrow">RESCORE → RESOLVE HANDOFF</p>
        <h1 className="text-xl font-bold text-text-strong mb-1">Import Rescore Remediation Bundle</h1>
        <p className="text-sm text-text-muted mb-4">
          Upload a <code className="font-mono text-xs bg-bg-inset px-1.5 py-0.5 rounded">rescore-remediation/1</code>{' '}
          JSON file exported from Rescore. Your Resolve Tenant UUID:{' '}
          <code className="font-mono text-xs bg-bg-inset px-1.5 py-0.5 rounded select-all">{session.tenantId}</code>
        </p>

        {notice && <p role="status" className="notice-success text-sm mb-4">{notice}</p>}
        {error && <p role="alert" className="notice-error text-sm mb-4">{error}</p>}

        <label className="flex flex-col items-center justify-center border-2 border-dashed border-border-default rounded-xl p-6 bg-bg-app hover:border-primary transition-colors cursor-pointer">
          <span className="text-sm font-semibold text-text-strong mb-1">
            {busy ? 'Processing import…' : 'Choose Rescore Remediation JSON file'}
          </span>
          <span className="text-xs text-text-muted">Accepts .json up to 1 MB</span>
          <input
            type="file"
            accept=".json,application/json"
            disabled={busy}
            onChange={(e) => { void handleFileUpload(e); }}
            className="sr-only"
          />
        </label>
      </section>

      <section className="panel">
        <div className="flex flex-wrap items-center justify-between gap-2 mb-4">
          <div>
            <h2 className="text-base font-semibold text-text-strong m-0">Staged Findings & Asset Matching</h2>
            <p className="text-xs text-text-muted mt-0.5 m-0">
              Match each imported finding to an enrolled asset, then create a remediation ticket.
            </p>
          </div>
          <button
            type="button"
            onClick={onNavigateBoard}
            className="px-3 py-1.5 rounded-lg text-xs font-semibold border border-border-default bg-bg-canvas text-text-strong hover:bg-bg-inset"
          >
            Go to Board →
          </button>
        </div>

        {loading ? (
          <p role="status" className="text-sm text-text-muted">Loading staged findings…</p>
        ) : data.records.length === 0 ? (
          <p role="status" className="text-sm text-text-muted">
            No imported findings yet. Upload a Rescore JSON bundle above.
          </p>
        ) : (
          <div className="flex flex-col gap-3">
            {data.records.map((rec) => {
              const key = `${rec.importBatchId}:${rec.sourceFindingId}:${rec.assetRef}`;
              return (
                <div
                  key={key}
                  className="rounded-xl border border-border-subtle bg-bg-canvas p-4 flex flex-wrap items-center justify-between gap-4"
                >
                  <div className="min-w-0 flex-1">
                    <div className="flex flex-wrap items-center gap-2">
                      <span className="text-xs font-bold uppercase px-2 py-0.5 rounded bg-danger-soft text-danger">
                        {rec.severity} ({rec.cvssScore})
                      </span>
                      <span className="font-mono text-xs text-text-strong font-semibold">{rec.assetRef}</span>
                      <span className="text-xs text-text-muted font-mono">
                        Finding {rec.sourceFindingId.slice(0, 8)}
                      </span>
                    </div>
                    <p className="text-xs text-text-muted mt-1 m-0">
                      Issuer: <code className="font-mono">{rec.sourceIssuer}</code>
                      {rec.dueAt ? ` · Due ${new Date(rec.dueAt).toLocaleDateString()}` : ''}
                      {rec.linkedAssetLabel ? ` · Linked to ${rec.linkedAssetLabel}` : ''}
                    </p>
                  </div>

                  <div className="flex flex-wrap items-center gap-2 shrink-0">
                    {!rec.linkedAssetId ? (
                      <>
                        {assets.length > 0 && (
                          <select
                            aria-label={`Select asset for ${rec.assetRef}`}
                            value={selectedAssetByKey[key] ?? ''}
                            onChange={(e) =>
                              setSelectedAssetByKey(prev => ({ ...prev, [key]: e.target.value }))
                            }
                            className="bg-bg-canvas border border-border-default rounded-lg px-2.5 py-1.5 text-xs text-text-strong"
                          >
                            <option value="">Auto-enroll "{rec.assetRef}"</option>
                            {assets.map(a => (
                              <option key={a.assetId} value={a.assetId}>
                                {a.displayLabel} ({a.externalKey})
                              </option>
                            ))}
                          </select>
                        )}
                        <button
                          type="button"
                          disabled={busy}
                          onClick={() => { void handleQuickEnrollAndLink(rec); }}
                          className="px-3 py-1.5 rounded-lg text-xs font-semibold bg-primary text-white hover:bg-primary-hover disabled:opacity-50"
                        >
                          Link Asset
                        </button>
                      </>
                    ) : !rec.ticketId ? (
                      <button
                        type="button"
                        disabled={busy}
                        onClick={() => { void handleCreateTicket(rec); }}
                        className="px-3 py-1.5 rounded-lg text-xs font-semibold bg-success text-white hover:opacity-90 disabled:opacity-50"
                      >
                        Create Ticket
                      </button>
                    ) : (
                      <span className="text-xs font-semibold px-2.5 py-1 rounded-md bg-success-soft text-success">
                        Ticket: {rec.ticketState}
                      </span>
                    )}
                  </div>
                </div>
              );
            })}
          </div>
        )}
      </section>
    </div>
  );
}
