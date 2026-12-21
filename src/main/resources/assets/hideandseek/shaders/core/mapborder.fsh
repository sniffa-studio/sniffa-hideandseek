#version 330

in vec2 shapeCoord;
in vec4 tint;

out vec4 fragColor;

const float LINE_PIXELS = 3.0;
const float LINE_STRENGTH = 1.0;

const float GLOW_PIXELS = 22.0;
const float GLOW_STRENGTH = 0.5;

const float COMB_PIXELS = 26.0;
const float COMB_CELL_PIXELS = 13.0;
const float COMB_STRENGTH = 0.45;

const vec3 OUTSIDE = vec3(0.03, 0.05, 0.09);
const vec3 FROST = vec3(0.94, 0.97, 1.0);
const vec3 ICE = vec3(0.7, 0.88, 1.0);
const float TINT_SHARE = 0.25;
const float OUTSIDE_STRENGTH = 0.55;
const float OUTSIDE_FADE_PIXELS = 6.0;

const vec2 HEX_STEP = vec2(1.7320508, 1.0);
const vec2 HEX_HALF = vec2(0.8660254, 0.5);

float combEdge(vec2 cell) {
    vec2 first = mod(cell, HEX_STEP) - HEX_STEP * 0.5;
    vec2 second = mod(cell + HEX_HALF, HEX_STEP) - HEX_STEP * 0.5;
    vec2 nearest = dot(first, first) < dot(second, second) ? first : second;

    return 0.5 - max(
        abs(nearest.x) * 0.8660254 + abs(nearest.y) * 0.5,
        abs(nearest.y)
    );
}

void main() {
    float d = length(shapeCoord);

    float perPixel = length(vec2(dFdx(shapeCoord.x), dFdy(shapeCoord.x)));
    if (perPixel <= 0.0) {
        discard;
    }

    float radiusPixels = 1.0 / perPixel;

    float fromLine = abs(d - 1.0) * radiusPixels;

    float line = (1.0 - smoothstep(0.0, LINE_PIXELS, fromLine)) * LINE_STRENGTH;
    float glow = exp(-fromLine / GLOW_PIXELS) * GLOW_STRENGTH;

    float circumference = 6.2831853 * radiusPixels;
    float columns = max(4.0, floor(circumference / (COMB_CELL_PIXELS * 1.7320508) + 0.5));
    float unit = circumference / (columns * 1.7320508);

    float angle = atan(shapeCoord.y, shapeCoord.x);
    vec2 cell = vec2(
        angle * 0.1591549 * columns * 1.7320508,
        (d - 1.0) * radiusPixels / unit
    );

    float comb = 1.0 - smoothstep(0.0, 0.10, combEdge(cell));
    comb *= (1.0 - smoothstep(0.0, COMB_PIXELS, fromLine)) * COMB_STRENGTH;

    float ring = clamp(line + glow + comb, 0.0, 1.0) * tint.a;
    float outside = smoothstep(0.0, OUTSIDE_FADE_PIXELS, (d - 1.0) * radiusPixels) * OUTSIDE_STRENGTH;
    float alpha = ring + outside * (1.0 - ring);

    if (alpha < 0.004) {
        discard;
    }

    vec3 ice = mix(mix(ICE, tint.rgb, TINT_SHARE), FROST, 0.45);
    vec3 ringColour = mix(ice, FROST, smoothstep(0.4, 1.0, line));
    vec3 colour = (ringColour * ring + OUTSIDE * outside * (1.0 - ring)) / alpha;

    fragColor = vec4(colour, alpha);
}
