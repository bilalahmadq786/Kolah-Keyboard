"""Prints files into the log of a run: python tests/show.py folder [names]"""
import base64, io, sys
from pathlib import Path
from PIL import Image
folder = Path(sys.argv[1])
for name in sys.argv[2:]:
    for path in sorted(folder.glob(name)):
        data = path.read_bytes()
        if path.suffix == ".png":
            picture = Image.open(path)
            if picture.width > 1300: picture = picture.resize((1300, round(picture.height * 1300 / picture.width)), Image.LANCZOS)
            out = io.BytesIO(); picture.convert("RGB").quantize(64).save(out, "PNG", optimize=True); data = out.getvalue()
        text = base64.b64encode(data).decode()
        for at in range(0, len(text), 6000): print(f"@@{path.name}@@{text[at:at+6000]}")
