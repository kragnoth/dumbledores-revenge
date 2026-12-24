#version 330 core
uniform vec4 uBox;   // left, top, right, bottom in clip space
out vec2 vUv;
void main() { vUv = vec2(gl_VertexID & 1, gl_VertexID >> 1); gl_Position = vec4(mix(uBox.x, uBox.z, vUv.x), mix(uBox.y, uBox.w, vUv.y), 0, 1); }
