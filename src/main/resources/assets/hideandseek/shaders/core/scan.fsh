#version 330

#moj_import <minecraft:dynamictransforms.glsl>

uniform sampler2D DepthSampler;

in vec2 texCoord;

flat in mat4 InverseProjection;

out vec4 fragColor;

const int WAVES = 3;

const float ECHO_FALLOFF = 0.38;
const float ECHO_SPREAD = 0.35;
const float ECHO_WIDENING = 0.85;

const float FRONT_EDGE = 0.30;
const float CORE_WIDTH = 0.75;
const float GLOW_WIDTH = 2.6;

const float TAIL_LENGTH = 6.0;

const float GLOW_STRENGTH = 0.22;
const float TAIL_STRENGTH = 0.06;

const float EDGE_BOOST = 2.6;

const float FACING_FLOOR = 0.35;

const float AIR_STRENGTH = 0.10;
const float AIR_MAX_BOOST = 6.0;
const float AIR_SHARPNESS = 2.0;

const float NEAR_CLIP = 0.4;

const float AIR_FADE_IN = 10.0;

const float RING_SPACING = 10.0;

const float RING_WIDTH = 0.09;

const float RING_STRENGTH = 0.20;

const float MAX_RING_SOFTEN = 0.5;

const float RANGE_RING_STRENGTH = 0.50;

const float LOCK_FLASH = 2.2;

const float PHOSPHOR = 0.025;

const float SWEPT_SOFTNESS = 1.4;

const float NOISE_DEPTH = 0.12;
const float NOISE_BANDS = 3.0;
const float NOISE_HZ = 9.0;

const float TAU = 6.2831853;

const float FRINGE_AHEAD = 0.18;
const float FRINGE_WIDTH = 0.12;
const float FRINGE_LIGHT = 0.9;

const float TRAIN_GAP = 1.6;
const float TRAIN_SHARPNESS = 10.0;
const float TRAIN_FADE = 5.0;
const float TRAIN_LIGHT = 0.18;

const int HITS = 4;
const float HIT_SECONDS = 1.4;
const float HIT_RISE = 2.4;
const float HIT_RING_START = 0.5;
const float HIT_RING_GROWTH = 0.35;
const float HIT_RING_WIDTH = 0.09;
const float HIT_RING_LIGHT = 1.3;
const float HIT_RING_HALO = 0.32;
const float HIT_RING_HALO_LIGHT = 0.22;
const float HIT_COLUMN_RADIUS = 0.5;
const float HIT_COLUMN_EDGE = 0.09;
const float HIT_COLUMN_EDGE_LIGHT = 0.5;
const float HIT_COLUMN_FILL = 0.1;
const float HIT_BEHIND_WALL = 0.35;
const float HIT_FLAT_LIMIT = 0.12;

vec3 safeNormal(vec3 value, vec3 fallback) {
    float size = dot(value, value);
    return size > 1.0e-30 && size < 1.0e30 ? value * inversesqrt(size) : fallback;
}

float hitPulse(vec3 towards, float toSurface, vec3 up, vec4 hit) {
    float age = hit.w;
    if (age < 0.0 || age > HIT_SECONDS) {
        return 0.0;
    }
    float t = age / HIT_SECONDS;
    float fade = pow(max(1.0 - t, 0.0), 1.2);
    vec3 feet = hit.xyz;

    float rise = 1.0 - (1.0 - t) * (1.0 - t);
    float height = 0.05 + HIT_RISE * rise;
    float radius = HIT_RING_START + HIT_RING_GROWTH * t;

    float glow = 0.0;

    vec3 centre = feet + up * height;
    float facing = dot(towards, up);
    float tilt = max(abs(facing), HIT_FLAT_LIMIT);
    float along = dot(centre, up) / (abs(facing) < 1.0e-4 ? 1.0e-4 : facing);
    if (along > NEAR_CLIP) {
        float off = (length(towards * along - centre) - radius) * tilt;
        float ring = exp(-(off * off) / (HIT_RING_WIDTH * HIT_RING_WIDTH)) * HIT_RING_LIGHT
            + exp(-(off * off) / (HIT_RING_HALO * HIT_RING_HALO)) * HIT_RING_HALO_LIGHT;
        glow += ring * fade * (along < toSurface ? 1.0 : HIT_BEHIND_WALL);
    }

    float denominator = 1.0 - facing * facing;
    if (denominator > 1.0e-4) {
        float eyeAlong = dot(towards, feet);
        float axisAlong = dot(up, feet);
        float s = (eyeAlong - facing * axisAlong) / denominator;
        float u = (facing * eyeAlong - axisAlong) / denominator;
        if (s > NEAR_CLIP) {
            float apart = length(towards * s - (feet + up * u));
            float filled = smoothstep(-0.05, 0.2, u) * (1.0 - smoothstep(height - 0.6, height, u));
            float edgeAt = (apart - HIT_COLUMN_RADIUS) / HIT_COLUMN_EDGE;
            float edge = exp(-edgeAt * edgeAt) * HIT_COLUMN_EDGE_LIGHT;
            float inside = (1.0 - smoothstep(HIT_COLUMN_RADIUS - 0.1, HIT_COLUMN_RADIUS + 0.05, apart)) * HIT_COLUMN_FILL;
            glow += (edge + inside) * filled * fade * fade * (s < toSurface ? 1.0 : HIT_BEHIND_WALL);
        }
    }

    return glow;
}

float speckle(float bin) {
    return fract(sin(bin * 12.9898) * 43758.5453);
}

void main() {
    float depth = texture(DepthSampler, texCoord).r;

    float ndcDepth = TextureMat[1].y > 0.5 ? depth : depth * 2.0 - 1.0;
    vec4 clip = vec4(texCoord * 2.0 - 1.0, ndcDepth, 1.0);
    vec4 view = InverseProjection * clip;
    view /= abs(view.w) > 1.0e-7 ? view.w : 1.0e-7;

    vec3 centre = ModelOffset;
    float surfaceDistance = distance(view.xyz, centre);

    vec3 acrossX = dFdx(view.xyz);
    vec3 acrossY = dFdy(view.xyz);

    float relief = length(vec2(length(acrossX), length(acrossY))) / max(length(view.xyz), 1.0);
    float edge = smoothstep(0.010, 0.075, relief);

    float perPixel = length(vec2(dFdx(surfaceDistance), dFdy(surfaceDistance)));

    vec3 normal = safeNormal(cross(acrossX, acrossY), vec3(0.0, 0.0, 1.0));
    vec3 fromPing = safeNormal(view.xyz - centre, vec3(0.0, 0.0, 1.0));
    float facing = FACING_FLOOR + (1.0 - FACING_FLOOR) * abs(dot(normal, fromPing));

    bool hasSurface = depth > 0.0;

    vec3 towards = safeNormal(view.xyz, vec3(0.0, 0.0, -1.0));
    float toSurface = hasSurface ? length(view.xyz) : 1.0e9;

    float leading = TextureMat[0].x;
    float spacing = TextureMat[0].y;
    float thickness = TextureMat[0].z;
    float range = TextureMat[0].w;

    float along = dot(towards, centre);
    float fromEye = dot(centre, centre);

    float light = 0.0;
    float crest = 0.0;

    for (int wave = 0; wave < WAVES; wave++) {
        float echo = float(wave);

        float radius = leading - spacing * echo * (1.0 + ECHO_SPREAD * echo);
        float width = thickness * (1.0 + ECHO_WIDENING * echo);
        float loudness = pow(ECHO_FALLOFF, echo);

        if (radius <= 0.0 || radius > range + 4.0 * width) {
            continue;
        }

        float spent = 1.0 - 0.6 * clamp(radius / max(range, 1.0), 0.0, 1.0);
        float strength = loudness * spent * (1.0 - smoothstep(range, range + 4.0 * width, radius));

        if (hasSurface && surfaceDistance <= range) {

            float behind = radius - surfaceDistance;

            float ahead = max(0.0, -behind) / (FRONT_EDGE * width);
            float trail = max(0.0, behind);

            float arrived = exp(-ahead * ahead);

            float core = exp(-(trail * trail) / (CORE_WIDTH * CORE_WIDTH * width * width));
            float halo = exp(-(trail * trail) / (GLOW_WIDTH * GLOW_WIDTH * width * width)) * GLOW_STRENGTH;
            float wake = exp(-trail / (TAIL_LENGTH * width)) * TAIL_STRENGTH;

            float period = TRAIN_GAP * width;
            float train = pow(max(0.5 + 0.5 * cos(TAU * trail / period), 0.0), TRAIN_SHARPNESS)
                * exp(-trail / (TRAIN_FADE * width)) * step(0.5 * period, trail)
                * (1.0 - smoothstep(0.25 * period, 0.5 * period, perPixel)) * TRAIN_LIGHT;

            float fringeAt = (behind + FRINGE_AHEAD * width) / (FRINGE_WIDTH * width);
            float fringe = exp(-fringeAt * fringeAt) * (1.0 - smoothstep(0.5 * FRINGE_WIDTH * width, FRINGE_WIDTH * width, perPixel));

            float lit = arrived * ((core + halo) * (1.0 + EDGE_BOOST * edge) + wake + train) + fringe * FRINGE_LIGHT;

            lit *= facing * strength;

            light += lit;
            crest = max(crest, max(arrived * core, fringe) * strength);
        }

        float discriminant = along * along - (fromEye - radius * radius);
        if (discriminant <= 0.0) {
            continue;
        }

        float spread = sqrt(discriminant);
        float closest = sqrt(max(fromEye - along * along, 0.0));
        float silhouette = smoothstep(0.0, 0.5 * width, radius - closest);

        float grazing = min(radius / max(spread, 1.0e-3), AIR_MAX_BOOST) / AIR_MAX_BOOST;
        float glow = AIR_STRENGTH * strength * pow(grazing, AIR_SHARPNESS) * AIR_MAX_BOOST * silhouette
            * smoothstep(2.0, AIR_FADE_IN, radius);

        float entering = along - spread;
        float leaving = along + spread;

        if (entering > NEAR_CLIP && entering < toSurface) {
            light += glow;
        }
        if (leaving > NEAR_CLIP && leaving < toSurface) {
            light += glow;
        }
    }

    if (hasSurface) {
        float bin = floor(surfaceDistance * NOISE_BANDS) + floor(TextureMat[1].x * NOISE_HZ) * 17.0;
        float grain = NOISE_DEPTH * (1.0 - smoothstep(0.08, 0.2, perPixel));
        light *= mix(1.0 - grain, 1.0 + grain, speckle(bin));
    }

    if (hasSurface && surfaceDistance <= range) {

        float reached = min(leading, range);
        float swept = smoothstep(0.0, SWEPT_SOFTNESS, reached - surfaceDistance);

        light += PHOSPHOR * swept * facing;

        float pitch = mod(surfaceDistance, RING_SPACING);
        float offRing = min(pitch, RING_SPACING - pitch);
        float ringWidth = max(RING_WIDTH, perPixel);
        light += RING_STRENGTH * swept * (RING_WIDTH / ringWidth) * (1.0 - smoothstep(MAX_RING_SOFTEN, 3.0, perPixel))
            * (1.0 - smoothstep(0.0, ringWidth, offRing));

        float lock = smoothstep(range - 2.0, range, leading) * (1.0 - smoothstep(range, range + 8.0, leading));
        float rangeWidth = max(RING_WIDTH * 2.0, perPixel);
        light += RANGE_RING_STRENGTH * swept * (1.0 + LOCK_FLASH * lock) * min(1.0, RING_WIDTH * 4.0 / rangeWidth)
            * (1.0 - smoothstep(0.0, rangeWidth, abs(surfaceDistance - range)));
    }

    vec3 up = normalize(TextureMat[2].xyz);
    float struck = 0.0;
    for (int slot = 0; slot < HITS; slot++) {
        struck += hitPulse(towards, toSurface, up, ModelViewMat[slot]);
    }

    float wave = clamp(light, 0.0, 1.0) * ColorModulator.a;
    float alpha = clamp(wave + struck, 0.0, 1.0);

    if (alpha < 0.004) {
        discard;
    }

    vec3 deep = ColorModulator.rgb * 0.4;
    vec3 hot = mix(ColorModulator.rgb, vec3(1.0, 0.84, 0.4), 0.85);

    vec3 tint = mix(deep, ColorModulator.rgb, smoothstep(0.0, 0.30, light));
    tint = mix(tint, hot, smoothstep(0.55, 1.10, crest));
    tint = mix(tint, hot, struck / max(wave + struck, 1.0e-4));

    fragColor = vec4(tint * alpha, alpha);
}
