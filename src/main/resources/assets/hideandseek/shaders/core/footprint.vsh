#version 330

#moj_import <minecraft:dynamictransforms.glsl>
#moj_import <minecraft:projection.glsl>

in vec3 Position;
in vec2 UV0;
in vec4 Color;

out vec2 footUv;
out float footFlip;
out float footFade;
out float footFresh;

void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position + ModelOffset, 1.0);
    footUv = UV0;
    footFlip = Color.r;
    footFade = Color.a;
    footFresh = Color.g;
}
