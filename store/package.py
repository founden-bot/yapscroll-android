"""Everything Google Play is given, in one zip: python3 store/package.py <signed .aab> <folder with the pictures> <out.zip> [Play languages whose pictures go along, with commas]
Pictures are the app's own (`<app language>-<1..6>.png`, made by the "pictures" workflow); each Play language gets those of its app language.
Google Play shows the default language's pictures where a language has none, so an English page and one in a language the app does not speak go without.
An update names only the languages whose pictures are new; without that list all go along."""
import io, json, pathlib, sys, zipfile
from PIL import Image
HERE = pathlib.Path(__file__).parent
SPEAKS = {p.name.split("values-")[1].replace("-r", "-") for p in (HERE.parent / "app/src/main/res").glob("values-*") if (p / "strings.xml").exists()}
def app(place: str) -> str | None:
    """The app's own language for a Play language; None where it has none but English."""
    one = {"no-NO": "nb", "id": "in", "zh-HK": "zh-TW"}.get(place, place)
    return next((l for l in (one, one.split("-")[0]) if l in SPEAKS), "en" if place == "en-US" else None)
if __name__ == "__main__":
    aab, pictures, out = pathlib.Path(sys.argv[1]), pathlib.Path(sys.argv[2]), sys.argv[3]
    listing = json.loads((HERE / "listing.json").read_text())
    shown = sys.argv[4].split(",") if sys.argv[4:] else [p for p in listing if app(p)]
    with zipfile.ZipFile(out, "w", zipfile.ZIP_STORED) as z:
        z.write(aab, aab.name)
        for name in ("play-console.md", "listing.json", "prices.json", "icon-512.png", "feature-1024x500.png"): z.write(HERE / name, name)
        for place in shown:
            for n in range(1, 7):
                picture = Image.open(pictures / f"{app(place)}-{n}.png").convert("RGB")
                assert picture.size == (1080, 1920), (place, n)
                # Google Play takes no transparent layer; as JPEG the pictures are a third of the size.
                made = io.BytesIO(); picture.save(made, "JPEG", quality=92, subsampling=0)
                z.writestr(f"screenshots/{place}/{n}.jpg", made.getvalue())
    print(out, pathlib.Path(out).stat().st_size // 1000, "KB,", len(listing), "languages, pictures for", len(shown))
