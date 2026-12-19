#!/usr/bin/env python3
"""Generate the shared Dixlen icon catalog + Android vectors from web icons.tsx.

Usage: generate-icons.py /path/to/frontend/components/icons.tsx
Outputs (relative to this repo): design/icons.json, design/icons.html,
app/src/main/res/drawable/ic_dx_*.xml. The web component stays the source;
never hand-edit the generated Android vectors.
"""
import html, json, math, re, sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
SRC = Path(sys.argv[1]).read_text()

def snake(name):
    s = re.sub(r'(.)([A-Z][a-z]+)', r'\1_\2', name)
    return re.sub(r'([a-z0-9])([A-Z])', r'\1_\2', s).lower()

def attrs(tag):
    return dict(re.findall(r'(\w+)=(?:"([^"]*)"|\{([^}]*)\})', tag) and
                [(m.group(1), m.group(2) or m.group(3)) for m in re.finditer(r'(\w+)=(?:"([^"]*)"|\{([^}]*)\})', tag)])

def circle_path(cx, cy, r):
    return f"M{cx-r} {cy}a{r} {r} 0 1 0 {2*r} 0a{r} {r} 0 1 0 {-2*r} 0"

def rect_path(x, y, w, h, rx=0):
    rx = min(rx, w/2, h/2)
    if not rx: return f"M{x} {y}h{w}v{h}h{-w}z"
    return (f"M{x+rx} {y}h{w-2*rx}a{rx} {rx} 0 0 1 {rx} {rx}v{h-2*rx}"
            f"a{rx} {rx} 0 0 1 {-rx} {rx}h{-(w-2*rx)}a{rx} {rx} 0 0 1 {-rx} {-rx}"
            f"v{-(h-2*rx)}a{rx} {rx} 0 0 1 {rx} {-rx}z")

def dashed_circle(cx, cy, r, dash=3.4, gap=3.0):
    # Approximate SVG stroke-dasharray with arc segments (vector drawables
    # have no dash support).
    total = 2 * math.pi * r; parts = []; pos = 0.0
    while pos < total:
        a0 = pos / r - math.pi/2; a1 = min(pos+dash, total)/r - math.pi/2
        x0, y0 = cx+r*math.cos(a0), cy+r*math.sin(a0)
        x1, y1 = cx+r*math.cos(a1), cy+r*math.sin(a1)
        parts.append(f"M{x0:.2f} {y0:.2f}A{r} {r} 0 0 1 {x1:.2f} {y1:.2f}")
        pos += dash + gap
    return "".join(parts)

GIF_LETTERS = "M8.6 10.2a1.9 1.9 0 1 0 .4 2.4H7.6M11 9v6M13.8 15V9h2.6M13.8 12h2"

def elements(body, mode):
    """Return list of dicts: path data + paint overrides."""
    out = []
    # Drop conditional wrappers but keep both branches handled by caller.
    for m in re.finditer(r'<(path|circle|rect|Dot|text)\b([^>]*?)(/>|>(.*?)</text>)', body, re.S):
        kind, raw = m.group(1), m.group(2)
        a = attrs(raw)
        if kind == 'text':
            out.append({'d': GIF_LETTERS, 'fill': 'none', 'strokeWidth': 1.1}); continue
        if kind == 'Dot':
            out.append({'d': circle_path(float(a['cx']), float(a['cy']), float(a.get('r', 1.15))), 'fill': 'currentColor', 'stroke': 'none'}); continue
        if kind == 'circle':
            cx, cy, r = float(a['cx']), float(a['cy']), float(a['r'])
            d = dashed_circle(cx, cy, r) if 'strokeDasharray' in raw else circle_path(cx, cy, r)
        elif kind == 'rect':
            d = rect_path(float(a['x']), float(a['y']), float(a['width']), float(a['height']), float(a.get('rx', 0)))
        else:
            d = a.get('d', '')
            if d == '{d}': d = HEART_D
        e = {'d': d}
        if 'fill' in a: e['fill'] = a['fill']
        if 'stroke' in a: e['stroke'] = a['stroke']
        if 'strokeWidth' in a: e['strokeWidth'] = float(a['strokeWidth'])
        if a.get('fillRule') == 'evenodd': e['fillRule'] = 'evenodd'
        out.append(e)
    return out

HEART_D = "M12 20.5C6.5 16.8 3.2 13.5 3.2 9.9 3.2 7.2 5.2 5 7.8 5c1.7 0 3.2.9 4.2 2.3C13 5.9 14.5 5 16.2 5c2.6 0 4.6 2.2 4.6 4.9 0 3.6-3.3 6.9-8.8 10.6z"

# Split exported functions.
funcs = re.split(r'\nexport function ', SRC)[1:]
icons = []
for f in funcs:
    name = f.split('(')[0].strip()
    short = name[4:] if name.startswith('Icon') else name
    variants = []
    if 'p.filled' in f or 'filled?' in f.split('{')[0]:
        # filled branch first (igFill), then outline (igBase)
        fill_part = f.split('igFill')[1].split('return igBase')[0] if 'igFill' in f else ''
        base_part = f.split('return igBase')[-1] if 'igBase' in f else ''
        if short == 'IgHeart':
            variants = [('filled', 'fill', '<path d={d} />'), ('', 'ig', '<path d={d} />')]
        else:
            variants = [('filled', 'fill', fill_part), ('', 'ig', base_part)]
    elif short == 'Volume':
        head = f.split('{p.muted')[0]
        muted = head + f.split('? (')[1].split(') : (')[0]
        loud = head + f.split(') : (')[1]
        variants = [('', 'ig', loud), ('muted', 'ig', muted)]
    elif 'fillBase' in f:
        variants = [('', 'fill', f)]
    elif 'igBase' in f or 'igFill' in f:
        variants = [('', 'fill' if 'igFill' in f and 'igBase' not in f else 'ig', f)]
    else:
        variants = [('', 'base', f)]
    for suffix, mode, body in variants:
        els = elements(body, mode)
        if not els: continue
        stroke = {'base': 1.8, 'ig': 2.0, 'fill': 0}[mode]
        icons.append({'name': short + (suffix.capitalize() if suffix else ''),
                      'webComponent': name, 'variant': suffix or 'default',
                      'resource': 'ic_dx_' + snake(short + (suffix.capitalize() if suffix else '')),
                      'viewBox': '0 0 24 24', 'strokeWidth': stroke, 'elements': els})

def android_color(c):
    return {'currentColor': '#FF000000', '#fff': '#FFFFFFFF', '#1ABCFF': '#FF1ABCFF'}.get(c, c)

draw_dir = ROOT / 'app/src/main/res/drawable'; draw_dir.mkdir(parents=True, exist_ok=True)
for old in draw_dir.glob('ic_dx_*.xml'): old.unlink()
for icon in icons:
    paths = []
    for e in icon['elements']:
        fill = e.get('fill', 'currentColor' if icon['strokeWidth'] == 0 else 'none')
        stroke = e.get('stroke', 'none' if icon['strokeWidth'] == 0 else 'currentColor')
        p = [f'android:pathData="{html.escape(e["d"], quote=True)}"']
        if fill != 'none': p.append(f'android:fillColor="{android_color(fill)}"')
        if e.get('fillRule'): p.append('android:fillType="evenOdd"')
        if stroke != 'none':
            p += [f'android:strokeColor="{android_color(stroke)}"',
                  f'android:strokeWidth="{e.get("strokeWidth", icon["strokeWidth"])}"',
                  'android:strokeLineCap="round"', 'android:strokeLineJoin="round"']
        paths.append('    <path ' + '\n        '.join(p) + ' />')
    (draw_dir / (icon['resource'] + '.xml')).write_text(
        '<?xml version="1.0" encoding="utf-8"?>\n<!-- GENERATED from web icons.tsx via design/generate-icons.py. Do not edit. -->\n'
        '<vector xmlns:android="http://schemas.android.com/apk/res/android"\n'
        '    android:width="24dp" android:height="24dp"\n'
        '    android:viewportWidth="24" android:viewportHeight="24">\n'
        + '\n'.join(paths) + '\n</vector>\n')

(ROOT / 'design/icons.json').write_text(json.dumps(
    {'source': 'MrtinMlr/Dixlen frontend/components/icons.tsx', 'count': len(icons), 'icons': icons},
    indent=1, ensure_ascii=False) + '\n')

def svg(icon):
    parts = []
    for e in icon['elements']:
        fill = e.get('fill', 'currentColor' if icon['strokeWidth'] == 0 else 'none')
        stroke = e.get('stroke', 'none' if icon['strokeWidth'] == 0 else 'currentColor')
        sw = e.get('strokeWidth', icon['strokeWidth'])
        parts.append(f'<path d="{html.escape(e["d"], quote=True)}" fill="{fill}" stroke="{stroke}" '
                     f'stroke-width="{sw}" stroke-linecap="round" stroke-linejoin="round"'
                     + (' fill-rule="evenodd"' if e.get('fillRule') else '') + '/>')
    return '<svg viewBox="0 0 24 24" width="34" height="34">' + ''.join(parts) + '</svg>'

cards = '\n'.join(
    f'<figure data-name="{icon["name"].lower()}">{svg(icon)}<figcaption>{icon["name"]}'
    f'<small>{icon["webComponent"]} · {icon["resource"]}</small></figcaption></figure>' for icon in icons)
(ROOT / 'design/icons.html').write_text(f'''<!doctype html>
<html lang="en"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>Dixlen design system — icons</title>
<style>body{{font-family:Inter,system-ui,sans-serif;margin:0;background:#fafafa;color:#17171c}}
header{{padding:28px;position:sticky;top:0;background:#fafafae8;backdrop-filter:blur(8px)}}
h1{{margin:0 0 6px}}p{{color:#4f525e;max-width:720px}}input{{padding:10px 14px;border:1px solid #e2e2e8;border-radius:10px;width:min(420px,90vw)}}
main{{display:grid;grid-template-columns:repeat(auto-fill,minmax(150px,1fr));gap:12px;padding:0 28px 40px}}
figure{{margin:0;background:#fff;border:1px solid #e2e2e8;border-radius:14px;padding:18px;text-align:center}}
figcaption{{font-weight:600;font-size:13px;margin-top:10px;word-break:break-word}}small{{display:block;color:#646874;font-weight:400;margin-top:3px}}
@media(prefers-color-scheme:dark){{body{{background:#0c0c0f;color:#f2f2f4}}header{{background:#0c0c0fe8}}figure{{background:#141419;border-color:#282830}}p,small{{color:#b8b8c2}}input{{background:#141419;color:#f2f2f4;border-color:#282830}}}}
</style></head><body>
<header><h1>Dixlen icons</h1><p>{len(icons)} icons from the shared design system. Source of truth: web
<code>frontend/components/icons.tsx</code>; Android vectors are generated from the same paths
(<code>design/generate-icons.py</code> → <code>res/drawable/ic_dx_*.xml</code>). Tokens: <code>design/tokens.json</code>.</p>
<input id="q" type="search" placeholder="Search icons…" oninput="for(const f of document.querySelectorAll('figure'))f.style.display=f.dataset.name.includes(this.value.toLowerCase())?'':'none'"></header>
<main>{cards}</main></body></html>\n''')
print(f'{len(icons)} icons -> design/icons.json, design/icons.html, res/drawable/ic_dx_*.xml')
