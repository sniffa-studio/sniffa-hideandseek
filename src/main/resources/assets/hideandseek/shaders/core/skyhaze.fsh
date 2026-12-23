#version 330

#moj_import <minecraft:dynamictransforms.glsl>

in float elevation;

out vec4 fragColor;

const float GLOW_HEIGHT = 7.0;
const float GLOW_ROUND = 3.0;
const float MIDDLE_FROM = 4.0;
const float MIDDLE_TO = 30.0;
const float COVER_HEIGHT = 20.0;

float dither(vec2 pixel) {
    return fract(52.9829189 * fract(dot(pixel, vec2(0.06711056, 0.00583715)))) - 0.5;
}

void main() {
    vec3 horizon = TextureMat[0].rgb;
    vec3 glow = TextureMat[1].rgb;
    vec3 middle = TextureMat[2].rgb;
    float lift = exp((GLOW_ROUND - sqrt(elevation * elevation + GLOW_ROUND * GLOW_ROUND)) / GLOW_HEIGHT);
    vec3 colour = mix(horizon, middle, smoothstep(MIDDLE_FROM, MIDDLE_TO, elevation));
    colour = mix(colour, glow, elevation < 0.0 ? lift * lift : lift);
    float cover = elevation <= 0.0 ? 1.0 : exp(-elevation / COVER_HEIGHT);
    cover *= 1.0 - smoothstep(45.0, 70.0, elevation);
    colour += dither(gl_FragCoord.xy) / 255.0;
    fragColor = vec4(colour, cover * ColorModulator.a);
}
