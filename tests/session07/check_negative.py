import copy
import json
from pathlib import Path
from jsonschema import Draft202012Validator, FormatChecker

schema = json.loads(Path('contracts/remediation-tasks.schema.json').read_text())
valid = json.loads(Path('contracts/fixtures/session-07/valid-remediation.json').read_text())
invalid_vector = json.loads(Path('contracts/fixtures/session-07/invalid-vector.json').read_text())
validator = Draft202012Validator(schema, format_checker=FormatChecker())

cases = [('invalid vector fixture', invalid_vector)]
for name, mutate in [
    ('unsupported version', lambda x: x.update(schemaVersion='resolve-rescore/9')),
    ('CVSS 4 no silent conversion', lambda x: x['tasks'][0].update(cvssVector='CVSS:4.0/AV:N')),
    ('UTC timezone offset', lambda x: x['tasks'][0].update(dueAt='2026-12-01T00:00:00+00:00')),
    ('invalid UTC calendar', lambda x: x['tasks'][0].update(dueAt='2026-02-30T00:00:00Z')),
    ('oversize task array', lambda x: x.update(tasks=[copy.deepcopy(x['tasks'][0]) for _ in range(1001)])),
    ('duplicated source log', lambda x: x['tasks'][0].update(sourceLogIds=[x['tasks'][0]['sourceLogIds'][0]] * 2)),
    ('unapproved field', lambda x: x['tasks'][0].update(approvedAssetId='untrusted')),
    ('bad source id', lambda x: x['tasks'][0].update(sourceFindingId='not-a-uuid')),
    ('negative score', lambda x: x['tasks'][0].update(cvssScore=-1)),
    ('wrong severity', lambda x: x['tasks'][0].update(severity='EMERGENCY')),
    ('null asset ref', lambda x: x['tasks'][0].update(assetRef=None)),
    ('empty tasks', lambda x: x.update(tasks=[])),
]:
    case = copy.deepcopy(valid)
    mutate(case)
    cases.append((name, case))

for name, case in cases:
    errors = list(validator.iter_errors(case))
    assert errors, f'Invalid sample accepted: {name}'
    assert not validator.is_valid(case)
print(f'Session07 negative JSON Schema: {len(cases)} malformed synthetic cases rejected PASS')
