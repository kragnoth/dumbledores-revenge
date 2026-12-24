#version 330 core
in vec2 vUv; out vec4 colour; uniform sampler2D uImage;
void main() { colour = vec4(texture(uImage, vUv).rgb, 1); }
