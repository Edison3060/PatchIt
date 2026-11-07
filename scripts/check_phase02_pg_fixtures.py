from pathlib import Path

root = Path(__file__).resolve().parents[1]
paths = [root / 'tests/sql/phase02_seed.sql', root / 'tests/sql/phase02_assert_persisted.sql', root / 'tests/sql/phase02_negative.sql']
for file in paths:
    sql = file.read_text()
    assert "left(current_database(), 13) <> 'patchit_test_'" in sql, f'not guarded: {file}'
    assert 'DROP DATABASE' not in sql.upper() and 'TRUNCATE' not in sql.upper(), f'unsafe test script: {file}'
neg = paths[2].read_text()
assert 'expected_failures <> 7' in neg
for name in ['unique_violation', 'foreign_key_violation', 'check_violation', 'not_null_violation']:
    assert name in neg, f'missing negative: {name}'
assert 'ROLLBACK;' in neg
print('Phase02 PostgreSQL fixture STATIC PASS: 3 guarded SQL files with 7 intended negative checks; PostgreSQL not executed')
