#version 330

#moj_import <minecraft:dynamictransforms.glsl>
#moj_import <minecraft:globals.glsl>

in vec2 corner;
in vec3 tint;
in float phase;

out vec4 fragColor;

const float SECONDS = 1200.0;
const float TWINKLE = 0.2;

const float BRIGHT_FROM = 0.5;
const float GLOW_REACH = 6.0;
const float GLOW_STRENGTH = 0.34;

const float BAND_FROM = 0.95;
const float BAND_PERIOD = 24.0;
const float BAND_STRENGTH = 0.17;
const float BAND_DUST = 0.55;
const vec3 BAND_COLD = vec3(0.36, 0.52, 0.95);
const vec3 BAND_WARM = vec3(0.68, 0.72, 0.95);

float starHash(vec2 cell) {
    vec3 p = fract(vec3(cell.xyx) * vec3(0.1031, 0.1030, 0.0973));
    p += dot(p, p.yzx + 33.33);
    return fract((p.x + p.y) * p.z);
}

float starNoise(vec2 p, float period) {
    vec2 i = floor(p);
    vec2 f = fract(p);
    vec2 w = f * f * (3.0 - 2.0 * f);
    float left = mod(i.x, period);
    float right = mod(i.x + 1.0, period);
    float low = mix(starHash(vec2(left, i.y)), starHash(vec2(right, i.y)), w.x);
    float high = mix(starHash(vec2(left, i.y + 1.0)), starHash(vec2(right, i.y + 1.0)), w.x);
    return mix(low, high, w.y);
}

float dither(vec2 pixel) {
    return fract(52.9829189 * fract(dot(pixel, vec2(0.06711056, 0.00583715)))) - 0.5;
}

vec4 band() {
    vec2 p = vec2(corner.x * BAND_PERIOD, corner.y * 2.0 + 20.0);
    float large = starNoise(p, BAND_PERIOD);
    float small = starNoise(p * 3.0 + vec2(0.0, 7.0), BAND_PERIOD * 3.0);
    float tiny = starNoise(p * 7.0 + vec2(0.0, 3.0), BAND_PERIOD * 7.0);
    float cloud = large * 0.5 + small * 0.33 + tiny * 0.17;

    float across = corner.y + (large - 0.5) * 0.35;
    float body = exp(-across * across * 7.0) * (1.0 - smoothstep(0.7, 1.0, abs(corner.y)));
    float lane = across + (small - 0.5) * 0.4;
    float dust = exp(-lane * lane * 40.0) * smoothstep(0.3, 0.65, large) * BAND_DUST;
    float light = body * (0.35 + 0.9 * smoothstep(0.15, 0.85, cloud)) * (1.0 - dust);
    vec3 colour = mix(BAND_COLD, BAND_WARM, smoothstep(0.3, 0.9, body * cloud * 1.6));
    return vec4(colour, light * BAND_STRENGTH);
}

float star() {
    float r = length(corner);
    float shape;
    if (phase > BRIGHT_FROM) {
        float glow = exp(-r * 0.85) * GLOW_STRENGTH * (1.0 - smoothstep(GLOW_REACH * 0.6, GLOW_REACH, r));
        shape = min(1.0, 1.0 - smoothstep(0.45, 1.25, r) + glow);
    } else {
        shape = 1.0 - smoothstep(0.3, 1.0, r);
    }
    float speed = 0.7 + 1.5 * fract(phase * 7.31);
    float time = GameTime * SECONDS * speed;
    float wave = sin(time + phase * 62.832) * 0.6 + sin(time * 2.3 + phase * 197.0) * 0.4;
    return shape * (1.0 - TWINKLE * (0.5 + 0.5 * wave));
}

void main() {
    vec4 light = phase > BAND_FROM ? band() : vec4(tint, star());
    if (light.a < 0.002) {
        discard;
    }
    fragColor = vec4(light.rgb, clamp(light.a * ColorModulator.a + dither(gl_FragCoord.xy) / 255.0, 0.0, 1.0));
}
