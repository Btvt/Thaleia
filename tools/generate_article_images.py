"""Fetches and prepares the Did You Know article images.

The images come from Wikimedia Commons (free licences only: public domain, CC0,
CC BY or CC BY-SA). Their Wikipedia article lead image is used as the starting
point, so each picture matches the article topic. Images are downloaded at build
time, cropped to 16:9 and saved as small local WebP files in
app/src/main/assets/articles/. A small source line is drawn at the bottom of
each image (source, licence and author, no link).

The app stays offline: it only reads the bundled assets. The chosen files and
their credits are stored in tools/article_images.json.

Commands (run from the project root):
  python tools/generate_article_images.py search   # find candidates + sheets
  python tools/generate_article_images.py sheets   # rebuild review sheets
  python tools/generate_article_images.py build    # build WebP from manifest
"""

import html
import json
import os
import re
import sys
import time
import urllib.parse
import urllib.request

from PIL import Image, ImageDraw, ImageFont, ImageOps

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT_DIR = os.path.join(ROOT, "app", "src", "main", "assets", "articles")
CACHE_DIR = os.path.join(ROOT, "build", "article_images")
CANDIDATE_DIR = os.path.join(CACHE_DIR, "candidates")
SOURCE_DIR = os.path.join(CACHE_DIR, "sources")
SHEET_DIR = os.path.join(CACHE_DIR, "sheets")
MANIFEST = os.path.join(ROOT, "tools", "article_images.json")

OUT_W, OUT_H = 800, 450
QUALITY = 68
USER_AGENT = "ThaleiaArticleImages/1.0 (local build script for the Thaleia Android app)"

# Candidate Wikipedia articles per card, best first. Their lead images are
# reviewed on the contact sheets; the chosen one goes into article_images.json.
WIKI_TITLES = {
    "cycle_length": ["Menstrual cycle"],
    "cycle_age": ["Menopause", "Menstruation"],
    "ovulation_window": ["Fertility awareness", "Menstrual cycle"],
    "ovulation_signs": ["Ovulation", "Basal body temperature"],
    "pms": ["Premenstrual syndrome", "Menstruation"],
    "pmdd": ["Premenstrual dysphoric disorder", "Mood disorder"],
    "period_pain": ["Dysmenorrhea", "Hot water bottle"],
    "heavy_bleeding": ["Heavy menstrual bleeding", "Menstrual pad"],
    "irregular_periods": ["Irregular menstruation", "Menstrual disorder", "Menstrual cycle"],
    "tampon_time": ["Tampon"],
    "cycle_energy": ["Menstruation", "Fatigue (medicine)", "Luteal phase"],
    "postpartum_periods": ["Postpartum period", "Postpartum bleeding", "Mother"],
    "pregnancy_dating": ["Gestational age", "Obstetric ultrasonography"],
    "fetal_senses": ["Prenatal development", "Fetal movement", "Obstetric ultrasonography"],
    "amniotic_fluid": ["Amniotic fluid", "Amniotic sac"],
    "folic_acid": ["Folic acid", "Leaf vegetable"],
    "pregnancy_exercise": ["Prenatal yoga", "Yoga", "Physical activity during pregnancy"],
    "myth_period_pregnancy": ["Pregnancy test"],
    "myth_douching": ["Douching"],
    "period_color": ["Sanitary napkin", "Menstruation"],
    "period_smell": ["Vaginal odor", "Sanitary napkin"],
    "spotting": ["Intermenstrual bleeding", "Vaginal bleeding", "Pantyliner"],
    "cramps_help": ["Hot water bottle", "Dysmenorrhea"],
    "libido": ["Libido", "Intimate relationship"],
    "vaginal_discharge": ["Vaginal discharge"],
    "discharge_colors": ["Cervical mucus", "Vaginal discharge"],
    "vaginal_dryness": ["Vaginal dryness", "Atrophic vaginitis", "Lubricant"],
    "bloating": ["Bloating", "Abdomen"],
    "urgent_help": ["Emergency telephone number", "112 (emergency telephone number)", "Medical emergency"],
    "uti_symptoms": ["Urinary tract infection", "Cystitis"],
    "uti_prevention": ["Cranberry", "Drinking water"],
    "nutrition_iron": ["Iron deficiency", "Iron supplement", "Leaf vegetable"],
    "exercise_periods": ["Physical exercise", "Aerobic exercise", "Running"],
    "alcohol_drugs": ["Alcoholic beverage", "Alcohol and sex"],
    "sex_comfort": ["Dyspareunia", "Intimate relationship"],
    "period_products": ["Menstrual hygiene management", "Menstrual cup", "Sanitary napkin"],
    "period_product_hygiene": ["Hand washing"],
    "cup_care": ["Menstrual cup"],
    "reusable_care": ["Menstrual underwear", "Cloth menstrual pad", "Reusable menstrual pad"],
    "vulva_cleaning": ["Shower", "Feminine hygiene"],
    "douching": ["Douching"],
    "contraception_methods": ["Birth control", "Comparison of birth control methods"],
    "combined_pill": ["Combined oral contraceptive pill", "Combined oral contraceptive"],
    "copper_iud": ["Copper IUD", "Intrauterine device"],
    "hormonal_iud": ["Hormonal IUD", "Intrauterine device"],
    "implant": ["Contraceptive implant"],
    "condoms": ["Condom"],
    "emergency_contraception": ["Emergency contraception"],
    "thrush": ["Candida albicans", "Candidiasis"],
    "thrush_treatment": ["Fluconazole", "Clotrimazole", "Antifungal"],
    "thrush_prevention": ["Yogurt", "Undergarment"],
    "bacterial_vaginosis": ["Bacterial vaginosis"],
    "sti_overview": ["Sexually transmitted infection", "Sexual health clinic"],
    "chlamydia": ["Chlamydia", "Chlamydia trachomatis"],
    "gonorrhoea": ["Neisseria gonorrhoeae", "Gonorrhea"],
    "genital_herpes": ["Herpes simplex virus"],
    "hpv": ["Human papillomavirus", "HPV vaccine"],
    "trichomoniasis": ["Trichomonas vaginalis", "Trichomoniasis"],
    "retroverted_uterus": ["Retroverted uterus", "Uterus"],
    "fibroids": ["Uterine fibroid", "Fibroid"],
    "endometriosis": ["Endometriosis"],
    "adenomyosis": ["Adenomyosis"],
    "ovarian_cysts": ["Ovarian cyst"],
    "uterine_polyps": ["Uterine polyp", "Endometrial polyp"],
    "urinary_incontinence": ["Urinary incontinence"],
    "cervical_ectropion": ["Cervical ectropion"],
    "cervical_cancer": ["Cervical cancer", "Pap test", "HPV vaccine"],
    "ovarian_womb_cancer": ["Ovarian cancer", "Uterine cancer", "Gynecologic cancer"],
    "pcos": ["Polycystic ovary syndrome"],
    "pid": ["Pelvic inflammatory disease"],
    # Extra images shown inside the article text.
    "diagram_cycle_wheel": ["Menstrual cycle"],
    "diagram_fertile_window": ["Fertility awareness", "Menstrual cycle"],
    "diagram_emergency_clock": ["Emergency contraception"],
}


def request_json(url, attempts=3):
    for attempt in range(attempts):
        req = urllib.request.Request(url, headers={"User-Agent": USER_AGENT})
        try:
            with urllib.request.urlopen(req, timeout=30) as response:
                time.sleep(0.4)
                return json.loads(response.read().decode("utf-8"))
        except urllib.error.HTTPError as exc:
            if exc.code != 429 or attempt == attempts - 1:
                raise
            wait = exc.headers.get("Retry-After")
            delay = max(float(wait) if wait and wait.isdigit() else 3.0, 3.0 * (attempt + 1))
            print(f"  rate limited, waiting {delay:.0f}s...")
            time.sleep(delay)
    raise RuntimeError("request failed: " + url)


def api_get(host, params):
    return request_json("https://" + host + "/w/api.php?" + urllib.parse.urlencode(params))


def strip_html(value):
    if not value:
        return ""
    text = re.sub(r"<[^>]+>", " ", value)
    text = html.unescape(text)
    return re.sub(r"\s+", " ", text).strip()


def allowed_license(name):
    if not name:
        return False
    low = name.lower()
    if re.search(r"\b(nc|nd|noncommercial|no derivative)\b", low) or "fair use" in low or "gfdl" in low:
        return False
    return any(good in low for good in ("cc0", "public domain", "pdm", "cc by", "cc-by", "pd"))


def licence_label(name):
    low = (name or "").lower()
    if "cc0" in low:
        return "CC0"
    if "public domain" in low or low == "pd" or "pdm" in low:
        return "Public domain"
    m = re.search(r"cc[\s-]*by[\s-]*sa[\s-]*([0-9.]+)?", low)
    if m:
        return "CC BY-SA" + (" " + m.group(1) if m.group(1) else "")
    m = re.search(r"cc[\s-]*by[\s-]*([0-9.]+)?", low)
    if m:
        return "CC BY" + (" " + m.group(1) if m.group(1) else "")
    return name or ""


def clean_author(value):
    text = strip_html(value)
    text = re.sub(r"\s*/\s*", " / ", text)
    text = re.sub(r"^User:", "", text)
    text = text.strip(" .,;")
    if len(text) > 44:
        text = text[:42].rstrip() + "…"
    return text


def page_images(titles):
    """Returns {wikipedia title: (commons file title, thumbnail url)}."""
    result = {}
    for i in range(0, len(titles), 40):
        chunk = titles[i:i + 40]
        params = {
            "action": "query",
            "format": "json",
            "titles": "|".join(chunk),
            "prop": "pageimages",
            "piprop": "name|thumbnail",
            "pithumbsize": "520",
            "redirects": "1",
        }
        data = api_get("en.wikipedia.org", params)
        query = data.get("query", {})
        alias = {}
        for item in query.get("normalized", []):
            alias[item["from"]] = item["to"]
        for item in query.get("redirects", []):
            alias[item["from"]] = item["to"]
        found = {}
        for page in query.get("pages", {}).values():
            title = page.get("title", "")
            image = page.get("pageimage")
            thumb = (page.get("thumbnail") or {}).get("source")
            if image and thumb:
                found[title] = ("File:" + image.replace("_", " "), thumb)
        for title, value in found.items():
            result[title] = value
        for title, value in found.items():
            for original, target in alias.items():
                if target == title:
                    result[original] = value
    return result


def imageinfo(titles, width):
    info_by_title = {}
    for i in range(0, len(titles), 20):
        chunk = titles[i:i + 20]
        data = api_get("commons.wikimedia.org", {
            "action": "query",
            "format": "json",
            "titles": "|".join(chunk),
            "prop": "imageinfo",
            "iiprop": "url|size|extmetadata|mime",
            "iiurlwidth": width,
            "redirects": "1",
        })
        query = data.get("query", {})
        normalized = {item["to"]: item["from"] for item in query.get("normalized", [])}
        for page in query.get("pages", {}).values():
            infos = page.get("imageinfo") or []
            if not infos:
                continue
            infos = infos[0]
            key = page.get("title", "")
            info_by_title[key] = infos
            for item in query.get("normalized", []):
                if item["to"] == key:
                    info_by_title.setdefault(item["from"], infos)
    return info_by_title


def safe_name(title):
    return re.sub(r"[^A-Za-z0-9_.-]+", "_", title.replace("File:", ""))[:120]


def download(url, path, attempts=2):
    if os.path.exists(path) and os.path.getsize(path) > 1000:
        return True
    for attempt in range(attempts):
        req = urllib.request.Request(url, headers={"User-Agent": USER_AGENT})
        try:
            with urllib.request.urlopen(req, timeout=15) as response:
                data = response.read()
            time.sleep(0.25)
            break
        except Exception as exc:
            if attempt == attempts - 1:
                print("  download failed:", url, exc, flush=True)
                return False
            time.sleep(2.0)
    if len(data) < 1000:
        return False
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "wb") as handle:
        handle.write(data)
    return True


def search_all(only=None):
    os.makedirs(CANDIDATE_DIR, exist_ok=True)
    os.makedirs(SHEET_DIR, exist_ok=True)
    cards = [c for c in WIKI_TITLES if not only or c in only]
    wanted_titles = sorted({t for c in cards for t in WIKI_TITLES[c]})
    print(f"Resolving {len(wanted_titles)} Wikipedia titles...")
    pages = page_images(wanted_titles)
    # Map each requested title (including redirects) to its pageimage.
    def lookup(title):
        if title in pages:
            return pages[title]
        return None
    all_files = sorted({pages[t][0] for t in wanted_titles if t in pages})
    print(f"Found {len(all_files)} lead images; fetching Commons metadata...")
    infos = imageinfo(all_files, 520)
    for index, card_id in enumerate(cards, 1):
        candidates = []
        seen = set()
        for wiki_title in WIKI_TITLES[card_id]:
            entry = lookup(wiki_title)
            if not entry:
                continue
            file_title, thumb_url = entry
            if file_title in seen:
                continue
            seen.add(file_title)
            info = infos.get(file_title)
            if not info:
                continue
            meta = info.get("extmetadata") or {}
            license_name = strip_html(meta.get("LicenseShortName", {}).get("value", ""))
            if not allowed_license(license_name):
                print("  skipped licence:", card_id, file_title, license_name)
                continue
            width, height = info.get("width", 0), info.get("height", 0)
            if width < 500:
                continue
            author = clean_author(meta.get("Artist", {}).get("value", "")) or clean_author(meta.get("Credit", {}).get("value", "")) or "Unknown"
            label = licence_label(license_name)
            local_thumb = os.path.join(CANDIDATE_DIR, card_id, safe_name(file_title) + ".img")
            download_url = info.get("thumburl") or info.get("url")
            if download_url:
                download(download_url, local_thumb)
            candidates.append({
                "title": file_title,
                "wiki_title": wiki_title,
                "url": info.get("url"),
                "thumburl": download_url,
                "page_url": info.get("descriptionurl"),
                "width": width,
                "height": height,
                "author": author,
                "license_name": license_name,
                "license_label": label,
                "license_url": strip_html(meta.get("LicenseUrl", {}).get("value", "")),
                "credit_line": f"Wikimedia Commons · {label} · {author}",
                "local_thumb": local_thumb,
                "source_title": file_title.replace("File:", ""),
            })
        cache_path = os.path.join(CANDIDATE_DIR, card_id + ".json")
        with open(cache_path, "w", encoding="utf-8") as handle:
            json.dump({"id": card_id, "query": ", ".join(WIKI_TITLES[card_id]), "candidates": candidates}, handle, ensure_ascii=False, indent=1)
        print(f"[{index}/{len(cards)}] {card_id}: {len(candidates)} candidate(s)")
        time.sleep(0.1)


def load_font(size):
    try:
        return ImageFont.load_default(size=size)
    except TypeError:
        return ImageFont.load_default()


def fit_cover(image, width, height):
    return ImageOps.fit(image, (width, height), method=Image.LANCZOS, centering=(0.5, 0.5))


def make_sheets(cards_per_sheet=8, per_row=3):
    os.makedirs(SHEET_DIR, exist_ok=True)
    for old in os.listdir(SHEET_DIR):
        os.remove(os.path.join(SHEET_DIR, old))
    card_ids = sorted(WIKI_TITLES)
    thumb_w, thumb_h = 430, 242
    gap = 10
    font = load_font(15)
    small = load_font(11)
    sheet_index = 0
    for start in range(0, len(card_ids), cards_per_sheet):
        block = card_ids[start:start + cards_per_sheet]
        sheet_w = per_row * thumb_w + (per_row + 1) * gap
        row_h = thumb_h + 22
        sheet_h = len(block) * (row_h + 24) + gap
        sheet = Image.new("RGB", (sheet_w, sheet_h), (245, 243, 240))
        draw = ImageDraw.Draw(sheet)
        y = gap
        for card_id in block:
            cache_path = os.path.join(CANDIDATE_DIR, card_id + ".json")
            if not os.path.exists(cache_path):
                continue
            data = json.load(open(cache_path, encoding="utf-8"))
            draw.text((gap, y), f"{card_id}  —  {data['query']}", fill=(20, 20, 20), font=font)
            y += 21
            for i, cand in enumerate(data["candidates"][:per_row]):
                x = gap + i * (thumb_w + gap)
                path = cand.get("local_thumb")
                if path and os.path.exists(path):
                    try:
                        im = Image.open(path).convert("RGB")
                        im = fit_cover(im, thumb_w, thumb_h)
                        sheet.paste(im, (x, y))
                    except Exception as exc:
                        print("  image error:", card_id, exc)
                else:
                    draw.rectangle((x, y, x + thumb_w, y + thumb_h), fill=(220, 220, 220))
                title = cand["source_title"][:40]
                meta = f"{i}: {title} | {cand['license_label']} | {cand['author']}"[:82]
                draw.rectangle((x, y + thumb_h, x + thumb_w, y + thumb_h + 19), fill=(245, 243, 240))
                draw.text((x + 2, y + thumb_h + 3), meta, fill=(60, 60, 60), font=small)
            y += row_h + 24
        sheet_index += 1
        out = os.path.join(SHEET_DIR, f"sheet{sheet_index}.jpg")
        sheet.save(out, "JPEG", quality=84)
        print("sheet:", out, sheet.size)


def build():
    manifest = json.load(open(MANIFEST, encoding="utf-8"))
    os.makedirs(OUT_DIR, exist_ok=True)
    total = 0
    missing = []
    credits = []
    for card_id in sorted(WIKI_TITLES):
        entry = manifest.get(card_id)
        if not entry:
            missing.append(card_id)
            continue
        source_path = os.path.join(SOURCE_DIR, safe_name(card_id + "_" + entry["title"]) + ".img")
        if not os.path.exists(source_path):
            url = entry.get("download_url")
            ok = bool(url) and download(url, source_path)
            if not ok:
                fallback = entry.get("fallback_path")
                fallback_path = os.path.join(ROOT, fallback) if fallback else ""
                if fallback_path and os.path.exists(fallback_path):
                    print("using fallback for", card_id)
                    with open(fallback_path, "rb") as src, open(source_path, "wb") as dst:
                        dst.write(src.read())
                else:
                    print("could not download:", card_id)
                    missing.append(card_id)
                    continue
        image = Image.open(source_path)
        if image.mode in ("RGBA", "LA", "PA") or (image.mode == "P" and "transparency" in image.info):
            rgba = image.convert("RGBA")
            backdrop = Image.new("RGBA", rgba.size, (246, 242, 235, 255))
            backdrop.alpha_composite(rgba)
            image = backdrop.convert("RGB")
        else:
            image = image.convert("RGB")
        photo_h = 424
        strip_h = OUT_H - photo_h
        if entry.get("fit") == "contain":
            contained = ImageOps.contain(image, (OUT_W, photo_h), Image.LANCZOS)
            photo = Image.new("RGB", (OUT_W, photo_h), (246, 242, 235))
            photo.paste(contained, ((OUT_W - contained.width) // 2, (photo_h - contained.height) // 2))
        else:
            photo = fit_cover(image, OUT_W, photo_h)
        im = Image.new("RGB", (OUT_W, OUT_H), (246, 242, 235))
        im.paste(photo, (0, 0))
        credit = entry["credit_line"]
        draw = ImageDraw.Draw(im)
        font = load_font(11)
        if draw.textbbox((0, 0), credit, font=font)[2] > OUT_W - 16:
            font = load_font(10)
        if draw.textbbox((0, 0), credit, font=font)[2] > OUT_W - 16:
            while len(credit) > 20 and draw.textbbox((0, 0), credit + "…", font=font)[2] > OUT_W - 16:
                credit = credit[:-1]
            credit = credit.rstrip() + "…"
        draw.rectangle((0, photo_h, OUT_W, OUT_H), fill=(246, 242, 235))
        draw.line((0, photo_h, OUT_W, photo_h), fill=(222, 216, 207), width=1)
        bbox = draw.textbbox((0, 0), credit, font=font)
        text_h = bbox[3] - bbox[1]
        text_y = photo_h + (strip_h - text_h) // 2 - bbox[1]
        draw.text((8, text_y), credit, font=font, fill=(92, 84, 78))
        out_path = os.path.join(OUT_DIR, card_id + ".webp")
        im.save(out_path, "WEBP", quality=QUALITY, method=6)
        size = os.path.getsize(out_path)
        total += size
        print(f"{card_id}: {size} bytes")
        credits.append((card_id, entry))
    if missing:
        print("MISSING:", len(missing), missing)
    print(f"Total: {total} bytes")
    if credits:
        lines = [
            "# Article image credits",
            "",
            "Each image is cropped to 16:9 and has a small credit line drawn at the bottom.",
            "The full source page, author and licence are listed below.",
            "",
        ]
        for card_id, entry in credits:
            title = entry['title'].replace('File:', '')
            lines.append(f"- **{card_id}** — {title} — {entry['author']} — {entry['license_label']}")
            if entry.get('license_url'):
                lines.append(f"  - Licence: {entry['license_url']}")
            if entry.get('page_url'):
                lines.append(f"  - Source: {entry['page_url']}")
        with open(os.path.join(OUT_DIR, "CREDITS.md"), "w", encoding="utf-8") as handle:
            handle.write("\n".join(lines) + "\n")


def main():
    command = sys.argv[1] if len(sys.argv) > 1 else "build"
    if command == "search":
        only = set(sys.argv[2:]) or None
        search_all(only)
        make_sheets()
    elif command == "sheets":
        make_sheets()
    elif command == "build":
        build()
    else:
        print(__doc__)


if __name__ == "__main__":
    main()
