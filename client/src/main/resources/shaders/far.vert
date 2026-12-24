#version 330 core
layout(location = 0) in vec3 aPos; layout(location = 1) in vec2 aFar;
uniform mat4 uMatrix; out vec3 vDir; out vec2 vFar;
void main() { vDir = aPos; vFar = aFar; gl_Position = uMatrix * vec4(aPos, 1); }
