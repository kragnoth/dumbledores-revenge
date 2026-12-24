#version 330 core
in vec2 vUv; in vec4 vCol; flat in int vFrom; out vec4 colour;
uniform sampler2D uLetters, uIcons, uMap;
void main() { colour = vCol * (vFrom == 0 ? vec4(1) : vFrom == 1 ? texture(uLetters, vUv) : vFrom == 2 ? texture(uIcons, vUv) : vec4(texture(uMap, vUv).rgb, 1)); }
