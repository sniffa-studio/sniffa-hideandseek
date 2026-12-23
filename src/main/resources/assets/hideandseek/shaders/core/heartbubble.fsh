#version 330

uniform sampler2D BubbleSampler;

in vec2 bubbleUv;
in float bubbleFade;

out vec4 fragColor;

void main() {
    vec4 colour = texture(BubbleSampler, bubbleUv);
    if (colour.a < 0.5 || bubbleFade < 0.01) {
        discard;
    }
    fragColor = vec4(colour.rgb, bubbleFade);
}
