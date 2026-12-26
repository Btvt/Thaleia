"""Build the Play Store icon and feature graphic from the existing repo art.

Run from the repository root:
    python docs/play-store/graphics/make_graphics.py

Outputs:
    docs/play-store/graphics/icon-512.png (512 x 512, no alpha)
    docs/play-store/graphics/feature-graphic.png (1024 x 500, no alpha)

Requires Pillow (pip install pillow). On Windows it uses Segoe UI and Georgia.
"""

from pathlib import Path

from PIL import Image, ImageDraw, ImageFont

ROOT = Path(__file__).resolve().parents[3]
OUT = ROOT / "docs" / "play-store" / "graphics"
ICON_SRC = ROOT / "docs" / "skin-icons" / "botanical.png"
PREVIEWS_SRC = ROOT / "docs" / "home-previews.png"

BACKGROUND = (247, 239, 233)
INK = (59, 50, 44)
MUTED = (110, 96, 86)


def load_font(names: list[str], size: int) -> ImageFont.FreeTypeFont:
    for name in names:
        for folder in (Path("C:/Windows/Fonts"), Path("/usr/share/fonts/truetype/msttcorefonts")):
            path = folder / name
            if path.exists():
                return ImageFont.truetype(str(path), size)
    return ImageFont.load_default()


def flatten_icon(size: int) -> Image.Image:
    icon = Image.open(ICON_SRC).convert("RGBA")
    corner = icon.getpixel((size // 8, size // 8))
    fill = corner[:3] if corner[3] == 255 else BACKGROUND
    base = Image.new("RGB", icon.size, fill)
    base.paste(icon, mask=icon.getchannel("A"))
    return base.resize((size, size), Image.LANCZOS)


def build_icon() -> None:
    icon = flatten_icon(512)
    icon.save(OUT / "icon-512.png", "PNG", optimize=True)


def build_feature_graphic() -> None:
    width, height = 1024, 500
    canvas = Image.new("RGB", (width, height), BACKGROUND)
    draw = ImageDraw.Draw(canvas)

    # Left text panel
    icon = flatten_icon(110)
    canvas.paste(icon, (52, 56))

    title_font = load_font(["georgiab.ttf", "georgia.ttf"], 72)
    subtitle_font = load_font(["segoeuib.ttf", "arialbd.ttf"], 28)
    body_font = load_font(["segoeui.ttf", "arial.ttf"], 20)

    draw.text((52, 190), "Thaleia", font=title_font, fill=INK)
    draw.text((52, 292), "Private period tracker", font=subtitle_font, fill=INK)
    draw.text((52, 346), "No account. No ads.", font=body_font, fill=MUTED)
    draw.text((52, 376), "Your data stays on your phone.", font=body_font, fill=MUTED)

    # Right: crop the centre of the skin preview fan from the repo preview image
    previews = Image.open(PREVIEWS_SRC).convert("RGB")
    crop = previews.crop((380, 60, 1600, 1040))
    target_h = 440
    target_w = round(crop.width * target_h / crop.height)
    resized = crop.resize((target_w, target_h), Image.LANCZOS)
    canvas.paste(resized, (width - target_w, (height - target_h) // 2))

    canvas.save(OUT / "feature-graphic.png", "PNG", optimize=True)


if __name__ == "__main__":
    OUT.mkdir(parents=True, exist_ok=True)
    build_icon()
    build_feature_graphic()
    print("Wrote", OUT / "icon-512.png")
    print("Wrote", OUT / "feature-graphic.png")
