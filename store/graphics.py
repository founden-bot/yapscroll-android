"""The icon and the feature graphic for Google Play: python3 store/graphics.py [a phone screen as PNG]."""
import pathlib, sys
from PIL import Image, ImageDraw, ImageFilter, ImageFont
HERE = pathlib.Path(__file__).parent
BLUE = (0x43, 0x8C, 0xFF)

def mark(size, fill, ground):
    k = size / 64 * 4
    im = Image.new("RGBA", (size * 4, size * 4), ground)
    d = ImageDraw.Draw(im)
    d.rounded_rectangle([12 * k, 14 * k, 52 * k, 50 * k], 6 * k, fill=fill)
    d.rectangle([21 * k, 24 * k, 43 * k, 29 * k], fill=ground); d.rectangle([21 * k, 35 * k, 36 * k, 40 * k], fill=ground)
    return im.resize((size, size), Image.LANCZOS)

icon = Image.new("RGBA", (512, 512), BLUE + (255,))
m = mark(512, (255, 255, 255, 255), BLUE + (255,)); icon.paste(m, (0, 0)); icon.save(HERE / "icon-512.png")

if len(sys.argv) > 1:
    out = Image.new("RGB", (1024, 500), (0xE6, 0xF0, 0xFF)); d = ImageDraw.Draw(out)
    face = lambda s, i: ImageFont.truetype("/System/Library/Fonts/Avenir Next.ttc", s, index=i)
    small = mark(150, BLUE + (255,), (0xE6, 0xF0, 0xFF, 255)); out.paste(small, (36, 52), small)
    d.text((64, 188), "YapScroll", font=face(76, 0), fill=(0x0B, 0x1B, 0x33))
    d.text((66, 288), "The teleprompter that\nfollows your voice", font=face(36, 2), fill=(0x33, 0x48, 0x68), spacing=8)
    screen = Image.open(sys.argv[1]).convert("RGB"); w = 330; h = round(w * screen.height / screen.width); screen = screen.resize((w, h), Image.LANCZOS)
    mask = Image.new("L", (w * 2, h * 2), 0); ImageDraw.Draw(mask).rounded_rectangle([0, 0, w * 2, h * 2], 72, fill=255); mask = mask.resize((w, h), Image.LANCZOS)
    x, y = 612, 44
    shadow = Image.new("RGBA", out.size, (0, 0, 0, 0)); ImageDraw.Draw(shadow).rounded_rectangle([x - 8, y + 6, x + w + 8, y + h], 44, fill=(11, 27, 51, 90)); out.paste(shadow.filter(ImageFilter.GaussianBlur(18)), (0, 0), shadow.filter(ImageFilter.GaussianBlur(18)))
    ImageDraw.Draw(out).rounded_rectangle([x - 8, y - 8, x + w + 8, y + h + 8], 44, fill=(16, 20, 26)); out.paste(screen, (x, y), mask)
    out.save(HERE / "feature-1024x500.png")
