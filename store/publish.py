"""YapScroll on Google Play, from here: python3 store/publish.py <what>, through the service account that may do this for this app alone.

    status                                    what each track serves, the languages of the page, what is sold
    release <signed .aab> [folder [places]]   the bundle, the page's texts, the release notes and, for the named places, the pictures
    page [folder places]                      the page's texts (and those pictures) without a new version
    products                                  the names and descriptions of what is sold, in every language
    reviews                                   what people wrote in the last week (all Google gives here)

The folder holds the pictures as <app language>-<1 to 6>.jpg or .png, those of a tablet in its folder tablet; places are Play's languages, comma between.
release and page only try the change and throw it away; with --send it goes to Google's review and out to everyone after it.
The key is a file nobody but this Mac's user can read, .secrets/play-publisher.json, never a line of the website's .env (that ships)."""
import base64, http.client, io, json, pathlib, queue, sys, threading, time, urllib.parse
from cryptography.hazmat.primitives import hashes, serialization
from cryptography.hazmat.primitives.asymmetric import padding
from package import app

HERE = pathlib.Path(__file__).parent
KEY = HERE.parent.parent / ".secrets/play-publisher.json"
HOST, PACKAGE = "androidpublisher.googleapis.com", "cc.yapcam.yapscroll"
ROOT = f"/androidpublisher/v3/applications/{PACKAGE}"


def token() -> str:
    key = json.loads(KEY.read_text()); now = int(time.time())
    part = lambda o: base64.urlsafe_b64encode(json.dumps(o).encode()).rstrip(b"=")
    head = part({"alg": "RS256", "typ": "JWT"}) + b"." + part({"iss": key["client_email"], "scope": "https://www.googleapis.com/auth/androidpublisher", "aud": "https://oauth2.googleapis.com/token", "iat": now, "exp": now + 3600})
    mark = serialization.load_pem_private_key(key["private_key"].encode(), None).sign(head, padding.PKCS1v15(), hashes.SHA256())
    c = http.client.HTTPSConnection("oauth2.googleapis.com", timeout=30)
    c.request("POST", "/token", urllib.parse.urlencode({"grant_type": "urn:ietf:params:oauth:grant-type:jwt-bearer", "assertion": (head + b"." + base64.urlsafe_b64encode(mark).rstrip(b"=")).decode()}), {"Content-Type": "application/x-www-form-urlencoded"})
    r = c.getresponse(); said = json.loads(r.read())
    if r.status != 200: sys.exit(f"Google refuses the key: {said.get('error')} {said.get('error_description')}")
    return said["access_token"]


class Refused(Exception): pass


class Line:
    """One connection, kept open from call to call."""
    def __init__(self, pass_: str): self.pass_ = pass_; self.c = None

    def __call__(self, method: str, path: str, body=None, kind="application/json", upload=False, wait=60):
        data = json.dumps(body).encode() if kind == "application/json" and body is not None else body
        for attempt in range(4):
            try:
                if self.c is None: self.c = http.client.HTTPSConnection(HOST, timeout=wait)
                self.c.request(method, ("/upload" if upload else "") + ROOT + path, data, {"Authorization": "Bearer " + self.pass_, "Content-Type": kind, "Content-Length": str(len(data or b""))})
                r = self.c.getresponse(); text = r.read()
                if (r.status == 429 or r.status >= 500) and attempt < 3: time.sleep(2 ** attempt * 2); continue
                if r.status >= 400: raise Refused(f"{method} {path.split('?')[0]}: {r.status} {text.decode()[:900]}")
                return json.loads(text) if text.strip() else {}
            except (OSError, http.client.HTTPException):
                self.c = None
                if attempt == 3: raise
                time.sleep(2 ** attempt)


def side_by_side(pass_: str, work, items):
    """work(line, item) for each, on eight connections; the first refusal ends it all."""
    todo, bad = queue.Queue(), []
    for i in items: todo.put(i)
    def run():
        line = Line(pass_)
        while not bad:
            try: i = todo.get_nowait()
            except queue.Empty: return
            try: work(line, i)
            except Exception as e: bad.append(e)
    many = [threading.Thread(target=run) for _ in range(8)]
    for t in many: t.start()
    for t in many: t.join()
    if bad: raise bad[0]


def picture(folder: pathlib.Path, place: str, n: int) -> bytes:
    """The JPEG as it is; a PNG made into one (Google Play takes no transparency)."""
    ready = folder / f"{app(place)}-{n}.jpg"
    if ready.exists(): return ready.read_bytes()
    from PIL import Image
    made = io.BytesIO(); Image.open(ready.with_suffix(".png")).convert("RGB").save(made, "JPEG", quality=92, subsampling=0)
    return made.getvalue()


def change(pass_: str, aab: pathlib.Path | None, pictures: pathlib.Path | None, shown: list[str], send: bool):
    listing = json.loads((HERE / "listing.json").read_text())
    ask = Line(pass_); edit = ask("POST", "/edits", {})["id"]; at = f"/edits/{edit}"
    try:
        if aab:
            code = ask("POST", at + "/bundles?uploadType=media", aab.read_bytes(), "application/octet-stream", upload=True, wait=300)["versionCode"]
            print("bundle", code)
            name = (HERE.parent / "VERSION").read_text().strip()
            ask("PUT", at + "/tracks/production", {"track": "production", "releases": [{"name": f"{name} ({code})", "status": "completed", "versionCodes": [str(code)], "releaseNotes": [{"language": p, "text": one["updateNotes"]} for p, one in listing.items()]}]})
        side_by_side(pass_, lambda line, p: line("PUT", f"{at}/listings/{p}", {"language": p, **{k: listing[p][k] for k in ("title", "shortDescription", "fullDescription")}}), listing)
        print("texts in", len(listing), "languages")
        def show(line, one):
            p, kind, folder = one
            line("DELETE", f"{at}/listings/{p}/{kind}")
            for n in range(1, 7):  # one after the other: their order on the page is the order they arrive in
                line("POST", f"{at}/listings/{p}/{kind}?uploadType=media", picture(folder, p, n), "image/jpeg", upload=True)
        kinds = [("phoneScreenshots", pictures)] if pictures else []
        if pictures and (pictures / "tablet").is_dir(): kinds += [("sevenInchScreenshots", pictures / "tablet"), ("tenInchScreenshots", pictures / "tablet")]
        side_by_side(pass_, show, [(p, *k) for k in kinds for p in shown])
        if shown: print(*(k for k, _ in kinds), "for", *shown)
        ask("POST", at + ":validate")
        print("Google finds nothing wrong with it")
        # A change that waits in review is never pushed aside unseen.
        if send: ask("POST", at + ":commit?changesInReviewBehavior=ERROR_IF_IN_REVIEW"); print("sent to review; it goes out to everyone once approved")
    finally:
        if not send:
            try: ask("DELETE", at)
            except Refused: pass
    if not send: print("only tried; --send sends it")


def products(pass_: str):
    listing = json.loads((HERE / "listing.json").read_text()); ask = Line(pass_)
    for path, id_, longest in (("subscriptions", "yapscroll_pro", 200), ("oneTimeProducts", "yapscroll_pro_lifetime", 200)):
        now = ask("GET", f"/{path}/{id_}"); had = {l["languageCode"]: l for l in now.get("listings", [])}
        kept = had.get("en-US", {})
        new = []
        for p, one in listing.items():
            was = had.pop(p, None)
            l = {**(was or {}), "languageCode": p, "title": one["product"]["title"] if not was else was["title"], "description": one["product"]["description"][:longest]}
            if path == "subscriptions" and not l.get("benefits") and kept.get("benefits") and p.startswith("en"): l["benefits"] = kept["benefits"]
            new.append(l)
        new += had.values()
        q = urllib.parse.urlencode({"updateMask": "listings", "regionsVersion.version": now.get("regionsVersion", {}).get("version", "2025/03")})
        ask("PATCH", f"/{'onetimeproducts' if path != 'subscriptions' else path}/{id_}?{q}", {"packageName": PACKAGE, "productId": id_, "listings": new})
        print(id_, "described in", len(new), "languages")


def status(pass_: str):
    ask = Line(pass_); edit = ask("POST", "/edits", {})["id"]
    for t in ask("GET", f"/edits/{edit}/tracks")["tracks"]:
        for r in t.get("releases", []): print(t["track"], r.get("name"), r["status"], *r.get("versionCodes", []), len(r.get("releaseNotes", [])), "notes")
    page = ask("GET", f"/edits/{edit}/listings")["listings"]
    print("page in", len(page), "languages; English title:", next(l["title"] for l in page if l["language"] == "en-US"))
    ask("DELETE", f"/edits/{edit}")
    for s in ask("GET", "/subscriptions").get("subscriptions", []): print(s["productId"], [(b["basePlanId"], b["state"]) for b in s["basePlans"]], len(s["listings"]), "languages")
    for o in ask("GET", "/oneTimeProducts").get("oneTimeProducts", []): print(o["productId"], [(p["purchaseOptionId"], p["state"]) for p in o["purchaseOptions"]], len(o["listings"]), "languages")


def reviews(pass_: str):
    for r in Line(pass_)("GET", "/reviews?maxResults=100").get("reviews", []):
        said = r["comments"][0]["userComment"]; print(said["starRating"], said.get("reviewerLanguage"), said.get("appVersionName"), said["text"].strip(), "| answered" if len(r["comments"]) > 1 else "", r["reviewId"])


if __name__ == "__main__":
    a = [x for x in sys.argv[1:] if x != "--send"]; send = "--send" in sys.argv
    what = a.pop(0) if a else sys.exit(__doc__)
    if not KEY.exists(): sys.exit(f"no key at {KEY}")
    pass_ = token()
    try:
        if what == "release": change(pass_, pathlib.Path(a[0]), pathlib.Path(a[1]) if a[1:] else None, a[2].split(",") if a[2:] else [], send)
        elif what == "page": change(pass_, None, pathlib.Path(a[0]) if a else None, a[1].split(",") if a[1:] else [], send)
        elif what in ("products", "status", "reviews"): {"products": products, "status": status, "reviews": reviews}[what](pass_)
        else: sys.exit(__doc__)
    except Refused as e: sys.exit(f"Google says no: {e}")
