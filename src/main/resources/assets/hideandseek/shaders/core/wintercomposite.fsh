#version 330

#moj_import <minecraft:dynamictransforms.glsl>
#moj_import <minecraft:projection.glsl>

uniform sampler2D SceneSampler;
uniform sampler2D DepthSampler;
uniform sampler2D NearGlowSampler;
uniform sampler2D WideGlowSampler;

in vec2 uv;

out vec4 fragColor;

void main() {
    vec3 scene = texture(SceneSampler, uv).rgb;
    vec3 near = texture(NearGlowSampler, uv).rgb;
    vec3 wide = texture(WideGlowSampler, uv).rgb;

    float night = TextureMat[0][0];
    float fogStrength = TextureMat[0][1];
    float glowStrength = TextureMat[0][2];
    float fogBase = TextureMat[0][3];
    float density = TextureMat[1][0];
    float falloff = TextureMat[1][1];
    float cameraY = ModelOffset.y;

    float depth = texture(DepthSampler, uv).r;
    vec4 clip = vec4(uv * 2.0 - 1.0, depth * 2.0 - 1.0, 1.0);
    vec4 view = inverse(ProjMat) * clip;
    view /= view.w;
    vec3 relative = (inverse(ModelViewMat) * vec4(view.xyz, 0.0)).xyz;
    float distance = length(relative);
    bool sky = depth >= 0.99999;

    vec3 coldDay = vec3(0.72, 0.8, 0.92);
    vec3 coldNight = vec3(0.12, 0.16, 0.27);
    vec3 fogColour = mix(coldDay, coldNight, night);
    fogColour += wide * 2.2 * night;

    vec3 result = scene;
    if (!sky) {
        float worldY = cameraY + relative.y;
        float height = exp(-max(worldY - fogBase, 0.0) * falloff);
        float amount = 1.0 - exp(-distance * density * (0.35 + 0.65 * height));
        amount *= smoothstep(4.0, 18.0, distance);
        result = mix(scene, fogColour, clamp(amount * fogStrength, 0.0, 0.72));
    }

    vec3 glow = (near * 1.6 + wide * 1.3) * glowStrength;
    result = result + glow - result * glow;
    fragColor = vec4(clamp(result, 0.0, 1.0), 1.0);
}
