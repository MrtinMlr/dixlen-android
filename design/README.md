# Dixlen shared design system

`tokens.json` in the web repository is the single source of truth for colour, typography, spacing, radius, motion, icon and component sizes. The Android repository vendors an identical snapshot so it can build standalone; sync that snapshot from the web repository before an Android release and never edit generated files.

## Change a design value once

1. Edit `design/tokens.json` in the web repository.
2. Run `npm --prefix frontend run design:tokens` to regenerate web CSS.
3. Copy `design/tokens.json` and `design/generate.mjs` to `dixlen-android/design/`, then run `node design/generate.mjs --target=android` there.
4. Run the web check (`npm --prefix frontend run design:check`) and Android generator with `--check`.
5. Compare the same screen on web and Android at phone width before shipping either.

Generated outputs:

- Web: `frontend/app/design-tokens.css` (`--dixlen-*`, with `.dark` overrides)
- Android: `app/src/main/java/com/dixlen/android/DesignTokens.kt` (`DesignTokens.*`)

Component layout and behaviour that cannot be expressed as a token must follow `parity-checklist.md` in both repositories. A design change is not done until both platforms match or the difference is an explicit platform convention.

## Icons (web catalog, used on Android)

All web icons live in one catalog so Android uses the exact web glyphs, not
hand-drawn or Material replacements:

- Catalog (open in a browser): `design/icons.html`
- Machine-readable list: `design/icons.json` (name, web component, Android resource, paths)
- Source of truth: web `frontend/components/icons.tsx`
- Regenerate: `python3 design/generate-icons.py /path/to/Dixlen/frontend/components/icons.tsx`
- Generated Android vectors: `app/src/main/res/drawable/ic_dx_*.xml`, wired in `Icons.kt`

When a web icon changes, rerun the generator; never edit `ic_dx_*.xml` by hand.
