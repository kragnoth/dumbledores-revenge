#version 330 core
layout(location = 0) in vec2 aPos; layout(location = 1) in vec2 aUv; layout(location = 2) in vec4 aCol; layout(location = 3) in float aFrom;
uniform vec2 uSize;   // of the window
out vec2 vUv; out vec4 vCol; flat out int vFrom;
void main() { vUv = aUv; vCol = aCol; vFrom = int(aFrom); gl_Position = vec4(aPos.x / uSize.x * 2 - 1, 1 - aPos.y / uSize.y * 2, 0, 1); }
