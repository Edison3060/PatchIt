from pathlib import Path
import json
import xml.etree.ElementTree as ET
from jsonschema import Draft202012Validator

root = Path(__file__).resolve().parents[1]
schema = json.loads((root / 'contracts/resolve-health-v0.schema.json').read_text())
Draft202012Validator.check_schema(schema)
validator = Draft202012Validator(schema)
positive = json.loads((root / 'contracts/fixtures/session-03/valid-health.json').read_text())
negative = json.loads((root / 'contracts/fixtures/session-03/invalid-health-leak.json').read_text())
assert not list(validator.iter_errors(positive)), 'valid health rejected'
assert list(validator.iter_errors(negative)), 'sensitive health response accepted'
assert positive == {'status': 'UP'}
ns = {'m': 'http://maven.apache.org/POM/4.0.0'}
pom = ET.parse(root / 'backend/pom.xml').getroot()
assert pom.find('m:parent/m:version', ns).text == '4.1.2'
assert pom.find('m:properties/m:java.version', ns).text == '21'
print('Phase02 offline contract PASS: valid accepted, secret-key invalid rejected, POM XML parsed')
