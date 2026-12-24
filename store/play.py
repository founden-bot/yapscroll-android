"""Reads Google Play's public pages: search places, search suggestions and an app's installs and first day.

One reader for every question, so a reading of hundreds of pages opens a handful of connections: each of its few workers
keeps one connection open and waits between requests. Python's urllib opens a new one per request, which on 24 Dec 2026
came to 420 a minute and took room on the Mac's router from every other company (past about 800 a minute it drops everyone's).

    python3 store/play.py rank <country> <language> "<search>" ...      our place, and who stands above it
    python3 store/play.py suggest <country> <language> "<start>" ...    what people type
    python3 store/play.py app <package> ...                             title, version, first day, installs, installs a day
"""
import datetime, html, http.client, json, queue, re, sys, threading, time, urllib.parse

HOST = "play.google.com"
OURS = "cc.yapcam.yapscroll"
AGENT = "Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/150.0.0.0 Safari/537.36"
WORKERS = 3
PAUSE = 0.35  # seconds between two requests of one worker
opened = 0    # connections opened by this run


class Line:
    """One connection, kept open from request to request."""
    def __init__(self): self.c = None; self.last = 0.0

    def ask(self, method, path, body=None, headers=None):
        global opened
        for attempt in range(3):
            time.sleep(max(0.0, self.last + PAUSE - time.monotonic()))
            self.last = time.monotonic()
            try:
                if self.c is None: self.c = http.client.HTTPSConnection(HOST, timeout=25); opened += 1
                self.c.request(method, path, body, {"User-Agent": AGENT, "Connection": "keep-alive", **(headers or {})})
                r = self.c.getresponse(); text = r.read().decode("utf8", "ignore")
                if r.status == 429 or r.status >= 500: raise http.client.HTTPException(f"status {r.status}")
                return r.status, text
            except (OSError, http.client.HTTPException):
                if self.c: self.c.close()
                self.c = None
                if attempt == 2: raise
                time.sleep(2 * (attempt + 1))


def each(work, items):
    """work(line, item) for every item, by a few workers with one connection each; answers in the order asked."""
    items = list(items); todo = queue.Queue(); out = [None] * len(items)
    for n, item in enumerate(items): todo.put((n, item))
    def run():
        line = Line()
        while True:
            try: n, item = todo.get_nowait()
            except queue.Empty: return
            try: out[n] = work(line, item)
            except Exception as e: out[n] = e
    workers = [threading.Thread(target=run) for _ in range(min(WORKERS, len(items)))]
    for w in workers: w.start()
    for w in workers: w.join()
    return out


def search(line, q):
    """(country, language, words) -> packages in the order shown."""
    gl, hl, words = q
    _, page = line.ask("GET", "/store/search?" + urllib.parse.urlencode({"q": words, "c": "apps", "gl": gl, "hl": hl}))
    return list(dict.fromkeys(re.findall(r"/store/apps/details\?id=([\w.]+)", page)))


def suggest(line, q):
    """(country, language, start) -> what the search box offers."""
    gl, hl, start = q
    asked = json.dumps([[["IJ4APc", json.dumps([[None, [start], [10], [2], 4]]), None, "generic"]]])
    _, text = line.ask("POST", f"/_/PlayStoreUi/data/batchexecute?rpcids=IJ4APc&hl={hl}&gl={gl}", "f.req=" + urllib.parse.quote(asked), {"Content-Type": "application/x-www-form-urlencoded;charset=UTF-8"})
    try: return [x[0] for x in json.loads(json.loads(text[5:])[0][2])[0][0]]
    except (ValueError, IndexError, TypeError): return []


def app(line, package):
    """The public page of an app: title, version, first day, installs, installs a day since then. None when it has no page."""
    status, page = line.ask("GET", f"/store/apps/details?id={package}&hl=en&gl=US")
    if status != 200: return None
    title = re.search(r"<title[^>]*>(.*?) - Apps on Google Play", page)
    # The page holds the first day and the last update; the first day is the earlier one.
    days = [datetime.datetime.strptime(d, "%b %d, %Y").date() for d in re.findall(r'\["(\w{3} \d{1,2}, \d{4})",\[\d+', page)]
    count = re.search(r'\["[\d,]+\+",(\d+),(\d+),"[^"]*"\]', page)
    version = re.search(r'\[\[\["(\d[^"]*)"\]\]', page)  # none for an app whose version differs by phone
    first = min(days) if days else None; installs = int(count.group(2)) if count else None
    rate = round(installs / max((datetime.date.today() - first).days, 1), 1) if first and installs is not None else None
    return {"package": package, "title": html.unescape(title.group(1)) if title else package, "version": version and version.group(1), "first": first and first.isoformat(), "installs": installs, "a_day": rate, "ads": "Contains ads" in page}


def main():
    what, rest = sys.argv[1], sys.argv[2:]
    if what == "app":
        for a in each(app, rest): print(a)
    else:
        asked = [(rest[0], rest[1], w) for w in rest[2:]]
        found = each(search if what == "rank" else suggest, asked)
        if what == "suggest":
            for q, f in zip(asked, found): print(f"{q[2]} -> {' | '.join(f) if isinstance(f, list) else f}")
        else:
            names = sorted({p for f in found if isinstance(f, list) for p in f[:6]})
            title = {p: (a["title"] if isinstance(a, dict) else p) for p, a in zip(names, each(app, names))}
            for q, f in zip(asked, found):
                if not isinstance(f, list): print(q[2], f); continue
                print(f"{q[2]}: ours {f.index(OURS) + 1 if OURS in f else 'not in ' + str(len(f))} | " + "; ".join(title[p] for p in f[:6]))
    print(f"({opened} connections opened)", file=sys.stderr)


if __name__ == "__main__": main()
