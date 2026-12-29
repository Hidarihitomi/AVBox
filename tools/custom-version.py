#!/usr/bin/env python3
import pathlib
import re

path = pathlib.Path('app/build.gradle.kts')
text = path.read_text()
replacement = '        versionCode = providers.gradleProperty("avboxVersionCode").getOrElse("47").toInt()'
text, count = re.subn(r'^\s*versionCode\s*=.*$', replacement, text, flags=re.MULTILINE)
if count != 1:
    raise SystemExit('Expected exactly one versionCode assignment')
if 'providers.gradleProperty("avboxVersion")' not in text:
    raise SystemExit('Missing avboxVersion hook; update customization patch before sync')
path.write_text(text)
