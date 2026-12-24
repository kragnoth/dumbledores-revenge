#version 330 core
in vec2 vPos; out vec4 colour;
uniform mat4 uInvViewProj;
uniform bool uUnder; uniform vec3 uFogColour;
uniform sampler2DArray uLamps;      // the sun and the moon
uniform vec3 uAcross;               // the line the sky turns about
uniform float uStars, uClear, uTurned;
#include sky.glsl

// A square picture in the sky, 0 where it is not.
vec4 lamp(vec3 dir, vec3 at, float size, float layer) {
    float d = dot(dir, at); if (d <= 0.) return vec4(0);
    vec3 flatly = normalize(vec3(0, 0, 1) - at * at.z);   // stands upright on the horizon
    vec2 p = vec2(dot(dir, flatly), dot(dir, cross(flatly, at))) / (d * size); if (max(abs(p.x), abs(p.y)) >= 1.) return vec4(0);
    return textureLod(uLamps, vec3(p * .5 + .5, layer), 0.);
}
// Square stars on the six sides of a box that turns with the sky.
float stars(vec3 d) {
    vec3 side = cross(uAcross, vec3(0, 1, 0)); float c = cos(uTurned), s = sin(uTurned); vec2 q = vec2(dot(d, side), d.y - dot(d, uAcross) * uAcross.y);
    d = vec3(c * q.x + s * q.y, c * q.y - s * q.x, dot(d, uAcross));
    vec3 a = abs(d); float m = max(a.x, max(a.y, a.z)); vec2 f; float n;
    if (m == a.x) { f = d.yz / a.x; n = d.x > 0. ? 1. : 2.; } else if (m == a.y) { f = d.xz / a.y; n = d.y > 0. ? 3. : 4.; } else { f = d.xy / a.z; n = d.z > 0. ? 5. : 6.; }
    vec2 g = floor(f * 13.), at = fract(f * 13.); float k = g.x * 31.7 + g.y * 77.3 + n * 191.;
    if (speck(k) > .55) return 0.;
    vec2 off = abs(at - .15 - .7 * vec2(speck(k + 3.), speck(k + 7.))); float big = speck(k + 11.);
    return max(off.x, off.y) < (big > .85 ? .07 : .042) ? .55 + .45 * big : 0.;
}
void main() {
    if (uUnder) { colour = vec4(uFogColour, 1); return; }
    vec4 far = uInvViewProj * vec4(vPos * 2. - 1., 1, 1); vec3 dir = normalize(far.xyz / far.w);
    vec3 c = bands(dir);
    if (dir.y > -.12) {
        float high = smoothstep(.0, .2, dir.y);
        if (uStars > 0.) c += vec3(.92, .94, 1.) * stars(dir) * uStars * high;
        vec4 s = lamp(dir, uSunDir, .1, 0.), m = lamp(dir, -uSunDir, .075, 1.);
        c = mix(c, s.rgb, step(.5, s.a) * uClear); c = mix(c, m.rgb, step(.5, m.a) * uClear);
    }
    if (uMood > 0. && uStars > 0. && dir.y > .02) {   // northern lights: hanging curtains that wander
        float a = atan(dir.x, -dir.z), t = uTurned * 9., glow = 0.;
        for (int i = 0; i < 3; i++) { float k = float(i), foot = .16 + .10 * k + .07 * sin(a * (2.3 + k) + t + k * 2.) + .03 * sin(a * 9. - t * 2. + k); float up = dir.y - foot;
            glow += step(0., up) * exp(-up * (7. + 3. * k)) * (.45 + .55 * sin(a * (5. - k) + k * 1.7 + t)) * (.75 + .25 * speck(floor(a * 70. + k * 13.))); }
        c += max(0., glow) * mix(vec3(.10, .62, .38), vec3(.22, .25, .55), smoothstep(.2, .75, dir.y)) * uStars * (.35 + .65 * smoothstep(-.6, .7, cos(a)));
    }
    if (uRain.a > 0.) c = mix(c, rainColour(dir), wet(dir, 1e4));
    colour = vec4(c, 1);
}
