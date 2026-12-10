#version 330

in vec2 corner;
in vec3 tint;
in float strength;

out vec4 fragColor;

void main() {
    float r2 = dot(corner, corner);
    if (r2 > 1.0) discard;
    float falloff = pow(1.0 - r2, 2.5) * 0.26 + (1.0 - sqrt(r2)) * 0.07;
    fragColor = vec4(tint * falloff * strength, 1.0);
}
