const version = 'resolve-import-preview/0';
const uuid = /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/;
const issuer = /^[A-Za-z0-9._-]{1,120}$/;

type Finding = {
  sourceFindingId: string;
  sourceLogIds: string[];
} & (
  { status: 'MATCHED'; assetId: string }
  | { status: 'UNMATCHED' | 'AMBIGUOUS'; assetId: null }
);

type Preview = {
  contractVersion: typeof version;
  status: 'READY_FOR_REVIEW';
  sourceIssuer: string;
  exportId: string;
  accepted: number;
  skipped: number;
  conflicts: number;
  ticketCandidateCount: number;
  findings: Finding[];
};

export type ImportPreview = Preview | {
  contractVersion: typeof version;
  status: 'REJECTED';
  code: 'INVALID_FILE' | 'SOURCE_NOT_AUTHORIZED';
};

function exactRecord(value: unknown, keys: string): Record<string, unknown> {
  if (typeof value !== 'object' || value === null || Array.isArray(value)
    || Object.keys(value).sort().join(',') !== keys) {
    throw new Error('Invalid import preview');
  }
  return value as Record<string, unknown>;
}

function isUuid(value: unknown): value is string {
  return typeof value === 'string' && uuid.test(value);
}

function parseFinding(value: unknown): Finding {
  const row = exactRecord(value, 'assetId,sourceFindingId,sourceLogIds,status');
  const { assetId, sourceFindingId, sourceLogIds, status } = row;
  if (!isUuid(sourceFindingId) || !Array.isArray(sourceLogIds) || sourceLogIds.length > 100
    || !Array.from(sourceLogIds).every(isUuid) || new Set(sourceLogIds).size !== sourceLogIds.length) {
    throw new Error('Invalid import preview');
  }
  if (status === 'MATCHED' && isUuid(assetId)) {
    return { assetId, sourceFindingId, sourceLogIds, status };
  }
  if ((status === 'UNMATCHED' || status === 'AMBIGUOUS') && assetId === null) {
    return { assetId, sourceFindingId, sourceLogIds, status };
  }
  throw new Error('Invalid import preview');
}

export function parseImportPreview(value: unknown): ImportPreview {
  if (typeof value === 'object' && value !== null && 'status' in value && value.status === 'REJECTED') {
    const { code, contractVersion } = exactRecord(value, 'code,contractVersion,status');
    if (contractVersion === version && (code === 'INVALID_FILE' || code === 'SOURCE_NOT_AUTHORIZED')) {
      return { code, contractVersion, status: 'REJECTED' };
    }
    throw new Error('Invalid import preview');
  }

  const data = exactRecord(value,
    'accepted,conflicts,contractVersion,exportId,findings,skipped,sourceIssuer,status,ticketCandidateCount');
  if (data.contractVersion !== version || data.status !== 'READY_FOR_REVIEW' || !isUuid(data.exportId)
    || typeof data.sourceIssuer !== 'string' || !issuer.test(data.sourceIssuer)
    || !Array.isArray(data.findings) || data.findings.length < 1 || data.findings.length > 1000) {
    throw new Error('Invalid import preview');
  }

  const findings = Array.from(data.findings, parseFinding);
  const matched = findings.filter(finding => finding.status === 'MATCHED');
  const accepted = matched.length;
  const skipped = findings.filter(finding => finding.status === 'UNMATCHED').length;
  const conflicts = findings.length - accepted - skipped;
  const ticketCandidateCount = new Set(matched.map(finding => `${finding.sourceFindingId}/${finding.assetId}`)).size;
  if (data.accepted !== accepted || data.skipped !== skipped || data.conflicts !== conflicts
    || data.ticketCandidateCount !== ticketCandidateCount) {
    throw new Error('Invalid import preview');
  }

  return {
    contractVersion: version, status: 'READY_FOR_REVIEW', sourceIssuer: data.sourceIssuer,
    exportId: data.exportId, accepted, skipped, conflicts, ticketCandidateCount, findings
  };
}
