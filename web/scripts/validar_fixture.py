"""Validate a Django JSON fixture as UTF-8 before importing it."""

import json
import sys

with open(sys.argv[1], 'r', encoding='utf-8') as fixture:
    contents = json.load(fixture)
if not isinstance(contents, list):
    raise SystemExit('Fixture root must be a JSON list.')
print('FIXTURE_OK')
