import { useCallback, useEffect, useState, type FormEvent } from 'react';
import {
  createAsset,
  listAssets,
  listTeams,
  retireAsset,
  type AssetRow,
  type TeamRow,
} from '../api/client.ts';
import { AnimatedNumber } from '../components/AnimatedNumber.tsx';

type Props = {
  base: string;
};

export default function AssetsWorkspace({ base }: Props) {
  const [assets, setAssets] = useState<AssetRow[]>([]);
  const [teams, setTeams] = useState<TeamRow[]>([]);
  const [loading, setLoading] = useState(true);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');
  const [notice, setNotice] = useState('');

  const [externalKey, setExternalKey] = useState('');
  const [displayLabel, setDisplayLabel] = useState('');
  const [environment, setEnvironment] = useState('PROD');
  const [classification, setClassification] = useState('INTERNAL');
  const [ownerTeamId, setOwnerTeamId] = useState('');

  const refresh = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const [rows, teamRows] = await Promise.all([listAssets(base), listTeams(base)]);
      setAssets(rows);
      setTeams(teamRows);
      if (teamRows.length > 0 && !ownerTeamId) {
        setOwnerTeamId(teamRows[0].teamId);
      }
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Unable to load assets.');
    } finally {
      setLoading(false);
    }
  }, [base, ownerTeamId]);

  useEffect(() => {
    void refresh();
  }, [refresh]);

  async function handleEnroll(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (busy) return;
    setBusy(true);
    setError('');
    setNotice('');
    try {
      const created = await createAsset(base, {
        externalKey: externalKey.trim(),
        displayLabel: displayLabel.trim(),
        environment,
        classification,
        ownerTeamId: ownerTeamId || undefined,
      });
      setNotice(`Enrolled asset "${created.displayLabel}" (${created.externalKey}).`);
      setExternalKey('');
      setDisplayLabel('');
      await refresh();
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Unable to enroll asset.');
    } finally {
      setBusy(false);
    }
  }

  async function handleRetire(assetId: string) {
    if (busy) return;
    setBusy(true);
    setError('');
    setNotice('');
    try {
      await retireAsset(base, assetId, 'Decommissioned via Resolve inventory');
      setNotice('Asset retired.');
      await refresh();
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Unable to retire asset.');
    } finally {
      setBusy(false);
    }
  }

  const inputClass =
    'bg-bg-canvas border border-border-default rounded-lg px-3 py-2 w-full text-sm text-text-strong';
  const activeCount = assets.filter(asset => !asset.retired).length;
  const openTicketsTotal = assets.reduce((sum, asset) => sum + asset.openTicketCount, 0);

  return (
    <div className="flex flex-col gap-6">
      <section className="panel">
        <p className="eyebrow">ASSET INVENTORY</p>
        <h1 className="text-xl font-bold text-text-strong mb-1">Enrolled Assets</h1>
        <p className="text-sm text-text-muted mb-5">
          Enroll durable asset identities so imported Rescore findings can be tracked and measured in posture exports.
        </p>

        {!loading && (
          <div className="grid grid-cols-3 gap-3 mb-5">
            <div className="rounded-xl border border-border-subtle bg-bg-app px-4 py-3">
              <div className="text-[11px] uppercase tracking-wider text-text-muted font-semibold">Total Assets</div>
              <div className="text-xl font-bold text-text-strong font-mono mt-0.5">
                <AnimatedNumber value={assets.length} />
              </div>
            </div>
            <div className="rounded-xl border border-border-subtle bg-bg-app px-4 py-3">
              <div className="text-[11px] uppercase tracking-wider text-text-muted font-semibold">Active</div>
              <div className="text-xl font-bold text-text-strong font-mono mt-0.5">
                <AnimatedNumber value={activeCount} />
              </div>
            </div>
            <div className="rounded-xl border border-border-subtle bg-bg-app px-4 py-3">
              <div className="text-[11px] uppercase tracking-wider text-text-muted font-semibold">Open Tickets</div>
              <div className="text-xl font-bold text-text-strong font-mono mt-0.5">
                <AnimatedNumber value={openTicketsTotal} />
              </div>
            </div>
          </div>
        )}

        {notice && <p role="status" className="notice-success text-sm mb-4">{notice}</p>}
        {error && <p role="alert" className="notice-error text-sm mb-4">{error}</p>}

        <form onSubmit={(e) => { void handleEnroll(e); }} className="rounded-xl border border-border-subtle bg-bg-app p-4 grid gap-3 md:grid-cols-4 mb-6">
          <label className="flex flex-col gap-1 text-xs font-medium text-text-strong">
            External key
            <input
              required
              value={externalKey}
              onChange={(e) => setExternalKey(e.target.value)}
              placeholder="api-gateway-01"
              className={inputClass}
            />
          </label>
          <label className="flex flex-col gap-1 text-xs font-medium text-text-strong">
            Display label
            <input
              required
              value={displayLabel}
              onChange={(e) => setDisplayLabel(e.target.value)}
              placeholder="Production API Gateway"
              className={inputClass}
            />
          </label>
          <label className="flex flex-col gap-1 text-xs font-medium text-text-strong">
            Environment
            <select value={environment} onChange={(e) => setEnvironment(e.target.value)} className={inputClass}>
              <option value="PROD">PROD</option>
              <option value="STAGING">STAGING</option>
              <option value="DEV">DEV</option>
            </select>
          </label>
          <label className="flex flex-col gap-1 text-xs font-medium text-text-strong">
            Classification
            <select value={classification} onChange={(e) => setClassification(e.target.value)} className={inputClass}>
              <option value="INTERNAL">INTERNAL</option>
              <option value="RESTRICTED">RESTRICTED</option>
            </select>
          </label>
          {teams.length > 0 && (
            <label className="flex flex-col gap-1 text-xs font-medium text-text-strong md:col-span-2">
              Owner team
              <select value={ownerTeamId} onChange={(e) => setOwnerTeamId(e.target.value)} className={inputClass}>
                {teams.map(t => (
                  <option key={t.teamId} value={t.teamId}>{t.teamName}</option>
                ))}
              </select>
            </label>
          )}
          <div className="md:col-span-2 flex items-end justify-end">
            <button
              type="submit"
              disabled={busy}
              className="px-4 py-2 rounded-lg text-sm font-semibold bg-primary text-white hover:bg-primary-hover disabled:opacity-50"
            >
              {busy ? 'Enrolling…' : 'Enroll Asset'}
            </button>
          </div>
        </form>

        {loading ? (
          <p role="status" className="text-sm text-text-muted">Loading asset inventory…</p>
        ) : assets.length === 0 ? (
          <p role="status" className="text-sm text-text-muted">No assets enrolled yet.</p>
        ) : (
          <div className="flex flex-col gap-2.5">
            {assets.map(asset => (
              <div
                key={asset.assetId}
                className="rounded-xl border border-border-subtle bg-bg-canvas p-4 flex flex-wrap items-center justify-between gap-4"
              >
                <div>
                  <div className="flex items-center gap-2">
                    <span className="font-semibold text-sm text-text-strong">{asset.displayLabel}</span>
                    <span className="font-mono text-xs px-2 py-0.5 rounded bg-bg-inset text-text-muted">
                      {asset.externalKey}
                    </span>
                    <span className="text-[11px] font-semibold px-2 py-0.5 rounded bg-primary-soft text-primary">
                      {asset.environment}
                    </span>
                    {asset.retired && (
                      <span className="text-[11px] font-semibold px-2 py-0.5 rounded bg-danger-soft text-danger">
                        RETIRED
                      </span>
                    )}
                  </div>
                  <p className="text-xs text-text-muted mt-1 m-0">
                    Open tickets: <AnimatedNumber value={asset.openTicketCount} /> · Classification: {asset.classification ?? 'Unassigned'}
                  </p>
                </div>
                {!asset.retired && (
                  <button
                    type="button"
                    disabled={busy}
                    onClick={() => { void handleRetire(asset.assetId); }}
                    className="px-3 py-1.5 rounded-lg text-xs font-medium border border-border-default text-text-muted hover:text-danger hover:border-danger"
                  >
                    Retire
                  </button>
                )}
              </div>
            ))}
          </div>
        )}
      </section>
    </div>
  );
}
