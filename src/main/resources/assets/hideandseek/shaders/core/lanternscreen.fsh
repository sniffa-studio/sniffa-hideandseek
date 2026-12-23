#version 330

#moj_import <minecraft:dynamictransforms.glsl>
#moj_import <minecraft:globals.glsl>

uniform sampler2D DepthSampler;

flat in mat4 unproject;

out vec4 fragColor;

const float AXIS_SNAP = 0.8;

bool zeroToOne = false;

vec3 safeNormal(vec3 value, vec3 fallback) {
    float size = dot(value, value);
    return size > 1.0e-30 && size < 1.0e30 ? value * inversesqrt(size) : fallback;
}

vec3 positionAt(vec2 uv, float depth) {
    float z = zeroToOne ? depth : depth * 2.0 - 1.0;
    vec4 world = unproject * vec4(uv * 2.0 - 1.0, z, 1.0);
    return world.xyz / (abs(world.w) > 1.0e-7 ? world.w : 1.0e-7);
}

vec3 positionAt(vec2 uv) {
    return positionAt(uv, textureLod(DepthSampler, uv, 0.0).r);
}

vec3 surfaceNormal(vec2 uv, vec2 texel, vec3 centre) {
    vec3 left = positionAt(uv - vec2(texel.x, 0.0));
    vec3 right = positionAt(uv + vec2(texel.x, 0.0));
    vec3 down = positionAt(uv - vec2(0.0, texel.y));
    vec3 up = positionAt(uv + vec2(0.0, texel.y));
    vec3 across = length(right - centre) < length(centre - left) ? right - centre : centre - left;
    vec3 upward = length(up - centre) < length(centre - down) ? up - centre : centre - down;
    vec3 normal = safeNormal(cross(across, upward), safeNormal(-centre, vec3(0.0, 1.0, 0.0)));
    if (dot(normal, -centre) < 0.0) {
        normal = -normal;
    }
    vec3 size = abs(normal);
    float most = max(size.x, max(size.y, size.z));
    if (most > AXIS_SNAP) {
        normal = size.x == most ? vec3(sign(normal.x), 0.0, 0.0)
               : size.y == most ? vec3(0.0, sign(normal.y), 0.0)
               : vec3(0.0, 0.0, sign(normal.z));
    }
    return normal;
}

void main() {
    zeroToOne = TextureMat[1].y > 0.5;
    vec3 lamp = TextureMat[0].xyz;
    float range = TextureMat[0].w;
    float gain = TextureMat[1].x;
    float innerCos = TextureMat[1].z;
    float reach = TextureMat[1].w > 0.0 ? TextureMat[1].w : 4.0;
    vec3 axis = TextureMat[2].xyz;
    float outerCos = TextureMat[2].w;

    vec2 size = vec2(textureSize(DepthSampler, 0));
    vec2 uv = gl_FragCoord.xy / size;
    float depth = textureLod(DepthSampler, uv, 0.0).r;
    if (depth <= 0.0 || depth >= 1.0) {
        discard;
    }

    vec3 point = positionAt(uv, depth);
    vec3 fromLight = point - lamp;
    float distanceToLight = length(fromLight);
    if (distanceToLight >= range) {
        discard;
    }

    vec3 normal = surfaceNormal(uv, 1.0 / size, point);
    vec3 toLight = -fromLight / max(distanceToLight, 1.0e-4);
    float facing = max(dot(normal, toLight), 0.0);
    facing = mix(facing, sqrt(facing), 0.5);
    if (facing <= 0.0) {
        discard;
    }

    float near = distanceToLight / reach;
    float falloff = 1.0 / (1.0 + near * near);
    falloff *= 0.6 + 0.4 * smoothstep(0.0, 2.5, distanceToLight);
    falloff *= 1.0 - smoothstep(0.6, 1.0, distanceToLight / range);

    float light = falloff * facing;
    if (dot(axis, axis) > 0.25) {
        light *= smoothstep(outerCos, innerCos, dot(fromLight / max(distanceToLight, 1.0e-4), axis));
    }
    fragColor = vec4(ColorModulator.rgb * light * gain, 1.0);
}
