#version 330

#moj_import <minecraft:dynamictransforms.glsl>
#moj_import <minecraft:globals.glsl>

uniform sampler2D DepthSampler;

in vec3 fromLight;
in vec3 surfaceNormal;

out vec4 fragColor;

void main() {
    vec2 screen = gl_FragCoord.xy / vec2(textureSize(DepthSampler, 0));
    float sceneDepth = texture(DepthSampler, screen).r;
    if (abs(sceneDepth - gl_FragCoord.z) > gl_FragCoord.z * 0.012) {
        discard;
    }

    float range = TextureMat[0].w;
    float gain = TextureMat[1].x;

    float distanceToLight = length(fromLight);
    vec3 toLight = -fromLight / max(distanceToLight, 1.0e-4);

    float reach = distanceToLight / range;
    float falloff = 1.0 / (1.0 + 6.0 * reach * reach);
    falloff *= 1.0 - smoothstep(0.7, 1.0, reach);

    float facing = max(dot(normalize(surfaceNormal), toLight), 0.0);
    facing = mix(facing, sqrt(facing), 0.5);

    float seconds = GameTime * 1200.0;
    float flicker = 0.97 + 0.02 * sin(seconds * 1.7) + 0.012 * sin(seconds * 2.9 + 1.3);

    float light = falloff * facing * flicker;
    fragColor = vec4(ColorModulator.rgb * light * gain, 1.0);
}
