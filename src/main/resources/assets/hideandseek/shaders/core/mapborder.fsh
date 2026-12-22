#version 330

in vec2 shapeCoord;
in vec4 tint;

out vec4 fragColor;

const float LINE_PIXELS = 1.6;
const float GLOW_PIXELS = 10.0;
const float GLOW_STRENGTH = 0.16;

const vec3 FROST = vec3(0.94, 0.97, 1.0);
const vec3 ICE = vec3(0.7, 0.88, 1.0);
const float TINT_SHARE = 0.25;

const vec3 OUTSIDE = vec3(0.03, 0.05, 0.09);
const float OUTSIDE_STRENGTH = 0.62;
const float OUTSIDE_FADE_PIXELS = 6.0;

void main() {
    float d = length(shapeCoord);

    float perPixel = length(vec2(dFdx(shapeCoord.x), dFdy(shapeCoord.x)));
    if (perPixel <= 0.0) {
        discard;
    }

    float radiusPixels = 1.0 / perPixel;
    float fromLine = abs(d - 1.0) * radiusPixels;

    float line = 1.0 - smoothstep(0.0, LINE_PIXELS, fromLine);
    float glow = exp(-fromLine / GLOW_PIXELS) * GLOW_STRENGTH;

    float ring = clamp(line + glow, 0.0, 1.0) * tint.a;
    float outside = smoothstep(0.0, OUTSIDE_FADE_PIXELS, (d - 1.0) * radiusPixels) * OUTSIDE_STRENGTH;
    float alpha = ring + outside * (1.0 - ring);

    if (alpha < 0.004) {
        discard;
    }

    vec3 ice = mix(mix(ICE, tint.rgb, TINT_SHARE), FROST, 0.45);
    vec3 ringColour = mix(ice, FROST, line);
    vec3 colour = (ringColour * ring + OUTSIDE * outside * (1.0 - ring)) / alpha;

    fragColor = vec4(colour, alpha);
}
