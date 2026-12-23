#version 330

#moj_import <minecraft:dynamictransforms.glsl>

uniform sampler2D SceneSampler;
uniform sampler2D DepthSampler;
uniform sampler2D NearGlowSampler;
uniform sampler2D WideGlowSampler;
uniform sampler2D FocusSampler;

in vec2 uv;
flat in mat4 clipToView;
flat in mat4 viewToWorld;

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
    bool sky = depth <= 0.0;
    float ndcDepth = TextureMat[1][2] > 0.5 ? depth : depth * 2.0 - 1.0;
    vec4 clip = vec4(uv * 2.0 - 1.0, ndcDepth, 1.0);
    vec4 view = clipToView * clip;
    view /= max(abs(view.w), 1.0e-6) * sign(view.w + 1.0e-9);
    vec3 relative = (viewToWorld * vec4(view.xyz, 0.0)).xyz;
    float distance = length(relative);

    vec3 coldDay = vec3(0.72, 0.8, 0.92);
    vec3 coldNight = vec3(0.12, 0.16, 0.27);
    vec3 fogColour = mix(coldDay, coldNight, night);
    float wideLight = dot(wide, vec3(0.2126, 0.7152, 0.0722));
    vec3 warmLight = wideLight * vec3(1.0, 0.86, 0.68);
    fogColour += mix(warmLight, wide, 0.25) * 0.8 * night;

    float blurred = TextureMat[1][3];
    if (blurred > 0.0) {
        float centreDepth = textureLod(DepthSampler, vec2(0.5), 0.0).r;
        float centreNdc = TextureMat[1][2] > 0.5 ? centreDepth : centreDepth * 2.0 - 1.0;
        vec4 centreView = clipToView * vec4(0.0, 0.0, centreNdc, 1.0);
        float focusDistance = centreDepth <= 0.0 ? 40.0 : clamp(length(centreView.xyz / max(abs(centreView.w), 1.0e-6)), 2.0, 60.0);
        float far = sky ? 1.0 : smoothstep(focusDistance * 1.25, focusDistance * 2.6, distance);
        float close = sky ? 0.0 : 0.6 * (1.0 - smoothstep(focusDistance * 0.2, focusDistance * 0.45, distance));
        scene = mix(scene, textureLod(FocusSampler, uv, 0.0).rgb, clamp(max(far, close) * blurred, 0.0, 1.0));
    }

    vec3 result = scene;
    if (!sky) {
        float worldY = cameraY + relative.y;
        float height = exp(-max(worldY - fogBase, 0.0) * falloff);
        float amount = 1.0 - exp(-distance * density * (0.35 + 0.65 * height));
        amount *= smoothstep(4.0, 18.0, distance);
        result = mix(scene, fogColour, clamp(amount * fogStrength, 0.0, 0.72));
    }

    vec3 glow = (near * 0.8 + wide * 0.6) * glowStrength;
    result = result + glow - result * glow;
    fragColor = vec4(clamp(result, 0.0, 1.0), 1.0);
}
