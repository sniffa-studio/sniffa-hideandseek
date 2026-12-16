#version 330

#moj_import <minecraft:dynamictransforms.glsl>
#moj_import <minecraft:projection.glsl>

in vec3 Position;

out vec3 relative;
flat out mat4 viewProjection;

void main() {
    relative = Position + ModelOffset;
    viewProjection = ProjMat * ModelViewMat;
    gl_Position = viewProjection * vec4(relative, 1.0);
}
