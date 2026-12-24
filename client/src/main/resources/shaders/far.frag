#version 330 core
in vec3 vDir; in vec2 vFar;   // way it lies in; how strong it is and how far it really is
uniform bool uUnder; uniform vec3 uFogColour;
out vec4 colour;
#include sky.glsl
// Always a darker shade of the sky behind it, whatever the hour, and rain on the way covers it like the hills.
void main() {
    vec3 dir = normalize(vDir), c = bands(dir) * vec3(.3, .32, .38);
    if (uRain.a > 0.) c = mix(c, rainColour(dir), wet(dir, vFar.y));
    colour = vec4(c, vFar.x);
}
