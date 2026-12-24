#version 330 core
layout(location = 0) in vec3 aMiddle;   // of the box
layout(location = 1) in vec3 aCorner;   // from there
uniform mat4 uViewProj;
uniform vec3 uEye;
uniform float uNear, uLeast;            // how much nearer and smaller it is drawn; half a dot, in blocks over there
out vec3 vRel;
void main() {
    vRel = aMiddle + sign(aCorner) * max(abs(aCorner), vec3(uLeast, 0, uLeast)) - uEye;
    gl_Position = uViewProj * vec4(vRel * uNear, 1);
    gl_Position.z = min(gl_Position.z, gl_Position.w * .99999);
}
