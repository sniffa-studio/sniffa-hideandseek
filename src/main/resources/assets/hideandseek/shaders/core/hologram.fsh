#version 330

#moj_import <minecraft:dynamictransforms.glsl>
#moj_import <minecraft:globals.glsl>

in vec2 frameCoord;

out vec4 fragColor;

const float SECONDS_PER_DAY = 1200.0;
const float PIXEL = 1.0 / 16.0;
const float BASE_STRENGTH = 1.0;
const float GLOW_STRENGTH = 0.55;
const float GLOW_FALLOFF = 7.0;
const float SCAN_PER_BLOCK = 24.0;
const float SCAN_SPEED = 1.6;
const float SCAN_STRENGTH = 0.22;
const float SWEEP_SPEED = 0.35;
const float SWEEP_STRENGTH = 0.6;
const float DASH_SPACING = 0.25;
const float DASH_STRENGTH = 0.5;
const float CORNER_STRENGTH = 0.8;
const float BOOT_EDGE = 1.0;
const float PULSE_WHITE = 0.35;

float hash(float n) {
    return fract(sin(n * 12.9898) * 43758.5453);
}

float stroke(float distance, float width, float perPixel) {
    float aa = max(perPixel, 1.0e-4);
    return 1.0 - smoothstep(width, width + aa, abs(distance));
}

void main() {
    vec2 perPixel = fwidth(frameCoord);
    float boot = TextureMat[0][0];
    float pulse = TextureMat[0][1];
    float around = TextureMat[0][2];
    float frameFade = TextureMat[0][3];
    float height = max(TextureMat[1][0], 1.0e-3);
    float seconds = GameTime * SECONDS_PER_DAY;

    float x = frameCoord.x;
    float v = frameCoord.y / height;

    float drawn = smoothstep(0.0, 1.0, boot);
    float travelled = fract(x / around);
    float reach = drawn * 0.5;
    float fromStart = min(travelled, 1.0 - travelled);
    float fromHalf = abs(travelled - 0.5);
    if (min(fromStart, fromHalf) > reach + 1.0e-4 || frameFade <= 0.0) {
        discard;
    }

    float side = around * 0.25;
    float cornerDistance = abs(fract(x / side + 0.5) - 0.5) * side;

    float base = stroke(frameCoord.y - PIXEL * 0.5, PIXEL * 0.5, perPixel.y) * BASE_STRENGTH;
    float glow = exp(-v * GLOW_FALLOFF) * GLOW_STRENGTH;
    float scan = stroke(fract(frameCoord.y * SCAN_PER_BLOCK - seconds * SCAN_SPEED) - 0.5, 0.12, perPixel.y * SCAN_PER_BLOCK) * SCAN_STRENGTH * (1.0 - v);
    float sweepAt = fract(x / around - seconds * SWEEP_SPEED);
    float sweepDistance = min(sweepAt, 1.0 - sweepAt) * around;
    float sweep = exp(-sweepDistance * 1.6) * SWEEP_STRENGTH * (1.0 - v * 0.6);

    float column = floor(x / DASH_SPACING);
    float rise = fract(hash(column) + seconds * (0.4 + 0.5 * hash(column + 7.0)));
    float dash = stroke(fract(x / DASH_SPACING) - 0.5, PIXEL / DASH_SPACING * 0.35, perPixel.x / DASH_SPACING)
        * stroke(v - rise, 0.12, perPixel.y / height) * (1.0 - rise) * DASH_STRENGTH;

    float corner = stroke(cornerDistance, PIXEL * 0.6, perPixel.x) * CORNER_STRENGTH * (1.0 - v * 0.7);
    float growing = stroke(min(fromStart, fromHalf) - reach, 0.004, perPixel.x / around) * BOOT_EDGE * (1.0 - step(1.0, boot));

    float flicker = 0.94 + 0.06 * sin(seconds * 31.0 + x * 2.0);
    float light = (base + glow + scan + sweep + dash + corner + growing) * flicker * (1.0 + pulse * 0.8);
    float top = 1.0 - smoothstep(0.75, 1.0, v);

    vec3 colour = mix(ColorModulator.rgb, vec3(1.0, 0.85, 0.85), clamp(base * 0.6 + growing + pulse * PULSE_WHITE, 0.0, 1.0) * 0.5);
    float alpha = clamp(light * top, 0.0, 1.0) * frameFade * ColorModulator.a;
    if (alpha < 0.003) {
        discard;
    }
    fragColor = vec4(colour, alpha);
}
