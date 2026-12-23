"""Makes the speech files one language needs, small enough for a phone, and measures them on real recorded sentences.

python3 tools/models.py <language> writes out/<language>-{encoder,decoder,joiner}.onnx and out/<language>-tokens.txt.
Runs on GitHub (models.yml); the results are the repository's release `models-1`, which the app fetches from.
"""
import csv, io, os, re, subprocess, sys, tarfile, time, unicodedata, urllib.request, wave
import numpy as np, sherpa_onnx
from onnxruntime.quantization import QuantType, quantize_dynamic

HF = "https://huggingface.co/%s/resolve/main/%s"
KROKO = {l: "kouhxp/sherpa-onnx-streaming-zipformer-%s-kroko" % l for l in ("it", "nl", "pt", "sv", "tr", "iw")}
KROKO.update({l: "csukuangfj/sherpa-onnx-streaming-zipformer-%s-kroko-2025-08-06" % l for l in ("en", "de", "es", "fr")})
SMALL = {  # already int8: repository, encoder, decoder, joiner
    "ko": ("k2-fsa/sherpa-onnx-streaming-zipformer-korean-2024-06-16", "encoder-epoch-99-avg-1.int8.onnx", "decoder-epoch-99-avg-1.int8.onnx", "joiner-epoch-99-avg-1.int8.onnx"),
    "zh": ("csukuangfj/sherpa-onnx-streaming-zipformer-multi-zh-hans-int8-2023-12-13", "encoder-epoch-20-avg-1-chunk-16-left-128.int8.onnx", "decoder-epoch-20-avg-1-chunk-16-left-128.onnx", "joiner-epoch-20-avg-1-chunk-16-left-128.int8.onnx"),
    "asia": ("csukuangfj/sherpa-onnx-streaming-zipformer-ar_en_id_ja_ru_th_vi_zh-2025-02-10", "encoder-epoch-75-avg-11-chunk-16-left-128.int8.onnx", "decoder-epoch-75-avg-11-chunk-16-left-128.onnx", "joiner-epoch-75-avg-11-chunk-16-left-128.int8.onnx"),
}
FLEURS = {"en": "en_us", "de": "de_de", "es": "es_419", "fr": "fr_fr", "it": "it_it", "nl": "nl_nl", "pt": "pt_br", "sv": "sv_se", "tr": "tr_tr", "iw": "he_il", "ko": "ko_kr", "zh": "cmn_hans_cn", "ru": "ru_ru",
          "id": "id_id", "ja": "ja_jp", "th": "th_th", "vi": "vi_vn", "ar": "ar_eg"}

def get(url, to):
    subprocess.run(["curl", "-sSfL", "--retry", "3", "-o", to, url], check=True)

def recognizer(d, l, threads=2):
    return sherpa_onnx.OnlineRecognizer.from_transducer(tokens=f"{d}/{l}-tokens.txt", encoder=f"{d}/{l}-encoder.onnx", decoder=f"{d}/{l}-decoder.onnx", joiner=f"{d}/{l}-joiner.onnx",
        num_threads=threads, decoding_method="greedy_search", enable_endpoint_detection=False)

def sentences(l, n=12):
    code = FLEURS[l]
    base = "https://huggingface.co/datasets/google/fleurs/resolve/main/data/" + code
    rows = {r[1]: r[3] for r in csv.reader(io.StringIO(urllib.request.urlopen(base + "/test.tsv").read().decode()), delimiter="\t", quoting=csv.QUOTE_NONE)}
    got = []
    with urllib.request.urlopen(base + "/audio/test.tar.gz") as r, tarfile.open(fileobj=r, mode="r|gz") as t:
        for m in t:
            name = os.path.basename(m.name)
            if name in rows:
                b = t.extractfile(m).read()
                got.append((rows[name], b))
                if len(got) >= n: break
    return got

def pcm(b):
    i = b.index(b"data") + 8
    fmt = int.from_bytes(b[20:22], "little")
    a = np.frombuffer(b[i:i + (len(b) - i) // 4 * 4], dtype=np.float32 if fmt == 3 else np.int16)
    a = a.astype(np.float32) / (1 if fmt == 3 else 32768)
    return a / max(1e-4, np.abs(a).max()) * 0.6

def norm(s, dense):
    s = "".join(c for c in unicodedata.normalize("NFKC", s).lower() if unicodedata.category(c)[0] in "LMN" or c == " ")
    return list(s.replace(" ", "")) if dense else s.split()

def errors(a, b):
    row = list(range(len(b) + 1))
    for i, x in enumerate(a, 1):
        prev, row[0] = row[0], i
        for j, y in enumerate(b, 1):
            prev, row[j] = row[j], min(row[j] + 1, row[j - 1] + 1, prev + (x != y))
    return row[-1]

def measure(d, files, l, what):
    r = recognizer(d, files)
    wrong = total = 0; busy = sound = 0.0; shown = ""
    for text, b in sentences(l):
        a = np.concatenate([np.zeros(3200, np.float32), pcm(b), np.zeros(12800, np.float32)])
        s = r.create_stream(); t0 = time.time()
        for i in range(0, len(a), 1600):
            s.accept_waveform(16000, a[i:i + 1600])
            while r.is_ready(s): r.decode_stream(s)
        busy += time.time() - t0; sound += len(a) / 16000
        dense = l in ("zh", "ja", "th")
        want, got = norm(text, dense), norm(r.get_result(s), dense)
        wrong += errors(want, got); total += len(want)
        if not shown: shown = r.get_result(s)
    print(f"MEASURED {l} {what}: {100 * wrong / total:.0f}% of words wrong, {busy / sound:.2f} of real time on two threads. {shown[:120]}", flush=True)

def main(l):
    os.makedirs("out", exist_ok=True); os.makedirs("raw", exist_ok=True)
    if l in KROKO:
        for f in ("encoder.onnx", "decoder.onnx", "joiner.onnx", "tokens.txt"): get(HF % (KROKO[l], f), f"raw/{l}-{f}")
        big = os.path.getsize(f"raw/{l}-encoder.onnx") > 100e6
        for f in ("decoder.onnx", "joiner.onnx", "tokens.txt"): os.replace(f"raw/{l}-{f}", f"out/{l}-{f}")
        if big:
            quantize_dynamic(f"raw/{l}-encoder.onnx", f"out/{l}-encoder.onnx", op_types_to_quantize=["MatMul"], weight_type=QuantType.QInt8)
            for f in ("decoder.onnx", "joiner.onnx", "tokens.txt"): subprocess.run(["cp", f"out/{l}-{f}", f"raw/{l}-{f}"], check=True)
            measure("raw", l, l, "as published")
        else: os.replace(f"raw/{l}-encoder.onnx", f"out/{l}-encoder.onnx")
    elif l == "ru":
        get("https://github.com/k2-fsa/sherpa-onnx/releases/download/asr-models/sherpa-onnx-streaming-zipformer-small-ru-vosk-int8-2025-08-16.tar.bz2", "raw/ru.tar.bz2")
        subprocess.run(["tar", "-xjf", "raw/ru.tar.bz2", "-C", "raw"], check=True)
        for root, _, files in os.walk("raw"):
            for f in files:
                for part in ("encoder", "decoder", "joiner"):
                    if f.startswith(part) and f.endswith(".onnx"): os.replace(f"{root}/{f}", f"out/ru-{part}.onnx")
                if f == "tokens.txt": os.replace(f"{root}/{f}", "out/ru-tokens.txt")
    else:
        repo, e, d, j = SMALL[l]
        for part, f in (("encoder.onnx", e), ("decoder.onnx", d), ("joiner.onnx", j), ("tokens.txt", "tokens.txt")): get(HF % (repo, f), f"out/{l}-{part}")
    print("SIZE", l, {f: os.path.getsize("out/" + f) for f in sorted(os.listdir("out"))}, flush=True)
    for one in (["id", "ja", "th", "vi", "ar"] if l == "asia" else [l]): measure("out", l, one, "for the phone")

if __name__ == "__main__": main(sys.argv[1])
