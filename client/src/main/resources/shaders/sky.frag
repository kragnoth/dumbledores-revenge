#version 330 core
in vec2 vPos; out vec4 colour;
uniform mat4 uInvViewProj; uniform vec3 uHigh, uHorizon;
void main() {
    vec4 far = uInvViewProj * vec4(vPos * 2. - 1., 1, 1);
    float up = normalize(far.xyz / far.w).y;
    colour = vec4(mix(uHorizon, uHigh, smoothstep(.02, .42, up)), 1);
}
