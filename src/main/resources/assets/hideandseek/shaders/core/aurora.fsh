#version 330

#moj_import <minecraft:dynamictransforms.glsl>
#moj_import <minecraft:globals.glsl>

in vec2 bandCoord;
in float bandSeed;
in float along;
in float layer;

out vec4 fragColor;

const float SECONDS = 1200.0;

const float STRENGTH = 0.72;
const float GLOW_STRENGTH = 0.17;

const float KNOT_SIZE = 0.045;
const float KNOT_DRIFT = 0.035;
const float KNOT_LEAST = 0.3;

const float RAY_WIDE = 0.3;
const float RAY_FINE = 1.15;
const float RAY_DRIFT_WIDE = 0.12;
const float RAY_DRIFT_FINE = 0.2;
const float RAY_CONTRAST = 0.8;

const float BASE = 0.2;
const float BASE_WANDER = 0.07;
const float BOTTOM_BELOW = 0.07;
const float BOTTOM_ABOVE = 0.09;
const float TOP_FALLOFF = 1.35;

const float EDGE_SOFTENING = 0.75;

const float BREATH = 0.12;
const float SATURATION = 0.85;
const vec3 LUMA = vec3(0.2126, 0.7152, 0.0722);

const vec3 GREEN = vec3(0.24, 0.95, 0.52);
const vec3 TEAL = vec3(0.18, 0.78, 0.82);
const vec3 VIOLET = vec3(0.56, 0.38, 1.0);
const vec3 PINK = vec3(0.95, 0.38, 0.78);

float hash1(float n) {
    return fract(sin(n * 127.1) * 43758.5453);
}

float auroraNoise1(float x) {
    float i = floor(x);
    float f = fract(x);
    float u = f * f * (3.0 - 2.0 * f);
    return mix(hash1(i), hash1(i + 1.0), u);
}

float dither(vec2 pixel) {
    return fract(52.9829189 * fract(dot(pixel, vec2(0.06711056, 0.00583715)))) - 0.5;
}

void main() {
    float time = GameTime * SECONDS;
    float u = bandCoord.x;
    float v = bandCoord.y;
    float seed = floor(bandSeed + 0.5);

    float knot = auroraNoise1(u * KNOT_SIZE + time * KNOT_DRIFT + seed * 13.0);
    float wide = auroraNoise1(u * RAY_WIDE - time * RAY_DRIFT_WIDE + seed * 7.0);
    float fine = auroraNoise1(u * RAY_FINE + time * RAY_DRIFT_FINE + seed * 3.0);

    float grazing = fwidth(u);
    float detail = 1.0 - smoothstep(0.35, 1.2, grazing * RAY_FINE);
    float rays = mix(wide, wide * 0.45 + fine * 0.55, detail);
    rays = smoothstep(0.12, 0.88, rays);

    float h = (v - BASE - (knot - 0.5) * BASE_WANDER) / (1.0 - BASE);
    float up = clamp(h, 0.0, 1.0);

    float reach = 0.55 + 0.45 * (0.55 * knot + 0.45 * rays);
    float bottom = smoothstep(-BOTTOM_BELOW, BOTTOM_ABOVE, h);
    float top = pow(clamp(1.0 - up / reach, 0.0, 1.0), TOP_FALLOFF);
    float contrast = RAY_CONTRAST * (0.45 + 0.55 * smoothstep(0.0, 0.3, up));
    float curtain = bottom * top * (1.0 - contrast + contrast * rays);

    float spread = (h - 0.12) / 0.34;
    float glow = exp(-spread * spread) * smoothstep(0.0, 0.2, v) * (1.0 - smoothstep(0.75, 1.0, v));

    float bright = KNOT_LEAST + (1.0 - KNOT_LEAST) * smoothstep(0.2, 0.85, knot);
    float ends = smoothstep(0.0, 0.2, along) * (1.0 - smoothstep(0.8, 1.0, along));
    float edge = 1.0 - EDGE_SOFTENING * smoothstep(0.3, 1.5, grazing);
    float breath = 1.0 - BREATH + BREATH * sin(time * 0.35 + seed * 5.0);

    float intensity = (curtain * STRENGTH + glow * GLOW_STRENGTH) * bright * ends * edge * breath * layer;
    if (intensity < 0.002) {
        discard;
    }
    intensity += dither(gl_FragCoord.xy) / 255.0;

    vec3 colour = mix(GREEN, TEAL, smoothstep(0.06, 0.28, up));
    colour = mix(colour, VIOLET, smoothstep(0.2, 0.52, up));
    colour = mix(colour, PINK, smoothstep(0.45, 0.85, up) * 0.7);
    colour = mix(vec3(dot(colour, LUMA)), colour, SATURATION);

    fragColor = vec4(colour * ColorModulator.rgb, clamp(intensity, 0.0, 1.0));
}
