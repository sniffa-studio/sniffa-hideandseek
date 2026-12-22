#version 330

#moj_import <minecraft:dynamictransforms.glsl>
#moj_import <minecraft:projection.glsl>
#moj_import <minecraft:globals.glsl>

in vec3 Position;
in vec2 UV0;
in vec4 Color;

out vec2 bandCoord;
out float bandSeed;
out float along;
out float layer;

const float SEED_SPACING = 10000.0;
const float SECONDS = 1200.0;

const float SWAY = 0.035;
const float SWAY_SLOW = 0.05;
const float CURL = 0.03;
const float LEAN = 0.35;

const float FARTHEST = 480.0;

void main() {
    float scale = TextureMat[1][3] > 0.0 ? TextureMat[1][3] : 1.0;
    float base = TextureMat[2][3];
    float size = TextureMat[0][3] * scale;
    float time = GameTime * SECONDS;

    float seed = floor(UV0.x / SEED_SPACING);
    float u = UV0.x - seed * SEED_SPACING;
    float v = UV0.y;

    vec2 normal = Color.rg * 2.0 - 1.0;
    vec2 tangent = vec2(-normal.y, normal.x);
    float shift = v * LEAN;
    float wave = sin(u * 0.11 + time * 0.10 + seed * 1.7 + shift) * SWAY
               + sin(u * 0.043 - time * 0.06 + seed * 2.9 + shift) * SWAY_SLOW;
    float curl = sin(u * 0.085 - time * 0.08 + seed * 4.1 + shift) * CURL;

    vec2 ground = Position.xz * scale + (normal * wave + tangent * curl) * size;
    float y = Position.y;
    if (base > 0.0 && y > base) {
        y = base + (y - base) * scale;
    }

    vec3 pos = vec3(ground.x, y, ground.y) + ModelOffset;
    pos *= min(1.0, FARTHEST / max(length(pos), 1.0));
    gl_Position = ProjMat * ModelViewMat * vec4(pos, 1.0);

    bandCoord = vec2(u, v);
    bandSeed = seed;
    along = Color.a;
    layer = Color.b;
}
