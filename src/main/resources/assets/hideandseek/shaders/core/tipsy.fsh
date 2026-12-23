#version 330

#moj_import <minecraft:dynamictransforms.glsl>

uniform sampler2D SceneSampler;

in vec2 screenUv;

out vec4 fragColor;

const float WARP = 0.006;
const float DOUBLE_REACH = 0.022;
const float DOUBLE_SHARE = 0.45;
const float RIM_FROM = 0.32;
const float RIM_TO = 0.85;
const float RIM_SHARE = 0.45;
const vec3 CREAM = vec3(0.96, 0.88, 0.68);
const vec3 WARMTH = vec3(1.06, 1.0, 0.9);

void main() {
    float drunk = ColorModulator.a;
    float seconds = TextureMat[0][0];

    vec2 warp = vec2(sin(seconds * 2.1 + screenUv.y * 7.0), cos(seconds * 1.7 + screenUv.x * 6.0)) * WARP * drunk;
    vec2 at = screenUv + warp;
    vec2 ghost = vec2(sin(seconds * 1.3), cos(seconds * 0.9) * 0.5) * DOUBLE_REACH * drunk;

    vec3 base = texture(SceneSampler, at).rgb;
    vec3 seen = texture(SceneSampler, at + ghost).rgb;
    vec3 colour = mix(base, seen, DOUBLE_SHARE * drunk);

    float edge = smoothstep(RIM_FROM, RIM_TO, length((screenUv - 0.5) * vec2(1.25, 1.0)));
    float pulse = 0.85 + 0.15 * sin(seconds * 3.0);
    colour = mix(colour, CREAM, edge * RIM_SHARE * drunk * pulse);
    colour = mix(colour, colour * WARMTH, drunk);

    fragColor = vec4(colour, 1.0);
}
