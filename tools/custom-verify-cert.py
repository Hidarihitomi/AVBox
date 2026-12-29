#!/usr/bin/env python3
import pathlib
import re
import sys

text = pathlib.Path(sys.argv[1]).read_text()
expected = sys.argv[2].lower()
if not re.fullmatch(r'[0-9a-f]{64}', expected):
    raise SystemExit('Invalid expected certificate digest')
counts = re.findall(r'^Number of signers: (\d+)\s*$', text, re.MULTILINE)
if counts != ['1']:
    raise SystemExit('APK must report exactly one signer')
lines = [line for line in text.splitlines() if 'certificate SHA-256 digest:' in line]
if not lines:
    raise SystemExit('No signing certificate digest found')
for line in lines:
    match = re.fullmatch(r'(?:Signer #1|V[123](?:\.[01])? Signer(?:: \([^\r\n]*\))?:) certificate SHA-256 digest: ([0-9a-fA-F]{64})', line)
    if not match or match[1].lower() != expected:
        raise SystemExit('Unexpected signing certificate or signer output: ' + line)
print('Verified a single APK signer with certificate SHA-256: ' + expected)
