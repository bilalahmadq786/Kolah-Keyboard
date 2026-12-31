"""Compares two apps file by file, whoever has signed them: python tests/android/same_app.py one.apk other.apk"""

import sys
import zipfile


def contents(path):
    return {entry.filename: (entry.CRC, entry.file_size) for entry in zipfile.ZipFile(path).infolist()}


one, other = map(contents, sys.argv[1:3])
different = sorted(name for name in one.keys() | other.keys() if one.get(name) != other.get(name))
print(f"{len(one)} files, {len(different)} different", *different, sep="\n  ")
sys.exit(1 if different else 0)
