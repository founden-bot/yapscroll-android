"""Writes app/src/main/assets/speech.json, the list of speech files the app may fetch, from the release they are in:
curl -s "https://api.github.com/repos/founden-bot/yapscroll-android/releases/tags/models-1" | python3 tools/speech.py"""
import json, sys, pathlib
PACK = {"en": "en", "de": "de", "es": "es", "fr": "fr", "it": "it", "nl": "nl", "pt": "pt", "sv": "sv", "tr": "tr", "he": "iw", "ko": "ko", "zh": "zh", "ru": "ru", "ar": "asia", "id": "asia", "ja": "asia", "th": "asia", "vi": "asia"}
assets = {a["name"]: a for a in json.load(sys.stdin)["assets"]}
packs = {p: [{"name": n, "size": assets[f"{p}-{n}"]["size"], "sha256": assets[f"{p}-{n}"]["digest"].split(":")[1]} for n in ("encoder.onnx", "decoder.onnx", "joiner.onnx", "tokens.txt")] for p in sorted(set(PACK.values()))}
out = pathlib.Path(__file__).parent.parent / "app/src/main/assets/speech.json"
out.write_text(json.dumps({"base": "https://github.com/founden-bot/yapscroll-android/releases/download/models-1", "languages": PACK, "packs": packs}, indent=1))
print({p: sum(x["size"] for x in v) // 1_000_000 for p, v in packs.items()})
