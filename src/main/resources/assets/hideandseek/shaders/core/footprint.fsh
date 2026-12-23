#version 330

#moj_import <minecraft:dynamictransforms.glsl>
#moj_import <minecraft:globals.glsl>

in vec2 footUv;
in float footFlip;
in float footFade;
in float footFresh;

out vec4 fragColor;

const vec3 RIM = vec3(0.9, 0.97, 1.0);
const vec3 HOLLOW = vec3(0.42, 0.62, 0.86);
const vec3 HALO = vec3(0.55, 0.8, 1.0);
const vec3 FRESH_CORE = vec3(1.0, 0.95, 0.78);
const vec3 FRESH_HALO = vec3(1.0, 0.78, 0.36);
const float FRESH_GLOW = 0.55;
const float TREAD = 9.0;
const float GLOW = 0.28;
const float STRENGTH = 0.92;
const float DRIFT_GRAIN = 7.0;
const float DRIFT_EDGE = 0.18;

float ellipse(vec2 p, vec2 centre, vec2 radius) {
    vec2 d = (p - centre) / radius;
    return dot(d, d);
}

float hash(vec2 p) {
    return fract(sin(dot(p, vec2(127.1, 311.7))) * 43758.5453);
}

float noise(vec2 p) {
    vec2 i = floor(p);
    vec2 f = fract(p);
    vec2 u = f * f * (3.0 - 2.0 * f);
    return mix(mix(hash(i), hash(i + vec2(1.0, 0.0)), u.x), mix(hash(i + vec2(0.0, 1.0)), hash(i + vec2(1.0, 1.0)), u.x), u.y);
}

void main() {
    vec2 p = footUv;
    if (footFlip > 0.5) {
        p.x = 1.0 - p.x;
    }

    float front = ellipse(p, vec2(0.46, 0.66), vec2(0.40, 0.32));
    float heel = ellipse(p, vec2(0.52, 0.2), vec2(0.32, 0.18));
    float shape = min(front, heel);

    float inside = 1.0 - smoothstep(0.85, 1.0, shape);
    float halo = (1.0 - smoothstep(1.0, mix(1.9, 2.6, footFresh), shape)) * mix(GLOW, FRESH_GLOW, footFresh);
    float tread = 0.8 + 0.2 * step(0.5, fract(p.y * TREAD + 0.25 * step(0.4, p.y)));
    float rim = smoothstep(0.45, 0.95, shape) * inside;
    float lip = rim * (0.6 + 0.4 * smoothstep(0.2, 0.9, p.y));

    float grain = noise(p * vec2(DRIFT_GRAIN, DRIFT_GRAIN * 1.6)) * 0.7 + noise(p * 19.0) * 0.3;
    float covered = 1.0 - footFade;
    float drift = smoothstep(covered - DRIFT_EDGE, covered + DRIFT_EDGE, grain);

    float alpha = (inside * tread * mix(0.75, 1.0, lip) + halo) * drift * mix(0.35, 1.0, footFade) * STRENGTH;
    if (alpha < 0.01) {
        discard;
    }

    vec3 colour = mix(HOLLOW, RIM, lip);
    colour = mix(colour, HALO, 1.0 - inside);
    vec3 freshColour = mix(FRESH_CORE, FRESH_HALO, 1.0 - inside);
    colour = mix(colour, freshColour, footFresh);
    fragColor = vec4(colour, clamp(alpha, 0.0, 1.0));
}
