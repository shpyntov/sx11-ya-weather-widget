import base64
import pathlib
import re
import struct
import sys

source, output = map(pathlib.Path, sys.argv[1:])
blocks = re.findall(rb"-----BEGIN CERTIFICATE-----\s*(.*?)\s*-----END CERTIFICATE-----", source.read_bytes(), re.S)
certs = [base64.b64decode(re.sub(rb"\s+", b"", block), validate=True) for block in blocks]
assert 100 <= len(certs) <= 300 and len(set(certs)) == len(certs)
assert all(128 <= len(c) <= 32768 and c[0] == 0x30 for c in certs)
output.parent.mkdir(parents=True, exist_ok=True)
output.write_bytes(b"CA01" + struct.pack(">I", len(certs)) + b"".join(struct.pack(">I", len(c)) + c for c in certs))
print("DER roots:", len(certs))
