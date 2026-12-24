#version 330 core
in vec2 vPos; out vec4 colour;
uniform sampler2D uScene; uniform float uLevels;   // colour steps per channel, 0 = full colour
const float B[16] = float[](0., 8., 2., 10., 12., 4., 14., 6., 3., 11., 1., 9., 15., 7., 13., 5.);
void main() {
    vec3 c = texture(uScene, vPos).rgb;
    if (uLevels > 0.) {
        ivec2 p = ivec2(vPos * vec2(textureSize(uScene, 0))) & 3;
        c = floor(c * uLevels + (B[p.y * 4 + p.x] + .5) / 16.) / uLevels;
    }
    colour = vec4(c, 1);
}
