#!/usr/bin/env python3
"""Add classes.dex to an unsigned resource APK without disturbing other entries."""
import os
import sys
import zipfile

if len(sys.argv) != 4:
    raise SystemExit("usage: merge_dex.py <unsigned.apk> <classes.dex> <output.apk>")

source_apk, dex_path, output_apk = sys.argv[1:]
if os.path.exists(output_apk):
    os.remove(output_apk)

with zipfile.ZipFile(source_apk, "r") as source:
    with zipfile.ZipFile(output_apk, "w", zipfile.ZIP_DEFLATED) as target:
        for info in source.infolist():
            target.writestr(info, source.read(info.filename))
        target.write(dex_path, "classes.dex", compress_type=zipfile.ZIP_DEFLATED)

print(output_apk)
