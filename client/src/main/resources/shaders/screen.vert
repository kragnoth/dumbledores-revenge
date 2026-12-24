#version 330 core
out vec2 vPos;
void main() { vPos = vec2((gl_VertexID << 1) & 2, gl_VertexID & 2); gl_Position = vec4(vPos * 2. - 1., 1, 1); }
