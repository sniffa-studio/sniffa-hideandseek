#version 330

#moj_import <minecraft:dynamictransforms.glsl>
#moj_import <minecraft:globals.glsl>

uniform sampler2D SceneSampler;
uniform sampler2D DepthSampler;

in vec3 relative;
flat in mat4 viewProjection;

out vec4 fragColor;

const int STEPS = 48;
const int REFINE = 5;
const float FIRST_STEP = 0.35;
const float GROWTH = 0.11;
const float FADE_FROM = 70.0;
const float FADE_TO = 96.0;
const float CRACK_CELLS = 2.6;
const float CRACK_WIDTH = 0.035;
const float CRACK_STRENGTH = 0.09;
const float SPARKLE_CELLS = 0.18;
const float SPARKLE_SHARE = 0.035;

float hash(vec2 p) {
    return fract(sin(dot(p, vec2(127.1, 311.7))) * 43758.5453);
}

vec2 hash2(vec2 p) {
    return fract(sin(vec2(dot(p, vec2(127.1, 311.7)), dot(p, vec2(269.5, 183.3)))) * 43758.5453);
}

float noise(vec2 p) {
    vec2 i = floor(p);
    vec2 f = fract(p);
    vec2 u = f * f * (3.0 - 2.0 * f);
    return mix(mix(hash(i), hash(i + vec2(1.0, 0.0)), u.x), mix(hash(i + vec2(0.0, 1.0)), hash(i + vec2(1.0, 1.0)), u.x), u.y);
}

float cellEdge(vec2 p) {
    vec2 cell = floor(p);
    vec2 inner = fract(p);
    float first = 8.0;
    float second = 8.0;
    for (int y = -1; y <= 1; y++) {
        for (int x = -1; x <= 1; x++) {
            vec2 offset = vec2(float(x), float(y));
            vec2 site = offset + hash2(cell + offset) * 0.85;
            float d = length(site - inner);
            if (d < first) {
                second = first;
                first = d;
            } else if (d < second) {
                second = d;
            }
        }
    }
    return second - first;
}

vec3 project(vec3 point, bool zeroToOne) {
    vec4 clip = viewProjection * vec4(point, 1.0);
    vec3 ndc = clip.xyz / (abs(clip.w) > 1.0e-6 ? clip.w : 1.0e-6);
    float depth = zeroToOne ? ndc.z : ndc.z * 0.5 + 0.5;
    return vec3(ndc.xy * 0.5 + 0.5, depth);
}

bool onScreen(vec2 uv) {
    return uv.x > 0.0 && uv.x < 1.0 && uv.y > 0.0 && uv.y < 1.0;
}

void main() {
    bool zeroToOne = TextureMat[0][0] > 0.5;
    float night = TextureMat[0][1];
    float seconds = GameTime * 1200.0;

    vec2 screen = gl_FragCoord.xy / vec2(textureSize(DepthSampler, 0));
    float sceneDepth = textureLod(DepthSampler, screen, 0.0).r;
    if (sceneDepth > gl_FragCoord.z + 0.00002) {
        discard;
    }

    vec2 ground = relative.xz + TextureMat[2].xz;
    float distanceToEye = length(relative);
    float fade = 1.0 - smoothstep(FADE_FROM, FADE_TO, distanceToEye);
    if (fade <= 0.0) {
        discard;
    }

    float ripple = noise(ground * 0.9) - 0.5;
    vec3 normal = normalize(vec3(ripple * 0.05, 1.0, (noise(ground * 0.9 + 17.0) - 0.5) * 0.05));
    vec3 toPoint = normalize(relative);
    vec3 mirrored = reflect(toPoint, normal);

    vec3 reflection = vec3(0.0);
    float found = 0.0;
    float travel = FIRST_STEP;
    float stepLength = FIRST_STEP;
    for (int i = 0; i < STEPS; i++) {
        vec3 point = relative + mirrored * travel;
        vec3 probe = project(point, zeroToOne);
        if (!onScreen(probe.xy)) {
            break;
        }
        float there = textureLod(DepthSampler, probe.xy, 0.0).r;
        if (there > probe.z && there - probe.z < 0.02 * max(probe.z, 0.001) + 0.0004) {
            float low = travel - stepLength;
            float high = travel;
            for (int r = 0; r < REFINE; r++) {
                float middle = 0.5 * (low + high);
                vec3 refined = project(relative + mirrored * middle, zeroToOne);
                if (textureLod(DepthSampler, refined.xy, 0.0).r > refined.z) {
                    high = middle;
                    probe = refined;
                } else {
                    low = middle;
                }
            }
            float edge = min(min(probe.x, 1.0 - probe.x), min(probe.y, 1.0 - probe.y));
            found = smoothstep(0.0, 0.08, edge) * (1.0 - smoothstep(0.6, 1.0, travel / 60.0));
            reflection = textureLod(SceneSampler, probe.xy, 0.0).rgb;
            break;
        }
        stepLength *= 1.0 + GROWTH;
        travel += stepLength;
    }

    vec3 skyNight = mix(vec3(0.16, 0.2, 0.34), vec3(0.03, 0.05, 0.12), clamp(mirrored.y * 1.6, 0.0, 1.0));
    vec3 skyDay = mix(vec3(0.75, 0.84, 0.95), vec3(0.42, 0.6, 0.9), clamp(mirrored.y * 1.6, 0.0, 1.0));
    vec3 sky = mix(skyDay, skyNight, night);
    vec3 farProbe = project(relative + mirrored * 400.0, zeroToOne);
    if (onScreen(farProbe.xy) && textureLod(DepthSampler, farProbe.xy, 0.0).r <= 0.0) {
        sky = textureLod(SceneSampler, farProbe.xy, 0.0).rgb;
    }
    reflection = mix(sky, reflection, found);

    float facing = max(dot(-toPoint, normal), 0.0);
    float fresnel = 0.06 + 0.94 * pow(max(1.0 - facing, 0.0), 5.0);

    float steep = max(-toPoint.y, 0.22);
    vec2 sink = toPoint.xz / steep;
    float tone = noise(ground * 0.22) * 0.6 + noise(ground * 0.07 + 9.0) * 0.4;
    vec3 shallow = vec3(0.66, 0.85, 0.97);
    vec3 deep = vec3(0.24, 0.45, 0.7);
    vec3 body = mix(deep, shallow, tone);
    vec2 veinPoint = ground + sink * 0.25;
    vec2 veinWarp = veinPoint + vec2(noise(veinPoint * 0.6 + 7.0), noise(veinPoint * 0.6 + 13.0)) * 1.8;
    float vein = (1.0 - smoothstep(0.0, 0.05, cellEdge(veinWarp / 2.4))) * smoothstep(0.35, 0.8, noise(veinPoint * 0.15 + 70.0));
    vec2 bubblePoint = (ground + sink * 0.55) / 0.11;
    float bubbleSeed = hash(floor(bubblePoint));
    vec2 bubbleCentre = hash2(floor(bubblePoint)) * 0.5 + 0.25;
    float bubble = step(0.95, bubbleSeed) * (1.0 - smoothstep(0.05, 0.2, length(fract(bubblePoint) - bubbleCentre)));
    float near = 1.0 - smoothstep(5.0, 22.0, distanceToEye);
    body += vec3(0.75, 0.88, 1.0) * (vein * 0.09 + bubble * 0.22 * near);
    body *= mix(1.0, 0.42, night);

    float mirror = mix(0.18, 0.92, fresnel);

    vec2 warped = ground + vec2(noise(ground * 0.45), noise(ground * 0.45 + 31.0)) * 1.4;
    float crackMask = smoothstep(0.45, 0.75, noise(ground * 0.18 + 50.0));
    float crack = (1.0 - smoothstep(0.0, CRACK_WIDTH, cellEdge(warped / (CRACK_CELLS * 1.6)))) * crackMask;
    crack *= CRACK_STRENGTH * (1.0 - smoothstep(6.0, 28.0, distanceToEye));

    vec2 sparkleCell = floor(ground / SPARKLE_CELLS);
    float sparkleSeed = hash(sparkleCell);
    float twinkle = step(1.0 - SPARKLE_SHARE, sparkleSeed) * pow(max(0.5 + 0.5 * sin(seconds * (2.0 + sparkleSeed * 5.0) + sparkleSeed * 40.0), 0.0), 8.0);
    twinkle *= (1.0 - smoothstep(4.0, 20.0, distanceToEye)) * fresnel * 2.5;

    vec3 surface = mix(body, reflection, mirror);
    vec3 colour = surface + vec3(0.85, 0.93, 1.0) * crack + vec3(1.0) * twinkle;
    float alpha = clamp(0.82 * fade + crack + twinkle, 0.0, 0.96);
    fragColor = vec4(colour, alpha);
}
