#version 330

in vec2 shapeCoord;
in vec4 tint;

out vec4 fragColor;

const vec3 NIGHT_TOP = vec3(0.039, 0.071, 0.137);
const vec3 NIGHT_LOW = vec3(0.078, 0.133, 0.231);
const vec3 HAZE = vec3(0.180, 0.260, 0.420);
const vec3 FROST = vec3(0.860, 0.925, 1.000);
const vec3 GOLD = vec3(0.910, 0.702, 0.227);

const float HAZE_SCALE = 5.0;
const float HAZE_STRENGTH = 0.35;

const float FROST_PIXELS = 70.0;
const float FROST_STRENGTH = 0.55;

const float STAR_CELL = 3.0;
const float STAR_CHANCE = 0.9965;

const float RULE_OUTER_PIXELS = 9.0;
const float RULE_INNER_PIXELS = 14.0;
const float RULE_WEIGHT = 1.2;

float hash(vec2 at) {
    vec3 p = fract(vec3(at.xyx) * 0.1031);
    p += dot(p, p.yzx + 33.33);
    return fract((p.x + p.y) * p.z);
}

float noise(vec2 at) {
    vec2 cell = floor(at);
    vec2 into = fract(at);
    vec2 eased = into * into * (3.0 - 2.0 * into);

    return mix(
        mix(hash(cell), hash(cell + vec2(1.0, 0.0)), eased.x),
        mix(hash(cell + vec2(0.0, 1.0)), hash(cell + vec2(1.0, 1.0)), eased.x),
        eased.y
    );
}

float fbm(vec2 at) {
    float sum = 0.0;
    float amplitude = 0.5;
    for (int octave = 0; octave < 5; octave++) {
        sum += amplitude * noise(at);
        at *= 2.0;
        amplitude *= 0.5;
    }
    return sum;
}

void main() {
    float perX = length(vec2(dFdx(shapeCoord.x), dFdy(shapeCoord.x)));
    float perY = length(vec2(dFdx(shapeCoord.y), dFdy(shapeCoord.y)));
    if (perX <= 0.0 || perY <= 0.0) {
        discard;
    }

    vec2 pixel = vec2(shapeCoord.x / perX, shapeCoord.y / perY);
    vec2 toEdge = vec2(
        min(shapeCoord.x, 1.0 - shapeCoord.x) / perX,
        min(shapeCoord.y, 1.0 - shapeCoord.y) / perY
    );
    float edge = min(toEdge.x, toEdge.y);
    vec2 even = vec2(shapeCoord.x * perY / perX, shapeCoord.y);

    float haze = fbm(even * HAZE_SCALE);
    vec3 sky = mix(NIGHT_TOP, NIGHT_LOW, shapeCoord.y);
    sky = mix(sky, HAZE, smoothstep(0.45, 0.95, haze) * HAZE_STRENGTH);

    float star = step(STAR_CHANCE, hash(floor(pixel / STAR_CELL)));
    sky += star * (0.45 + 0.55 * hash(floor(pixel / STAR_CELL) + 7.0));

    float crystals = fbm(even * 24.0) - 0.5;
    float frost = 1.0 - smoothstep(0.0, FROST_PIXELS, edge + crystals * 46.0);
    frost *= 0.75 + 0.25 * noise(pixel * 0.35);
    sky = mix(sky, FROST, clamp(frost * FROST_STRENGTH, 0.0, 1.0));

    float outerRule = 1.0 - smoothstep(0.0, RULE_WEIGHT, abs(edge - RULE_OUTER_PIXELS));
    float innerRule = 1.0 - smoothstep(0.0, RULE_WEIGHT * 0.8, abs(edge - RULE_INNER_PIXELS));
    float rule = max(outerRule, innerRule * 0.6);

    vec3 colour = mix(sky, GOLD, clamp(rule, 0.0, 1.0) * 0.9);

    fragColor = vec4(colour, tint.a);
}
