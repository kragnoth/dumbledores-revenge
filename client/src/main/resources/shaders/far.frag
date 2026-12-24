#version 330 core
in vec3 vRel;
uniform vec3 uEye;
uniform vec2 uFog;      // where the haze hides nothing, and where it hides everything
uniform vec2 uFoot;     // heights between which it comes out of the haze
uniform float uSeen;
out vec4 colour;
#include sky.glsl

void main() {
    float dist = length(vRel), y = vRel.y + uEye.y; vec3 dir = vRel / dist;
    float strong = mix(.62, .3, clamp((dist - uFog.y) / (uSeen - uFog.y), 0., 1.));
    if (uFoot.y > uFoot.x) strong *= smoothstep(uFoot.x, uFoot.y, y);
    vec3 c = mix(bands(dir), uBand[0] * vec3(.24, .28, .36), strong);
    if (uRain.a > 0.) c = mix(c, rainColour(dir), wet(dir, dist));
    // As much as the haze hides of the real one there, so that neither is missing when the land arrives.
    colour = vec4(c, clamp((dist - uFog.x) / (uFog.y - uFog.x), 0., 1.) * (1. - smoothstep(uSeen - 50., uSeen, dist)));
}
