#version 330

#moj_import <minecraft:dynamictransforms.glsl>
#moj_import <minecraft:projection.glsl>

in vec3 Position;

out vec2 uv;
flat out mat4 clipToView;
flat out mat4 viewToWorld;

void main() {
    gl_Position = vec4(Position.xy, 0.0, 1.0);
    uv = Position.xy * 0.5 + 0.5;
    clipToView = inverse(ProjMat);
    viewToWorld = inverse(ModelViewMat);
}
