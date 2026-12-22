#version 330

#moj_import <minecraft:dynamictransforms.glsl>

in vec2 offset;

out vec4 fragColor;

const float MOON = 0.12;

const float CORE_STRENGTH = 0.42;
const float CORE_FALLOFF = 2.4;
const float HALO_STRENGTH = 0.2;
const float HALO_FALLOFF = 14.0;
const float WIDE_STRENGTH = 0.085;
const float WIDE_FALLOFF = 3.0;

const float SEA_DEPTH = 0.8;
const float CRATER_CELLS = 3.6;
const float CRATER_DEPTH = 0.12;
const float SHADE = 0.75;

const vec3 LIGHT = vec3(-0.5, 0.42, 0.76);
const vec3 SNOW = vec3(0.93, 0.96, 1.0);
const vec3 SEA = vec3(0.52, 0.6, 0.74);
const vec3 DUSK = vec3(0.3, 0.4, 0.64);

float moonHash(vec2 cell) {
    vec3 p = fract(vec3(cell.xyx) * vec3(0.1031, 0.1030, 0.0973));
    p += dot(p, p.yzx + 33.33);
    return fract((p.x + p.y) * p.z);
}

float moonNoise(vec2 p) {
    vec2 i = floor(p);
    vec2 f = fract(p);
    vec2 w = f * f * (3.0 - 2.0 * f);
    float low = mix(moonHash(i), moonHash(i + vec2(1.0, 0.0)), w.x);
    float high = mix(moonHash(i + vec2(0.0, 1.0)), moonHash(i + vec2(1.0, 1.0)), w.x);
    return mix(low, high, w.y);
}

float dither(vec2 pixel) {
    return fract(52.9829189 * fract(dot(pixel, vec2(0.06711056, 0.00583715)))) - 0.5;
}

float craters(vec2 p) {
    vec2 cell = floor(p);
    float relief = 0.0;
    for (int x = -1; x <= 1; x++) {
        for (int y = -1; y <= 1; y++) {
            vec2 id = cell + vec2(float(x), float(y));
            float pick = moonHash(id + 91.0);
            float radius = 0.08 + 0.34 * pick * pick * pick;
            vec2 centre = id + 0.25 + 0.5 * vec2(moonHash(id + 17.0), moonHash(id + 53.0));
            vec2 away = p - centre;
            float d = length(away) / radius;
            float slope = dot(away / radius, normalize(LIGHT.xy));
            float bowl = 1.0 - smoothstep(0.75, 1.0, d);
            float rim = smoothstep(0.7, 1.0, d) * (1.0 - smoothstep(1.0, 1.45, d));
            relief += rim * (0.35 + 0.65 * slope) - bowl * (0.3 + 0.6 * slope);
        }
    }
    return relief;
}

vec3 surface(vec2 p, float z) {
    vec2 q = p * (1.0 + 0.45 * (1.0 - z)) + vec2(40.3, 22.7);
    float seas = moonNoise(q * 1.7) * 0.6 + moonNoise(q * 3.9) * 0.27 + moonNoise(q * 9.0) * 0.13;
    float sea = smoothstep(0.36, 0.68, seas);
    float grain = moonNoise(q * 17.0) - 0.5;
    float light = clamp(dot(vec3(p, z), normalize(LIGHT)), 0.0, 1.0);
    vec3 colour = mix(SNOW, SEA, sea * SEA_DEPTH);
    colour *= 1.0 + craters(q * CRATER_CELLS) * CRATER_DEPTH * (1.0 - 0.5 * sea) + grain * 0.1;
    return mix(colour * DUSK, colour, 1.0 - SHADE + SHADE * smoothstep(0.0, 0.7, light));
}

void main() {
    float r = length(offset);
    float d = r / MOON;
    float soft = max(fwidth(d), 0.01);
    float disc = 1.0 - smoothstep(1.0 - soft, 1.0 + soft, d);

    float outside = max(d - 1.0, 0.0);
    float light = exp(-outside * CORE_FALLOFF) * CORE_STRENGTH
                + exp(-r * r * HALO_FALLOFF) * HALO_STRENGTH
                + exp(-r * r * WIDE_FALLOFF) * WIDE_STRENGTH;
    light *= 1.0 - smoothstep(0.7, 1.0, r);

    vec3 colour = ColorModulator.rgb * light * (1.0 - disc);
    if (disc > 0.0) {
        vec2 p = offset / MOON;
        float z = sqrt(max(1.0 - dot(p, p), 0.0));
        colour += clamp(surface(p, z), 0.0, 1.0) * disc;
    }
    colour += dither(gl_FragCoord.xy) / 255.0 * step(0.002, light);
    fragColor = vec4(max(colour, 0.0), disc) * ColorModulator.a;
}
