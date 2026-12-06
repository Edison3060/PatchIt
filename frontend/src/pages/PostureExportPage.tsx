import { useState } from 'react';
import { postureExportUrl } from '../api/client.ts';

type Props = {
  base: string;
};

function currentUtcMonth(): string {
  const now = new Date();
  const year = now.getUTCFullYear();
  const month = String(now.getUTCMonth() + 1).padStart(2, '0');
  return `${year}-${month}`;
}

export default function PostureExportPage({ base }: Props) {
  const [month, setMonth] = useState(currentUtcMonth);
  const href = postureExportUrl(base, month);

  return (
    <section className="panel">
      <p className="eyebrow">PATCHIT → GAUGEIT HANDOFF</p>
      <h1 className="text-xl font-bold text-text-strong mb-1">GaugeIt Posture Metrics Export</h1>
      <p className="text-sm text-text-muted mb-5">
        Download a deterministic <code className="font-mono text-xs bg-bg-inset px-1.5 py-0.5 rounded">patchit-posture-export/0</code>{' '}
        JSON snapshot containing your tenant&apos;s eligible asset population, open/resolved/risk-accepted counts,
        and SLA metrics for executive reporting in <strong className="text-text-strong">GaugeIt</strong>.
      </p>

      <div className="rounded-xl border border-border-subtle bg-bg-app p-5 flex flex-wrap items-end gap-4">
        <label className="flex flex-col gap-1.5 text-xs font-medium text-text-strong">
          Reporting period (UTC month)
          <input
            type="month"
            value={month}
            onChange={(e) => setMonth(e.target.value)}
            className="bg-bg-canvas border border-border-default rounded-lg px-3 py-2 text-sm text-text-strong font-mono"
          />
        </label>
        <a
          href={href}
          download={`patchit-posture-${month}.json`}
          className="px-4 py-2.5 rounded-lg text-sm font-semibold bg-primary text-white hover:bg-primary-hover transition-colors"
        >
          Download Posture JSON for GaugeIt
        </a>
      </div>
    </section>
  );
}
