import csv
import gzip
import io
import pathlib
import struct
import urllib.request
import zipfile

OUT = pathlib.Path("app/build/generated/geonames/assets")
OUT.mkdir(parents=True, exist_ok=True)
rows = []
def download(name):
    with urllib.request.urlopen("https://download.geonames.org/export/dump/" + name, timeout=120) as r:
        return zipfile.ZipFile(io.BytesIO(r.read()))
for country in ("RU", "BY"):
    count = 0
    with download(country + ".zip") as z, z.open(country + ".txt") as raw:
        for f in csv.reader(io.TextIOWrapper(raw, encoding="utf-8"), delimiter="\t", quoting=csv.QUOTE_NONE):
            if len(f) < 19 or f[6] != "P" or f[7] in ("PPLQ", "PPLH", "PPLW", "PPLX"):
                continue
            names = [f[1]] + f[3].split(",")
            name = next((n for n in names if any("А" <= ch <= "я" or ch in "Ёё" for ch in n)), f[1])
            data = name.encode("utf-8")
            if not data or len(data) > 65535:
                continue
            rows.append((round(float(f[4])*100000), round(float(f[5])*100000), data))
            count += 1
    if count < 1000:
        raise RuntimeError("Unexpectedly small GeoNames dataset: " + country)
    print(country, count)
rows.sort()
with (OUT / "geonames.bin.gz").open("wb") as raw:
    with gzip.GzipFile(fileobj=raw, mode="wb", mtime=0) as out:
        out.write(struct.pack(">i", len(rows)))
        for lat, lon, name in rows:
            out.write(struct.pack(">iiH", lat, lon, len(name)))
            out.write(name)
print("Total:", len(rows), "compressed bytes:", (OUT / "geonames.bin.gz").stat().st_size)
(OUT / "geonames-license.txt").write_text("GeoNames geographical database https://www.geonames.org/ — CC BY 4.0 https://creativecommons.org/licenses/by/4.0/ . Modified: populated places RU/BY, selected names and rounded coordinates.", encoding="utf-8")
