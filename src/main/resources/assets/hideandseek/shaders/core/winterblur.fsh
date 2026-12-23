#version 330

#moj_import <minecraft:dynamictransforms.glsl>

uniform sampler2D SourceSampler;

in vec2 uv;

out vec4 fragColor;

void main() {
    vec2 stride = ColorModulator.xy;
    vec3 sum = texture(SourceSampler, uv).rgb * 0.2270270270;
    sum += texture(SourceSampler, uv + stride * 1.3846153846).rgb * 0.3162162162;
    sum += texture(SourceSampler, uv - stride * 1.3846153846).rgb * 0.3162162162;
    sum += texture(SourceSampler, uv + stride * 3.2307692308).rgb * 0.0702702703;
    sum += texture(SourceSampler, uv - stride * 3.2307692308).rgb * 0.0702702703;
    fragColor = vec4(sum, 1.0);
}
