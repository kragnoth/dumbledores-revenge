#version 330 core
in vec3 vRel;
uniform bool uUnder; uniform vec3 uFogColour;
flat in vec4 vPlace; flat in vec2 vFoot;
out vec4 colour;
#include sky.glsl
// Always a darker shade of the sky behind it, whatever the hour, and rain on the way covers it like the hills.
void main() {
    if (vPlace.z <= 0.) discard;
    float far = length(vRel), y = vRel.y + uEyeY; vec3 dir = vRel / far, c = bands(dir) * vec3(.3, .32, .38);
    if (uRain.a > 0.) c = mix(c, rainColour(dir), wet(dir, far));
    colour = vec4(c, vPlace.z * smoothstep(vFoot.x, vFoot.y, y) * smoothstep(vPlace.w, vPlace.w + 6., y));
}
