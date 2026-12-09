#version 330

#moj_import <minecraft:dynamictransforms.glsl>

uniform sampler2D SourceSampler;

in vec2 uv;

out vec4 fragColor;

void main() {
    vec2 texel = ColorModulator.xy;
    vec3 c = texture(SourceSampler, uv + texel * vec2(-0.5, -0.5)).rgb
           + texture(SourceSampler, uv + texel * vec2(0.5, -0.5)).rgb
           + texture(SourceSampler, uv + texel * vec2(-0.5, 0.5)).rgb
           + texture(SourceSampler, uv + texel * vec2(0.5, 0.5)).rgb;
    c *= 0.25;
    float threshold = ColorModulator.z;
    float knee = ColorModulator.w;
    float brightness = max(c.r, max(c.g, c.b));
    float soft = clamp(brightness - threshold + knee, 0.0, 2.0 * knee);
    soft = soft * soft / (4.0 * knee + 0.0001);
    float contribution = max(soft, brightness - threshold) / max(brightness, 0.0001);
    float warmth = smoothstep(0.08, 0.3, c.r - c.b);
    vec3 warm = c * contribution * warmth;
    fragColor = vec4(warm, 1.0);
}
