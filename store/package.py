"""Everything Google Play is given, in one zip: python3 store/package.py <signed .aab> <folder with the pictures> <out.zip>
Pictures are the app's own (`<app language>-<1..5>.png`, made by the "pictures" workflow); each Play language gets those of its app language."""
import json, pathlib, sys, zipfile
from PIL import Image
HERE = pathlib.Path(__file__).parent
APP = {"en-US": "en", "en-GB": "en", "es-ES": "es", "es-419": "es", "pt-BR": "pt", "no-NO": "nb", "id": "in", "iw-IL": "iw", "zh-CN": "zh-CN", "zh-TW": "zh-TW"}
aab, pictures, out = pathlib.Path(sys.argv[1]), pathlib.Path(sys.argv[2]), sys.argv[3]
listing = json.loads((HERE / "listing.json").read_text())
with zipfile.ZipFile(out, "w", zipfile.ZIP_STORED) as z:
    z.write(aab, aab.name)
    for name in ("play-console.md", "listing.json", "prices.json", "icon-512.png", "feature-1024x500.png"): z.write(HERE / name, name)
    for place in listing:
        app = APP.get(place, place.split("-")[0])
        for n in range(1, 6):
            picture = pictures / f"{app}-{n}.png"
            assert Image.open(picture).size == (1080, 1920), picture
            z.write(picture, f"screenshots/{place}/{n}.png")
print(out, pathlib.Path(out).stat().st_size // 1000, "KB,", len(listing), "languages")
