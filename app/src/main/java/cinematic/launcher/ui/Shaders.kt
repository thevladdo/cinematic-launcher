package cinematic.launcher.ui

import org.intellij.lang.annotations.Language

/**
 * Backgrounds drawn by the GPU. `phase` bends them as the app row scrolls, `tone` is the light that takes the colour of
 * the app in front.
 */
@Language("AGSL")
private const val COMMON = """
uniform float2 size;
uniform float phase;
uniform float3 night;
uniform float3 tone;
uniform float3 deep;
uniform float3 glow;

float2 turn(float2 p, float a) { float c = cos(a), s = sin(a); return float2(c * p.x - s * p.y, s * p.x + c * p.y); }
float3 film(float3 c) { return c / (1.0 + max(max(c.r, c.g), c.b) * 0.35); }
"""

/** A satin ribbon crossing the screen diagonally. */
@Language("AGSL")
const val RIBBON = COMMON + """
float fold(float2 p) {
    p = turn(p, -0.62);
    p.x += 0.34 * sin(p.y * 1.25 + phase) + 0.12 * sin(p.y * 2.9 - phase * 1.4 + 1.3);
    p.y += 0.22 * sin(p.x * 1.7 + phase * 0.6);
    float wide = sin(p.x * 2.5 + 0.9 * sin(p.y * 0.8 + phase * 0.5));
    float fine = sin(p.x * 6.3 + p.y * 1.4 + 1.8 * sin(p.y * 0.7 - phase * 0.4));
    return 0.30 * wide + 0.075 * fine * (0.55 + 0.45 * wide);
}
half4 main(float2 at) {
    float2 uv = at / size;
    float2 p = (at - 0.5 * size) / size.y * 1.9;
    float2 e = float2(0.006, 0);
    float h = fold(p);
    float3 n = normalize(float3(h - fold(p + e.xy), h - fold(p + e.yx), e.x * 1.15));
    float3 key = normalize(float3(-0.55, -0.62, 0.42));
    float a = max(dot(n, key), 0.0);
    float b = max(dot(n, normalize(float3(0.75, 0.35, 0.30))), 0.0);
    float sheen = pow(max(dot(n, normalize(key + float3(0, 0, 1))), 0.0), 26.0);
    float3 c = night * (0.55 + 0.9 * h);
    c += tone * (0.50 * a * a + 0.10 * pow(1.0 - n.z, 2.2));
    c += deep * 0.42 * b * b;
    c += mix(glow, float3(1), 0.25) * sheen * 0.30;
    c *= 0.42 + 0.75 * smoothstep(0.15, 1.15, length((uv - float2(0.52, 0.52)) * float2(1.25, 1.5)));
    return half4(half3(film(c)), 1);
}
"""

/** Satin folds: a soft height map, its slope and two grazing lights. */
@Language("AGSL")
const val SILK = COMMON + """
float ridge(float x) { float s = sin(x); return 1.0 - sqrt(s * s + 0.012); }
float cloth(float2 p) {
    p = turn(p, -0.70);
    p.x += 0.42 * sin(p.y * 0.95 + phase + 0.4) + 0.13 * sin(p.y * 2.3 - phase * 1.3 + 1.3);
    float open = 1.0 + 0.35 * sin(p.y * 0.7 + 0.8 + phase * 0.4);
    float x = p.x * 1.75 / open;
    float a = ridge(x);
    float b = ridge(x * 2.1 + 0.9 + 0.5 * sin(p.y * 0.8));
    float c = ridge(x * 4.3 + 0.3 + 0.9 * sin(p.y * 0.6 + 2.0));
    return 0.50 * a + 0.16 * b * (0.35 + a) + 0.045 * c;
}
half4 main(float2 at) {
    float2 uv = at / size;
    float2 p = (at - 0.5 * size) / size.y * 2.1 + float2(0.25, 0.1);
    float2 e = float2(0.004, 0);
    float h = cloth(p);
    float3 n = normalize(float3(h - cloth(p + e.xy), h - cloth(p + e.yx), e.x * 1.5));
    float3 key = normalize(float3(-0.60, -0.55, 0.50));
    float3 rim = normalize(float3(0.80, 0.45, 0.28));
    float a = max(dot(n, key), 0.0);
    float b = max(dot(n, rim), 0.0);
    float sheen = pow(max(dot(n, normalize(key + float3(0, 0, 1))), 0.0), 34.0);
    float3 c = night * (0.6 + h);
    c += tone * 0.80 * pow(a, 2.2) * (0.35 + h);
    c += deep * 0.62 * pow(b, 1.6);
    c += mix(glow, float3(1), 0.2) * sheen * 0.55 * h;
    float calm = smoothstep(0.05, 1.05, length((uv - float2(0.50, 0.42)) * float2(1.15, 1.35)));
    return half4(half3(film(c * (0.38 + 0.85 * calm))), 1);
}
"""

/** A blade of light behind fluted glass. Each flute shows a shifted slice of it. */
@Language("AGSL")
const val GLASS = COMMON + """
float blade(float d, float soft) { return d > 0.0 ? exp(-d * soft) : exp(d * soft * 9.0); }
float3 behind(float2 p) {
    float first = p.y + 0.62 * p.x - 0.10 + 0.16 * sin(p.x * 2.1 + phase + 0.5);
    float second = p.y + 0.40 * p.x + 0.50 + 0.10 * sin(p.x * 2.6 - phase * 0.8);
    return tone * blade(first, 3.6) * 0.62 + deep * blade(first - 0.10, 1.9) * 0.42 + glow * blade(-second, 4.2) * 0.30;
}
half4 main(float2 at) {
    float2 uv = at / size;
    float ratio = size.x / size.y;
    float cells = 30.0;
    float x = uv.x * cells;
    float t = fract(x) - 0.5;
    float2 q = float2(((floor(x) + 0.5) / cells - 0.5) * ratio, uv.y - 0.5);
    float lens = t * (0.55 + 1.1 * abs(t));
    float3 c = float3(behind(q + float2(lens * 0.34, 0)).r, behind(q + float2(lens * 0.37, 0)).g, behind(q + float2(lens * 0.40, 0)).b);
    float body = 0.62 + 0.38 * sqrt(max(1.0 - 4.0 * t * t, 0.0));
    float seam = smoothstep(0.40, 0.5, abs(t));
    c = c * body * (1.0 - 0.35 * seam) + c * smoothstep(0.30, 0.44, -t) * (1.0 - seam) * 0.30;
    c += night * (1.0 + 0.5 * t);
    return half4(half3(film(c)), 1);
}
"""

/** Colours that run into each other like oil: waves displaced by other waves. */
@Language("AGSL")
const val FLUID = COMMON + """
half4 main(float2 at) {
    float2 uv = at / size;
    float2 p = (at - 0.5 * size) / size.y * 1.5 + float2(0.6, 0.2);
    p = turn(p, 0.35);
    float2 o = p;
    for (int i = 1; i < 6; i++) {
        float k = float(i);
        p.x += 0.62 / k * sin(k * 1.35 * p.y + phase * 0.9 + 0.7 * k);
        p.y += 0.55 / k * cos(k * 1.25 * p.x - phase * 0.7 + 1.9 * k);
    }
    float f = 0.5 + 0.5 * sin(p.x * 1.9 + p.y * 1.1);
    float g = 0.5 + 0.5 * sin(p.y * 2.3 - p.x * 0.8 + 1.1);
    float crest = pow(f, 7.0);
    float3 c = night;
    c += deep * 0.50 * pow(g, 2.2);
    c += tone * 0.55 * pow(f, 2.6) * (1.0 - 0.6 * g);
    c += mix(glow, float3(1), 0.15) * 0.34 * crest * pow(g, 1.5);
    c *= 1.0 - 0.75 * pow(1.0 - max(f, g), 1.2);
    float calm = smoothstep(0.05, 1.05, length((uv - float2(0.50, 0.45)) * float2(1.15, 1.35)));
    return half4(half3(film(c * (0.38 + 0.85 * calm))), 1);
}
"""
