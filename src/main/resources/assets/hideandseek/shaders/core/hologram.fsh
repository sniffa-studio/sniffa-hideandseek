#version 330

#moj_import <minecraft:dynamictransforms.glsl>
#moj_import <minecraft:globals.glsl>

in vec2 frameCoord;

out vec4 fragColor;

const float SECONDS_PER_DAY = 1200.0;
const float PIXEL = 1.0 / 16.0;
const float FILL = 0.04;
const float RIM_STRENGTH = 0.9;
const float FLOOR_STRENGTH = 0.55;
const float SCAN_PER_BLOCK = 6.0;
const float SCAN_SPEED = 0.45;
const float SCAN_STRENGTH = 0.14;
const float SWEEP_SPEED = 0.7;
const float SWEEP_STRENGTH = 0.5;
const float TICK_SPACING = 0.5;
const float TICK_STRENGTH = 0.35;
const float BOOT_EDGE = 0.9;
const float PULSE_WHITE = 0.3;

float hash(float n) {
    return fract(sin(n * 12.9898) * 43758.5453);
}

float stroke(float distance, float width) {
    float aa = max(fwidth(distance), 1.0e-4);
    return 1.0 - smoothstep(width, width + aa, abs(distance));
}

void main() {
    float boot = TextureMat[0][0];
    float pulse = TextureMat[0][1];
    float around = TextureMat[0][2];
    float frameFade = TextureMat[0][3];
    float height = max(TextureMat[1][0], 1.0e-3);
    float seconds = GameTime * SECONDS_PER_DAY;

    float x = frameCoord.x;
    float y = frameCoord.y;
    float v = y / height;

    float shown = boot * 1.08;
    if (v > shown || frameFade <= 0.0) {
        discard;
    }

    float rim = stroke(height - PIXEL - y, PIXEL) * RIM_STRENGTH;
    float floorLine = stroke(y - PIXEL, PIXEL * 0.75) * FLOOR_STRENGTH;
    float corner = stroke(fract(x / (around * 0.25) + 0.5) - 0.5, PIXEL / (around * 0.25) * 0.6) * 0.5;

    float scan = stroke(fract(y * SCAN_PER_BLOCK - seconds * SCAN_SPEED) - 0.5, 0.06) * SCAN_STRENGTH;
    float sweepAt = fract(seconds * SWEEP_SPEED);
    float sweep = exp(-abs(v - sweepAt) * 18.0) * SWEEP_STRENGTH;

    float column = floor(x / TICK_SPACING);
    float local = fract(x / TICK_SPACING) - 0.5;
    float rise = fract(hash(column) + seconds * (0.25 + 0.35 * hash(column + 7.0)));
    float span = 0.18 + 0.2 * hash(column + 3.0);
    float bar = stroke(local, PIXEL / TICK_SPACING * 0.5) * step(abs(v - rise), span * 0.5) * TICK_STRENGTH;

    float fill = FILL * (0.55 + 0.45 * (1.0 - v)) + FILL * v * v * 1.5;
    float flicker = 0.93 + 0.07 * sin(seconds * 37.0 + x * 3.0);
    float bootEdge = stroke(v - shown, 0.02) * BOOT_EDGE * (1.0 - smoothstep(0.9, 1.0, boot));

    float glow = (fill + rim + floorLine + corner + scan + sweep + bar + bootEdge) * flicker;
    glow *= 1.0 + pulse * 0.8;

    vec3 colour = mix(ColorModulator.rgb, vec3(1.0, 0.86, 0.86), clamp(rim + bootEdge + pulse * PULSE_WHITE, 0.0, 1.0) * 0.5);
    float alpha = clamp(glow, 0.0, 1.0) * frameFade * ColorModulator.a;
    if (alpha < 0.003) {
        discard;
    }
    fragColor = vec4(colour, alpha);
}
