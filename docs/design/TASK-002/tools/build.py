"""Build tokens.json (+ tokens.css) for amigo from ramps.py. Usage: python build.py <tokens.json> <tokens.css>"""
import json, sys
from collections import OrderedDict
from ramps import palette, lstar, hexs

def rgb(h):
    h = h.lstrip("#")
    return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4))

def gray(h):
    """same luminance, zero chroma (wire mode)."""
    r, g, b = rgb(h)
    lin = lambda c: (c / 255) / 12.92 if c / 255 <= 0.04045 else ((c / 255 + 0.055) / 1.055) ** 2.4
    Y = 0.2126 * lin(r) + 0.7152 * lin(g) + 0.0722 * lin(b)
    return hexs((Y, Y, Y))

S = ["surface", "surface-dim", "surface-bright", "surface-container-lowest", "surface-container-low",
     "surface-container", "surface-container-high", "surface-container-highest", "surface-variant"]
SA = [x for x in S[:8] if x != "surface-dim"]  # accent text never sits on surface-dim
SKY = ["sky-zenith", "sky-high", "sky-low"]

# role: (light ref, dark ref, category, contrast_on, contrast_kind, alpha)
R = OrderedDict()
def role(name, light, dark, cat, on=None, kind=None, alpha=None):
    R[name] = (light, dark, cat, on, kind, alpha)

# action
role("primary", "magenta.40", "magenta.80", "action", SA, "text")
role("on-primary", "magenta.100", "magenta.20", "action", "primary", "text")
role("primary-container", "magenta.90", "magenta.30", "action")
role("on-primary-container", "magenta.10", "magenta.90", "action", "primary-container", "body")
role("inverse-primary", "magenta.80", "magenta.40", "action", "inverse-surface", "text")
role("secondary", "coral.40", "coral.80", "action", SA, "text")
role("on-secondary", "coral.100", "coral.20", "action", "secondary", "text")
role("secondary-container", "coral.90", "coral.30", "action")
role("on-secondary-container", "coral.10", "coral.90", "action", "secondary-container", "body")
role("tertiary", "turquesa.40", "turquesa.80", "action", SA, "text")
role("on-tertiary", "turquesa.100", "turquesa.20", "action", "tertiary", "text")
role("tertiary-container", "turquesa.90", "turquesa.30", "action")
role("on-tertiary-container", "turquesa.10", "turquesa.90", "action", "tertiary-container", "body")
for hue, p in (("magenta", "primary"), ("coral", "secondary"), ("turquesa", "tertiary")):
    role(p + "-fixed", hue + ".90", hue + ".90", "action")
    role(p + "-fixed-dim", hue + ".80", hue + ".80", "action")
    role("on-" + p + "-fixed", hue + ".10", hue + ".10", "action", [p + "-fixed", p + "-fixed-dim"], "text")
    role("on-" + p + "-fixed-variant", hue + ".30", hue + ".30", "action", p + "-fixed", "text")
# surface
role("surface", "areia.98", "noite.6", "surface")
role("surface-dim", "areia.87", "noite.6", "surface")
role("surface-bright", "areia.98", "noite.24", "surface")
role("surface-container-lowest", "areia.100", "noite.4", "surface")
role("surface-container-low", "areia.96", "noite.10", "surface")
role("surface-container", "areia.94", "noite.12", "surface")
role("surface-container-high", "areia.92", "noite.17", "surface")
role("surface-container-highest", "areia.90", "noite.22", "surface")
role("surface-variant", "noite.90", "noite.30", "surface")
role("inverse-surface", "noite.20", "areia.90", "surface")
role("surface-tint", "magenta.40", "magenta.80", "surface")
# content
role("on-surface", "noite.10", "areia.90", "content", S, "body")
role("on-surface-variant", "noite.30", "noite.80", "content", S, "text")
role("inverse-on-surface", "areia.95", "noite.20", "content", "inverse-surface", "text")
role("disabled-content", "noite.10", "areia.90", "content", "surface", "exempt", 0.38)
role("disabled-container", "noite.10", "areia.90", "content", None, None, 0.12)
# structure
role("outline", "noite.50", "noite.60", "structure", S[:8], "ui")
role("outline-variant", "noite.80", "noite.30", "structure", "surface", "exempt")
# feedback
for st, hue in (("error", "erro"), ("success", "sucesso"), ("warning", "aviso")):
    role(st, hue + ".40", hue + ".80", "feedback", SA, "text")
    role("on-" + st, hue + ".100", hue + ".20", "feedback", st, "text")
    role(st + "-container", hue + ".90", hue + ".30", "feedback")
    role("on-" + st + "-container", hue + ".10", hue + ".90", "feedback", st + "-container", "body")
# interaction
role("focus-ring", "turquesa.40", "turquesa.80", "interaction", S[:8] + ["primary-container"], "ui")
role("scrim", "noite.4", "noite.4", "interaction", None, None, 0.56)
# brand effects: letreiro (neon sign), glow, sky, sun, sea, scratch-off
role("letreiro-primary", "magenta.40", "magenta.90", "brand", ["surface", "surface-container-low"] + SKY, "large")
role("letreiro-tertiary", "turquesa.40", "turquesa.90", "brand", ["surface", "surface-container-low"] + SKY, "large")
role("glow-primary", "turquesa.80", "magenta.60", "brand")
role("glow-tertiary", "magenta.80", "turquesa.70", "brand")
role("sky-zenith", "noite.90", "noite.4", "brand")
role("sky-high", "magenta.90", "noite.17", "brand")
role("sky-low", "coral.90", "magenta.20", "brand")
role("sky-horizon", "coral.80", "coral.40", "brand")
role("sun-top", "coral.70", "coral.80", "brand")
role("sun-bottom", "magenta.60", "magenta.60", "brand")
role("sea", "turquesa.70", "turquesa.60", "brand")
role("on-sky", "noite.10", "areia.95", "brand", SKY, "body")
role("on-sky-variant", "noite.30", "noite.80", "brand", SKY[:2], "text")
role("scratch-foil", "noite.80", "noite.80", "brand")
role("scratch-sheen-a", "magenta.90", "magenta.90", "brand", None, None, 0.55)
role("scratch-sheen-b", "turquesa.90", "turquesa.90", "brand", None, None, 0.55)
role("on-scratch-foil", "noite.10", "noite.10", "brand", "scratch-foil", "text")

def res(ref):
    hue, t = ref.split(".")
    return palette[hue][t]

color = OrderedDict()
for name, (l, d, cat, on, kind, alpha) in R.items():
    e = OrderedDict(light=res(l), dark=res(d), ref={"light": l, "dark": d}, category=cat)
    if alpha is not None:
        e["alpha"] = alpha
    if on:
        e["contrast_on"] = on
    if kind:
        e["contrast_kind"] = kind
    color[name] = e

component = OrderedDict([
    ("button.primary.container", "primary"), ("button.primary.label", "on-primary"),
    ("button.primary.glow", "glow-primary"),
    ("button.secondary.container", "secondary-container"), ("button.secondary.label", "on-secondary-container"),
    ("button.text.label", "primary"),
    ("button.danger.container", "error"), ("button.danger.label", "on-error"),
    ("button.disabled.container", "disabled-container"), ("button.disabled.label", "disabled-content"),
    ("textfield.outline", "outline"), ("textfield.outline-focused", "primary"), ("textfield.outline-error", "error"),
    ("textfield.label", "on-surface-variant"), ("textfield.input", "on-surface"),
    ("textfield.supporting", "on-surface-variant"), ("textfield.error", "error"),
    ("chip.pendente.outline", "outline"), ("chip.pendente.label", "on-surface-variant"),
    ("chip.revelou.container", "success-container"), ("chip.revelou.label", "on-success-container"),
    ("chip.contagem.container", "secondary-container"), ("chip.contagem.label", "on-secondary-container"),
    ("listitem.participante.container", "surface-container-low"), ("listitem.participante.name", "on-surface"),
    ("listitem.participante.supporting", "on-surface-variant"), ("listitem.participante.icon", "on-surface-variant"),
    ("card.grupo.container", "surface-container"), ("card.grupo.title", "on-surface"),
    ("card.grupo.meta", "on-surface-variant"), ("card.grupo.border", "outline-variant"),
    ("appbar.container", "surface"), ("appbar.container-scrolled", "surface-container"),
    ("appbar.title", "on-surface"), ("appbar.icon", "on-surface"),
    ("dialog.container", "surface-container-high"), ("dialog.title", "on-surface"),
    ("dialog.body", "on-surface-variant"), ("dialog.scrim", "scrim"),
    ("sheet.container", "surface-container-low"), ("sheet.handle", "on-surface-variant"),
    ("snackbar.container", "inverse-surface"), ("snackbar.label", "inverse-on-surface"),
    ("snackbar.action", "inverse-primary"),
    ("progress.indicator", "primary"), ("progress.track", "surface-container-highest"),
    ("progress.label", "on-surface"),
    ("empty.art", "letreiro-primary"), ("empty.title", "on-surface"), ("empty.body", "on-surface-variant"),
    ("raspadinha.foil", "scratch-foil"), ("raspadinha.sheen-a", "scratch-sheen-a"),
    ("raspadinha.sheen-b", "scratch-sheen-b"), ("raspadinha.label", "on-scratch-foil"),
    ("raspadinha.card", "surface-container-highest"), ("raspadinha.name", "on-surface"),
    ("raspadinha.caption", "on-surface-variant"), ("raspadinha.border", "outline-variant"),
    ("raspadinha.glow", "glow-primary"),
    ("letreiro.primary.text", "letreiro-primary"), ("letreiro.primary.glow", "glow-primary"),
    ("letreiro.tertiary.text", "letreiro-tertiary"), ("letreiro.tertiary.glow", "glow-tertiary"),
    ("ceu.zenith", "sky-zenith"), ("ceu.high", "sky-high"), ("ceu.low", "sky-low"),
    ("ceu.horizon", "sky-horizon"), ("ceu.sun-top", "sun-top"), ("ceu.sun-bottom", "sun-bottom"),
    ("ceu.sea", "sea"), ("ceu.text", "on-sky"),
    ("focus.ring", "focus-ring"),
])

F_D = "Righteous"
F_B = "Lexend"
type_ = OrderedDict()
for n, fam, size, lh, w, tr in [
    ("displayLarge", "display", 56, 64, 400, -0.5), ("displayMedium", "display", 44, 52, 400, 0),
    ("displaySmall", "display", 36, 44, 400, 0),
    ("headlineLarge", "body", 32, 40, 700, 0), ("headlineMedium", "body", 28, 36, 700, 0),
    ("headlineSmall", "body", 24, 32, 700, 0),
    ("titleLarge", "body", 22, 28, 600, 0), ("titleMedium", "body", 18, 24, 600, 0.1),
    ("titleSmall", "body", 16, 22, 600, 0.1),
    ("bodyLarge", "body", 18, 28, 400, 0), ("bodyMedium", "body", 16, 24, 400, 0),
    ("bodySmall", "body", 14, 20, 400, 0.1),
    ("labelLarge", "body", 16, 20, 600, 0.1), ("labelMedium", "body", 14, 18, 600, 0.2),
    ("labelSmall", "body", 12, 16, 600, 0.4),
    ("revealName", "body", 40, 48, 800, -0.25),
]:
    type_[n] = OrderedDict(family=fam, size=size, lineHeight=lh, weight=w, tracking=tr)

tokens = OrderedDict()
tokens["$meta"] = OrderedDict(
    product="Amigo Oculto", version="1.0.0", task="TASK-002", source=".factory/design-system.md",
    generator="docs/design/TASK-002/tools/build.py (python build.py <tokens.json> <tokens.css>)",
    note="tone = CIELAB L* (like Material HCT tone); ramps generated in OKLCH at fixed hue, chroma tapered "
         "and gamut-clamped. Units: dp (Android) = px in the prototype; type size in sp.")
tokens["palette"] = OrderedDict((k, OrderedDict(v)) for k, v in palette.items())
tokens["palette"]["$hues"] = {"magenta": 354, "coral": 46, "turquesa": 196, "noite": 296, "areia": 52,
                              "erro": 27, "sucesso": 152, "aviso": 80}
tokens["color"] = color
tokens["component"] = component
tokens["font"] = OrderedDict(
    display=OrderedDict(name=F_D, license="OFL-1.1", files=["righteous_regular.ttf"], weights=[400], glyphs="latin + latin-ext (pt-BR ok)",
                        fallback="sans-serif-condensed (Roboto Condensed) bold",
                        use="letreiro, wordmark e títulos fixos de até 4 palavras; nunca nome digitado"),
    body=OrderedDict(name=F_B, license="OFL-1.1", files=["lexend_variable.ttf"], axis="wght 100-900 (FontVariation, API 26+)",
                     weights=[400, 500, 600, 700, 800], fallback="sans-serif (Roboto)"))
tokens["type"] = type_
tokens["space"] = OrderedDict([("0", 0), ("1", 4), ("2", 8), ("3", 12), ("4", 16), ("5", 20), ("6", 24),
                               ("8", 32), ("10", 40), ("12", 48), ("16", 64)])
tokens["radius"] = OrderedDict([("none", 0), ("xs", 6), ("sm", 10), ("md", 16), ("lg", 24), ("xl", 32),
                                ("full", 999)])
tokens["elevation"] = OrderedDict([
    ("0", {"dp": 0, "dark": "surface"}), ("1", {"dp": 1, "dark": "surface-container-low"}),
    ("2", {"dp": 3, "dark": "surface-container"}), ("3", {"dp": 6, "dark": "surface-container-high"}),
    ("4", {"dp": 8, "dark": "surface-container-highest"})])
tokens["glow"] = OrderedDict([
    ("$doc", "dark = lit neon (blur layers, color glow-*); light = painted sign by day (hard offset, no blur); "
             "flat = no-blur fallback in both themes (stroke + radial halo)"),
    ("soft", {"dark": {"blur": [8], "alpha": [0.55]}, "light": {"offset": [0, 2], "blur": 0, "alpha": 1}}),
    ("sign", {"dark": {"blur": [2, 10, 24], "alpha": [0.9, 0.6, 0.35]},
              "light": {"offset": [2, 2], "blur": 0, "alpha": 1}}),
    ("hero", {"dark": {"blur": [3, 16, 40], "alpha": [0.95, 0.65, 0.4]},
              "light": {"offset": [3, 3], "blur": 0, "alpha": 1}}),
    ("flat", {"stroke": 2, "halo": "radial", "haloRadius": 1.4, "haloAlpha": {"dark": 0.35, "light": 0.5}}),
])
tokens["state"] = OrderedDict(hover=0.08, focus=0.10, pressed=0.10, dragged=0.16, disabledContent=0.38,
                              disabledContainer=0.12)
tokens["motion"] = OrderedDict(
    duration=OrderedDict(instant=0, fade=120, fast=120, base=220, slow=360, reveal=480, flicker=900, hint=1600),
    easing=OrderedDict(standard="cubic-bezier(.2,0,0,1)", decelerate="cubic-bezier(0,0,0,1)",
                       accelerate="cubic-bezier(.3,0,1,1)", emphasizedDecelerate="cubic-bezier(.05,.7,.1,1)",
                       emphasizedAccelerate="cubic-bezier(.3,0,.8,.15)"),
    spring=OrderedDict(reveal={"dampingRatio": 0.6, "stiffness": 380},
                       press={"dampingRatio": 1.0, "stiffness": 1500}),
    reduce=OrderedDict(keep=["fade"], collapseToZero=["fast", "base", "slow", "reveal", "flicker", "hint"],
                       glow="static", scratchHint="off"))
tokens["breakpoint"] = OrderedDict(compact=0, medium=600, expanded=840)
tokens["layout"] = OrderedDict(gutterNarrow=16, gutter=20, gutterMedium=24, narrowBelow=360, contentMax=560,
                               touchTarget=48, buttonHeight=56, buttonHeightCompact=48, appBar=64,
                               bottomBarPadding=16, raspadinhaAspect="4:3", raspadinhaMaxWidth=360)

json.dump(tokens, open(sys.argv[1], "w", encoding="utf-8"), indent=2, ensure_ascii=False)

# ---------- tokens.css ----------
def alpha_css(h, a):
    return h if a is None else "%s%02X" % (h, round(a * 255))

def theme_block(t):
    out = ["  color-scheme: %s;" % t]
    for name, (l, d, cat, on, kind, alpha) in R.items():
        out.append("  --color-%s: %s;" % (name, alpha_css(color[name][t], alpha)))
    for k, v in component.items():
        out.append("  --%s: var(--color-%s);" % (k.replace(".", "-"), v))
    return "\n".join(out)

def glow_vars(t):
    if t == "dark":
        def g(spec, c):
            return ", ".join("0 0 %dpx color-mix(in srgb, var(%s) %d%%, transparent)" % (b, c, a * 100)
                             for b, a in zip(spec["blur"], spec["alpha"]))
        gl = tokens["glow"]
        rows = []
        for c, cv in (("primary", "--color-glow-primary"), ("tertiary", "--color-glow-tertiary")):
            for lvl in ("soft", "sign", "hero"):
                rows.append("  --glow-%s-%s: %s;" % (lvl, c, g(gl[lvl]["dark"], cv)))
        rows.append("  --halo-alpha: 35%;")
        rows += ["  --elevation-%s: 0 0 0 0 transparent;" % k for k in tokens["elevation"]]
        return "\n".join(rows)
    rows = []
    for c, cv in (("primary", "--color-glow-primary"), ("tertiary", "--color-glow-tertiary")):
        for lvl, (x, y) in (("soft", (0, 2)), ("sign", (2, 2)), ("hero", (3, 3))):
            rows.append("  --glow-%s-%s: %dpx %dpx 0 var(%s);" % (lvl, c, x, y, cv))
    rows.append("  --halo-alpha: 50%;")
    for k, v in tokens["elevation"].items():
        dp = v["dp"]
        rows.append("  --elevation-%s: %s;" % (k, "0 0 0 0 transparent" if dp == 0 else
                    "0 %dpx %dpx color-mix(in srgb, var(--color-noite-shadow) 22%%, transparent), 0 1px 2px "
                    "color-mix(in srgb, var(--color-noite-shadow) 18%%, transparent)" % (dp, dp * 2)))
    return "\n".join(rows)

css = []
css.append("/* amigo — design tokens (TASK-002). GENERATED from .factory/tokens.json — do not edit by hand.\n"
           "   Light on :root, dark under [data-theme=\"dark\"] and prefers-color-scheme, grays under [data-mode=\"wire\"].\n"
           "   Fonts: Righteous + Lexend (OFL) from ./fonts/, system fallbacks when absent. 1px here = 1dp on Android. */")
css.append("@font-face{font-family:\"Righteous\";src:url(\"./fonts/Righteous-Regular.ttf\") format(\"truetype\");font-weight:400;font-display:swap}")
css.append("@font-face{font-family:\"Lexend\";src:url(\"./fonts/Lexend-Variable.ttf\") format(\"truetype\");font-weight:100 900;font-display:swap}")
base = [":root {", "  color-scheme: light dark;",
        "  --font-display: \"Righteous\", \"Roboto Condensed\", \"Arial Narrow\", system-ui, sans-serif;",
        "  --font-body: \"Lexend\", system-ui, -apple-system, \"Segoe UI\", Roboto, sans-serif;"]
for n, t in type_.items():
    fam = "var(--font-display)" if t["family"] == "display" else "var(--font-body)"
    base.append("  --type-%s: %d %dpx/%dpx %s; --track-%s: %spx;" % (n, t["weight"], t["size"], t["lineHeight"],
                                                                    fam, n, t["tracking"]))
for k, v in tokens["space"].items():
    base.append("  --space-%s: %dpx;" % (k, v))
for k, v in tokens["radius"].items():
    base.append("  --radius-%s: %dpx;" % (k, v))
for k, v in tokens["state"].items():
    base.append("  --state-%s: %d%%;" % (k, round(v * 100)))
for k, v in tokens["motion"]["duration"].items():
    base.append("  --dur-%s: %dms;" % (k, v))
for k, v in tokens["motion"]["easing"].items():
    base.append("  --ease-%s: %s;" % (k, v))
for k, v in tokens["layout"].items():
    if isinstance(v, int):
        base.append("  --layout-%s: %dpx;" % (k, v))
base.append("  --glow-flat-stroke: %dpx;" % tokens["glow"]["flat"]["stroke"])
base.append("  --color-noite-shadow: %s;" % palette["noite"]["10"])
base.append("}")
css.append("\n".join(base))
css.append(":root, [data-theme=\"light\"] {\n%s\n%s\n}" % (theme_block("light"), glow_vars("light")))
css.append("[data-theme=\"dark\"] {\n%s\n%s\n}" % (theme_block("dark"), glow_vars("dark")))
css.append("@media (prefers-color-scheme: dark) {\n  :root:not([data-theme=\"light\"]) {\n%s\n%s\n  }\n}" %
           (theme_block("dark"), glow_vars("dark")))
wire = []
for t, sel in (("light", "[data-mode=\"wire\"]"), ("dark", "[data-theme=\"dark\"][data-mode=\"wire\"]")):
    rows = ["  --color-%s: %s;" % (n, alpha_css(gray(color[n][t]), R[n][5])) for n in R]
    rows.append("  --glow-soft-primary: none; --glow-sign-primary: none; --glow-hero-primary: none;")
    rows.append("  --glow-soft-tertiary: none; --glow-sign-tertiary: none; --glow-hero-tertiary: none;")
    css.append("%s {\n%s\n}" % (sel, "\n".join(rows)))
css.append("@media (prefers-color-scheme: dark) {\n  :root:not([data-theme=\"light\"])[data-mode=\"wire\"] {\n%s\n  }\n}" %
           "\n".join("    --color-%s: %s;" % (n, alpha_css(gray(color[n]["dark"]), R[n][5])) for n in R))
reduce = "\n".join("  --dur-%s: 0ms;" % k for k in tokens["motion"]["reduce"]["collapseToZero"])
css.append("@media (prefers-reduced-motion: reduce) {\n  :root {\n%s\n  }\n}" % reduce.replace("  --", "    --"))
css.append("[data-motion=\"reduce\"] {\n%s\n}" % reduce)
css.append("@media (prefers-contrast: more) {\n  :root {\n    --color-outline: var(--color-on-surface-variant);\n"
           "    --color-outline-variant: var(--color-outline);\n  }\n}")
css.append("@media (forced-colors: active) {\n  :root { --glow-soft-primary: none; --glow-sign-primary: none; "
           "--glow-hero-primary: none; --glow-soft-tertiary: none; --glow-sign-tertiary: none; --glow-hero-tertiary: none; }\n}")
open(sys.argv[2], "w", encoding="utf-8", newline="\n").write("\n\n".join(css) + "\n")
print("roles", len(R), "components", len(component))
