"""Generate re-themed icon copies for the Rosewater, Aether and Solstice skins."""
import re
from pathlib import Path

DRAWABLES = Path("app/src/main/res/drawable")
NAMES = [
    "calendar", "fertile", "notifications", "graph", "help", "settings", "info", "add",
    "note", "refresh", "export", "save", "phase_menstrual", "phase_follicular",
    "phase_ovulatory", "phase_luteal",
]

def transform(text: str, stroke: float | None) -> str:
    if stroke is not None:
        text = re.sub(r'strokeWidth="[0-9.]+"', f'strokeWidth="{stroke}"', text)
    return text

def write(name: str, text: str) -> None:
    (DRAWABLES / name).write_text(text, encoding="utf-8")

# Rosewater: soft, rounded, slightly heavier strokes (or filled glyphs from the warm set).
for base in NAMES:
    src = DRAWABLES / f"ic_{base}_warm.xml"
    if src.exists():
        write(f"ic_{base}_rosewater.xml", transform(src.read_text(encoding="utf-8"), 2.2))
    else:
        src = DRAWABLES / f"ic_{base}.xml"
        write(f"ic_{base}_rosewater.xml", src.read_text(encoding="utf-8"))

# Aether: delicate, hairline stroke icons.
for base in NAMES:
    src = DRAWABLES / f"ic_{base}_warm.xml"
    if src.exists():
        write(f"ic_{base}_aether.xml", transform(src.read_text(encoding="utf-8"), 1.25))
    else:
        src = DRAWABLES / f"ic_{base}.xml"
        write(f"ic_{base}_aether.xml", src.read_text(encoding="utf-8"))

# Solstice: bold, filled geometric glyphs based on the contrast set.
for base in NAMES:
    src = DRAWABLES / f"ic_{base}_contrast.xml"
    if src.exists():
        write(f"ic_{base}_solstice.xml", src.read_text(encoding="utf-8"))
    else:
        src = DRAWABLES / f"ic_{base}.xml"
        write(f"ic_{base}_solstice.xml", src.read_text(encoding="utf-8"))

def vector(body: str) -> str:
    return (
        '<vector xmlns:android="http://schemas.android.com/apk/res/android"\n'
        '    android:width="24dp"\n'
        '    android:height="24dp"\n'
        '    android:viewportWidth="24"\n'
        '    android:viewportHeight="24">\n'
        f"{body}</vector>\n"
    )

write("ic_today_rosewater.xml", vector(
    '    <path\n'
    '        android:fillColor="#FF000000"\n'
    '        android:pathData="M12,21.2l-1.3,-1.2C5.4,15.3 2,12.2 2,8.4C2,5.3 4.4,3 7.5,3c1.8,0 3.5,0.8 4.5,2.2C13,3.8 14.7,3 16.5,3C19.6,3 22,5.3 22,8.4c0,3.8 -3.4,6.9 -8.7,11.6L12,21.2z" />\n'
))
write("ic_today_aether.xml", vector(
    '    <path\n'
    '        android:fillColor="#00000000"\n'
    '        android:strokeColor="#FF000000"\n'
    '        android:strokeWidth="1.25"\n'
    '        android:strokeLineCap="round"\n'
    '        android:strokeLineJoin="round"\n'
    '        android:pathData="M3,17h18M6,17a6,6 0,0 1,12 0M12,4v2M4.9,7.9l1.4,1.4M19.1,7.9l-1.4,1.4" />\n'
))
write("ic_today_solstice.xml", vector(
    '    <path\n'
    '        android:fillColor="#00000000"\n'
    '        android:strokeColor="#FF000000"\n'
    '        android:strokeWidth="2"\n'
    '        android:strokeLineCap="round"\n'
    '        android:pathData="M12,2v3M12,19v3M2,12h3M19,12h3M4.9,4.9l2.1,2.1M17,17l2.1,2.1M19.1,4.9L17,7M7,17l-2.1,2.1M12,7a5,5 0,1 0,0 10a5,5 0,1 0,0 -10" />\n'
))

print("generated skin icons")
