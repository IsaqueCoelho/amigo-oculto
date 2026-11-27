"""Generate OKLCH tonal ramps (tone = CIELAB L*, like Material HCT tone) for the amigo design system."""
import json, math, sys

def oklch_to_lin(L, C, h):
    a, b = C * math.cos(math.radians(h)), C * math.sin(math.radians(h))
    l_ = L + 0.3963377774 * a + 0.2158037573 * b
    m_ = L - 0.1055613458 * a - 0.0638541728 * b
    s_ = L - 0.0894841775 * a - 1.2914855480 * b
    l, m, s = l_ ** 3, m_ ** 3, s_ ** 3
    return (4.0767416621 * l - 3.3077115913 * m + 0.2309699292 * s,
            -1.2684380046 * l + 2.6097574011 * m - 0.3413193965 * s,
            -0.0041960863 * l - 0.7034186147 * m + 1.7076147010 * s)

def in_gamut(rgb):
    return all(-1e-7 <= c <= 1 + 1e-7 for c in rgb)

def lstar(rgb):
    Y = 0.2126 * rgb[0] + 0.7152 * rgb[1] + 0.0722 * rgb[2]
    f = Y ** (1 / 3) if Y > 0.008856 else 7.787 * Y + 16 / 116
    return 116 * f - 16

def enc(c):
    c = min(max(c, 0), 1)
    return 12.92 * c if c <= 0.0031308 else 1.055 * c ** (1 / 2.4) - 0.055

def hexs(rgb):
    return "#%02X%02X%02X" % tuple(round(enc(c) * 255) for c in rgb)

def maxc(L, h):
    lo, hi = 0.0, 0.4
    for _ in range(40):
        mid = (lo + hi) / 2
        if in_gamut(oklch_to_lin(L, mid, h)):
            lo = mid
        else:
            hi = mid
    return lo

def tone(t, h, c):
    if t <= 0:
        return "#000000"
    if t >= 100:
        return "#FFFFFF"
    lo, hi = 0.0, 1.0
    for _ in range(50):
        L = (lo + hi) / 2
        ce = min(c, maxc(L, h))
        if lstar(oklch_to_lin(L, ce, h)) < t:
            lo = L
        else:
            hi = L
    ce = min(c, maxc(L, h))
    return hexs(oklch_to_lin(L, ce, h))

def interp(anchors, t):
    ks = sorted(anchors)
    if t <= ks[0]:
        return anchors[ks[0]]
    for a, b in zip(ks, ks[1:]):
        if a <= t <= b:
            return anchors[a] + (anchors[b] - anchors[a]) * (t - a) / (b - a)
    return anchors[ks[-1]]

ACCENT_TONES = [0, 10, 20, 30, 40, 50, 60, 70, 80, 90, 95, 99, 100]
SURF_TONES = [0, 4, 6, 10, 12, 17, 20, 22, 24, 30, 40, 50, 60, 70, 80, 87, 90, 92, 94, 95, 96, 98, 99, 100]
TAPER = {0: 0, 10: 0.55, 20: 0.8, 30: 0.95, 40: 1, 60: 1, 70: 0.92, 80: 0.7, 90: 0.38, 95: 0.22, 99: 0.06, 100: 0}

SPEC = {
    # hue (OKLCH deg), peak chroma, tones, optional chroma anchors (absolute)
    "magenta": (354, 0.27, ACCENT_TONES, None),
    "coral": (46, 0.20, ACCENT_TONES, None),
    "turquesa": (196, 0.16, ACCENT_TONES, None),
    "noite": (296, None, SURF_TONES, {0: 0, 4: 0.05, 6: 0.065, 10: 0.085, 17: 0.10, 24: 0.105, 30: 0.10,
                                      40: 0.09, 50: 0.075, 60: 0.06, 70: 0.05, 80: 0.04, 90: 0.03, 94: 0.02,
                                      98: 0.01, 99: 0.005, 100: 0}),
    "areia": (52, None, SURF_TONES, {0: 0, 10: 0.015, 30: 0.025, 60: 0.03, 87: 0.026, 90: 0.024, 94: 0.02,
                                     96: 0.016, 98: 0.012, 99: 0.006, 100: 0}),
    "erro": (27, 0.21, ACCENT_TONES, None),
    "sucesso": (152, 0.16, ACCENT_TONES, None),
    "aviso": (80, 0.17, ACCENT_TONES, None),
}

palette = {}
for name, (h, peak, tones, anchors) in SPEC.items():
    ramp = {}
    for t in tones:
        c = interp(anchors, t) if anchors else peak * interp(TAPER, t)
        ramp[str(t)] = tone(t, h, c)
    palette[name] = ramp

if __name__ == "__main__":
    json.dump(palette, open(sys.argv[1], "w"), indent=1)
    for k, v in palette.items():
        print(k, " ".join("%s:%s" % (t, x) for t, x in v.items()))
