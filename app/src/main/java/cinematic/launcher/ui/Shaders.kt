package cinematic.launcher.ui

import org.intellij.lang.annotations.Language

/**
 * Backgrounds drawn by the GPU. Each one defines `paint`, which gets the position from 0 to 1 and the same point centred
 * with y from -1 to 1. `phase` bends them as the app row scrolls, `time` makes them drift, `tone` is the light that takes
 * the colour of the app in front. `air` is 1 when the sky is bright, and light has to colour it instead of adding to it.
 */
@Language("AGSL")
private const val COMMON = """
uniform float2 size;
uniform float time;
uniform float phase;
uniform float air;
uniform float3 sky;
uniform float3 ground;
uniform float3 tone;
uniform float3 deep;
uniform float3 glow;

float2 turn(float2 p, float a) { float c = cos(a), s = sin(a); return float2(c * p.x - s * p.y, s * p.x + c * p.y); }
float hash(float2 p) { float3 q = fract(float3(p.xyx) * 0.1031); q += dot(q, q.yzx + 33.33); return fract((q.x + q.y) * q.z); }
float noise(float2 p) {
    float2 i = floor(p), f = fract(p);
    float2 u = f * f * f * (f * (f * 6.0 - 15.0) + 10.0);
    return mix(mix(hash(i), hash(i + float2(1, 0)), u.x), mix(hash(i + float2(0, 1)), hash(i + float2(1, 1)), u.x), u.y);
}
float cloud(float2 p) { return 0.6 * noise(p) + 0.28 * noise(turn(p, 0.7) * 2.1 + 7.3) + 0.12 * noise(turn(p, 1.9) * 4.3 + 2.9); }
float3 heaven(float2 uv) { return mix(sky, ground, smoothstep(0.1, 1.05, uv.y)); }
float3 light(float3 base, float3 c, float shine) {
    float peak = max(max(c.r, c.g), c.b);
    float a = 1.0 - exp(-peak * 1.7);
    float3 hue = c / max(peak, 0.001);
    float3 dark = mix(base, hue * (0.30 + 0.70 * a), a * 0.94) + mix(glow, float3(1), 0.35) * shine;
    float3 bright = mix(base, mix(hue, float3(1), 0.10), a * 0.92) + shine * 0.40;
    return mix(dark, bright, air);
}
"""

@Language("AGSL")
private const val MAIN = """
half4 main(float2 at) {
    float2 uv = at / size;
    // The corner with the greeting stays quiet, so text is readable on every background.
    float calm = smoothstep(0.10, 0.62, length((uv - float2(0.22, 0.24)) * float2(0.95, 1.05)));
    float3 c = mix(heaven(uv), paint(uv, (at - 0.5 * size) / size.y * 2.0), 0.16 + 0.84 * calm);
    return half4(half3(c), 1.0);
}
"""

/** Two bent sheets of light. The edge is sharp on one side and fades on the other, with the colours slightly split. */
@Language("AGSL")
const val PRISM = COMMON + """
float bend(float2 p, float k) {
    return p.y + 0.80 - k * 1.12 - 0.50 * sin(p.x * (0.95 + 0.2 * k) + k * 2.2 + phase * 0.6 + time * 0.09)
        - 0.14 * sin(p.x * 2.1 - time * 0.12 + k * 4.0);
}
float beam(float d, float wide) { return d > 0.0 ? exp(-d * d * 1400.0) : 0.55 * exp(d * wide) + 0.45 * exp(d * 16.0); }
float3 paint(float2 uv, float2 p) {
    p = turn(p, -0.42);
    float3 c = float3(0);
    float shine = 0.0;
    for (int i = 0; i < 2; i++) {
        float k = float(i);
        float d = bend(p, k);
        float along = 0.5 + 0.5 * sin(p.x * 1.5 + k * 2.4 + 0.9 + phase * 0.5 + time * 0.07);
        float power = 0.10 + 1.10 * along * along;
        float w = 3.0 + 1.6 * k;
        float split = 0.012 + 0.05 * (1.0 - along);
        c += tone * beam(d, w) * power * 1.1;
        c += deep * beam(d - split, w * 0.5) * power * 0.60;
        float fringe = (d + split) * 26.0;
        c += glow * exp(-fringe * fringe) * power * 0.90;
        shine += exp(-d * d * 5200.0) * power * power * 0.42;
    }
    return light(heaven(uv), c, shine);
}
""" + MAIN

/** The rim of a planet lit from behind. */
@Language("AGSL")
const val HORIZON = COMMON + """
float3 paint(float2 uv, float2 p) {
    float2 q = p - float2(0.46 + 0.10 * sin(phase * 0.8), 2.02 + 0.04 * sin(time * 0.21));
    q.x *= 0.80;
    float a = atan(q.x, -q.y);
    float d = length(q) - 1.86 - 0.035 * sin(a * 3.0 + time * 0.16 + phase);
    float wide = 7.0 + 5.0 * sin(p.x * 0.9 + 0.4 + time * 0.09);
    float rim = d > 0.0 ? 0.66 * exp(-d * d * wide) + 0.34 * exp(-d * 2.2) : exp(d * 3.4);
    float s = smoothstep(-1.3, 1.7, p.x + 0.35 * sin(time * 0.10 + phase) + 0.8 * d);
    float3 c = mix(mix(glow, tone, smoothstep(0.0, 0.42, s)), deep, smoothstep(0.62, 1.0, s));
    float reach = 0.25 + 0.75 * smoothstep(-1.5, 0.3, p.x);
    return light(heaven(uv), c * rim * reach * 1.05, exp(-d * d * 700.0) * reach * 0.34);
}
""" + MAIN

/** Slow clouds of colour, like light leaking on film. */
@Language("AGSL")
const val FILM = COMMON + """
float swell(float2 p) { return 0.74 * noise(p) + 0.26 * noise(turn(p, 0.9) * 1.9 + 7.3); }
float3 paint(float2 uv, float2 p) {
    float2 q = turn(p, -0.5) * float2(0.42, 0.72) + float2(phase * 0.12, 0);
    float2 v = q + 1.1 * float2(swell(q + float2(3.1, time * 0.035)) - 0.5, swell(q + float2(5.2, 1.3 - time * 0.03)) - 0.5);
    float a = swell(v * 1.35 + float2(1.7, 9.2));
    float b = swell(v * 1.10 + float2(8.3, 2.8) + time * 0.02);
    float m = smoothstep(0.36, 0.74, a);
    float n = smoothstep(0.38, 0.72, b);
    float side = smoothstep(0.05, 0.95, length((uv - float2(0.30, 0.46)) * float2(1.0, 1.1)));
    float3 c = tone * m * 1.25 + deep * n * 0.80 * (1.0 - 0.7 * m) + glow * smoothstep(0.60, 0.90, a) * 0.9;
    return light(heaven(uv), c * mix(0.22, 1.10, side), 0.0);
}
""" + MAIN

/** Hanging cloth with the light along its folds. */
@Language("AGSL")
const val SATIN = COMMON + """
float pleat(float x) { return 0.5 + 0.5 * sin(x + 0.95 * sin(x + 0.6)); }
float3 paint(float2 uv, float2 p) {
    p = turn(p, 0.62);
    float bow = 0.50 * sin(p.y * 0.85 + phase * 0.7 + time * 0.08) + 0.13 * sin(p.y * 2.1 - time * 0.11 + p.x * 0.8);
    float loose = noise(float2(p.x * 1.1 + 4.0, p.y * 0.50 + time * 0.03));
    float x = p.x + bow;
    float wide = pleat(x * 4.6 + 2.8 * loose);
    float fine = pleat(x * 11.5 + 4.2 * loose + 1.1 * sin(p.y * 0.9));
    float lit = 0.06 + 0.94 * pow(wide, 1.7) * (0.55 + 0.45 * fine);
    float crest = pow(wide, 9.0) * pow(fine, 3.0);
    float along = 0.30 + 0.70 * smoothstep(0.25, 0.75, noise(float2(x * 0.6 + 8.0, p.y * 0.8 - time * 0.04)));
    float3 c = mix(deep, tone, smoothstep(0.10, 0.60, lit)) * lit * 1.25 * along;
    c = mix(c, glow, 0.70 * crest * along);
    return light(heaven(uv), c, crest * along * 0.16);
}
""" + MAIN

/** A low sun behind ribbed glass. Every rib bends the picture a little. */
@Language("AGSL")
const val REEDS = COMMON + """
float3 scene(float2 p) {
    float2 c = float2(0.72 + 0.12 * sin(phase * 0.7), 0.10 + 0.05 * sin(time * 0.17));
    float d = length(p - c);
    float disc = smoothstep(0.74, 0.60, d);
    float fall = smoothstep(-0.62, 0.66, p.y - c.y);
    float3 body = mix(glow, tone, smoothstep(0.0, 0.62, fall)) ;
    body = mix(body, deep, smoothstep(0.55, 1.0, fall));
    float3 halo = tone * exp(-max(d - 0.62, 0.0) * 2.7) * 0.42;
    float sea = smoothstep(0.42, 0.46, p.y - c.y);
    return mix(halo, body * (1.0 - 0.45 * fall), disc) * (1.0 - 0.45 * sea);
}
float3 paint(float2 uv, float2 p) {
    float cell = 0.082;
    float x = p.x / cell;
    float t = fract(x) - 0.5;
    float lens = t * (0.8 + 2.4 * t * t);
    float2 q = float2((floor(x) + 0.5) * cell, p.y);
    float k = cell * 3.6;
    float3 c = float3(scene(q + float2(lens * k * 0.92, 0)).r, scene(q + float2(lens * k, 0)).g, scene(q + float2(lens * k * 1.10, 0)).b);
    float curve = sqrt(max(1.0 - 3.6 * t * t, 0.0));
    float glint = smoothstep(0.30, 0.46, -t) * smoothstep(0.5, 0.47, -t);
    float3 base = heaven(uv) * mix(0.86 + 0.24 * curve, 0.95 + 0.06 * curve, air);
    float lum = max(max(c.r, c.g), c.b);
    return light(base, c * (0.62 + 0.42 * curve), glint * (0.03 + 0.42 * lum));
}
""" + MAIN

/** The beam of a projector through the smoke of a cinema, with dust floating in it. */
@Language("AGSL")
const val PROJECTOR = COMMON + """
float3 paint(float2 uv, float2 p) {
    float2 d = p - float2(1.72, -1.22);
    float2 q = turn(d, -2.50 + 0.05 * sin(phase * 0.8 + time * 0.05));
    float away = max(q.x, 0.0);
    float r = q.y / (0.05 + away * 0.40);
    float cone = exp(-pow(abs(r), 4.0) * 1.4) * smoothstep(-0.05, 0.12, q.x);
    float rays = 0.62 * noise(float2(r * 4.0 + 9.0, time * 0.10 + phase * 0.4)) + 0.38 * noise(float2(r * 11.0 + 3.0, 5.0 - time * 0.07));
    float smoke = cloud(p * float2(1.0, 1.5) + float2(time * 0.05, -time * 0.03));
    float power = cone * (0.16 + 1.25 * smoothstep(0.30, 0.78, rays)) * (0.35 + 1.0 * smoothstep(0.25, 0.75, smoke)) / (0.45 + away * 0.55);
    float3 c = mix(glow, tone, smoothstep(0.05, 1.5, away)) * power * 1.05;
    c += deep * exp(-r * r * 0.35) * 0.24 * smoothstep(3.6, 0.6, away) * (0.5 + smoke);
    float dust = 0.0;
    for (int i = 0; i < 2; i++) {
        float k = 7.0 + 5.0 * float(i);
        float2 g = p * k + float2(time * 0.16, time * (0.10 + 0.05 * float(i))) + 17.0 * float(i);
        float2 cell = floor(g);
        float2 spot = float2(hash(cell), hash(cell + 31.7)) * 0.7 + 0.15;
        float big = 0.05 + 0.07 * hash(cell + 7.1);
        dust += smoothstep(big, big * 0.2, length(fract(g) - spot)) * step(0.45, hash(cell + 3.3)) * (0.5 + 0.5 * sin(time * 0.9 + 40.0 * hash(cell + 11.0)));
    }
    float lens = exp(-dot(d, d) * 5.0);
    return light(heaven(uv), c + glow * lens * 0.9, dust * cone * (0.20 + 0.40 * rays) + lens * 0.35);
}
""" + MAIN

/** Curtains of northern light. The hem is bright and the light thins out as it rises, in fine rays. */
@Language("AGSL")
const val AURORA = COMMON + """
float3 paint(float2 uv, float2 p) {
    float3 c = float3(0);
    float shine = 0.0;
    for (int i = 0; i < 3; i++) {
        float f = float(i);
        float x = p.x + 0.16 * p.y + 0.06 * sin(p.y * 1.9 + f * 2.0 + time * 0.07);
        float hem = 0.44 - 0.40 * f - 0.30 * x + 0.20 * sin(x * (1.5 + 0.3 * f) + f * 2.3 + phase * 0.7 + time * 0.08) + 0.05 * sin(x * 3.4 - time * 0.11 + f);
        float h = hem - p.y;
        float fold = x * 1.5 + 0.9 * sin(x * 1.8 + f * 1.7 + phase * 0.5 + time * 0.06);
        float rays = 0.62 * noise(float2(fold * 2.4 + 11.0 * f, time * 0.09)) + 0.28 * noise(float2(fold * 6.0 + 5.0, 3.0 * f - time * 0.12)) + 0.10 * noise(float2(fold * 14.0, 7.0 + time * 0.15));
        rays = smoothstep(0.18, 0.82, rays);
        float up = max(h, 0.0);
        float hemline = smoothstep(-0.07, 0.10, h);
        float rise = hemline * exp(-up * mix(3.4, 1.25, rays));
        float along = 0.15 + 0.85 * smoothstep(0.28, 0.72, noise(float2(x * 0.8 + 4.0 * f + phase * 0.3, 2.0 + time * 0.04)));
        float power = along * (0.95 - 0.22 * f) * smoothstep(-1.7, 0.5, p.x);
        float3 hue = mix(mix(glow, tone, smoothstep(-0.02, 0.16, h)), deep, smoothstep(0.12, 0.62, h));
        c += hue * rise * (0.30 + 0.80 * rays) * power;
        shine += hemline * exp(-up * 16.0) * rays * power * 0.10;
    }
    return light(heaven(uv), c * 0.92, shine);
}
""" + MAIN

/** Rows of dunes with the sun low on one side. Each crest has a lit face and one in the shade. */
@Language("AGSL")
const val DUNES = COMMON + """
float3 paint(float2 uv, float2 p) {
    float2 sun = float2(0.95 - 0.10 * phase, -0.34);
    float far = length((p - sun) * float2(0.8, 1.0));
    float3 c = light(heaven(uv), mix(tone, glow, exp(-far * 2.2)) * exp(-far * 1.55) * 1.15, exp(-far * far * 60.0) * 0.25);
    for (int i = 0; i < 5; i++) {
        float f = float(i);
        float k = f / 4.0;
        float x = p.x * mix(0.95, 0.31, k) + 1.37 * f + phase * (0.05 + 0.11 * k) + time * 0.004 * (1.0 + k);
        x += 0.16 * sin(x * 2.3 + f * 1.9);
        float n = fract(x);
        // Both slopes end at zero, so one dune runs into the next without a step.
        float slope = n < 0.56 ? n / 0.56 : (1.0 - n) / 0.44;
        float rise = mix(slope, slope * slope * (3.0 - 2.0 * slope), 0.75) * (0.72 + 0.42 * sin(x * 1.7 + f * 2.6));
        float top = mix(-0.08, 1.02, pow(k, 0.9)) - mix(0.15, 0.50, k) * rise;
        float below = p.y - top;
        float down = max(below, 0.0);
        // The line between the two faces winds down from the crest.
        float edge = 0.56 + (0.07 * sin(down * mix(8.0, 3.4, k) + 2.0 * f) - 0.16 * down) * smoothstep(0.0, 0.20, down);
        float face = smoothstep(-0.012 - down * 0.14, 0.012 + down * 0.14, n - edge) * smoothstep(1.0, 0.70, n);
        float ripple = 0.5 + 0.5 * sin(down * mix(110.0, 46.0, k) + 5.0 * noise(float2(p.x * 3.0, down * 5.0 + f)));
        float lit = face * exp(-down * mix(3.0, 1.3, k)) * (0.90 + 0.10 * ripple);
        float3 shade = mix(ground, deep, 0.30) * mix(0.42 - 0.26 * k, 0.74 - 0.26 * k, air);
        float reach = 0.40 + 0.60 * smoothstep(-1.4, 0.9, p.x);
        float3 sand = light(shade, mix(tone, glow, 0.35 * lit) * lit * reach * mix(0.75, 1.10, k), exp(-down * down * 5000.0) * reach * rise * 0.22);
        float3 haze = mix(ground, tone, 0.35) * mix(0.55, 1.0, air);
        c = mix(c, mix(sand, haze, (1.0 - k) * 0.42), smoothstep(-0.004, 0.006, below));
    }
    return c;
}
""" + MAIN
