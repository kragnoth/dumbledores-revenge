#version 330 core
in vec3 vUv; in vec3 vLight; in vec3 vTint; in vec3 vRel; in vec3 vSurf;
uniform sampler2DArray uTex;
uniform bool uThreePoint;   // the N64's odd triangular texture smoothing
uniform vec3 uFogColour;
uniform bool uUnder;        // in water or the like: everything fades to one colour
uniform vec3 uSun;          // colour of the open sky's light
uniform float uFlat;        // how much clouds take the edge off shadows
uniform vec2 uFog;          // start, end
uniform float uAlpha, uFlash;
uniform bool uModel;        // shade by the way the face points now, because the part turns
uniform vec3 uPlus, uMinus; // that shade, for each axis and way
uniform float uCool;        // how blue shade is, and how warm what stands in the sun
uniform bool uWater;        // water, which has surf along the land
uniform float uTime;
out vec4 colour;
#include sky.glsl

vec4 texel(ivec2 p) { return texelFetch(uTex, ivec3(p & 31, int(vUv.z + .5)), 0); }
vec4 threePoint(vec2 uv) {
    vec2 p = uv * 32. - .5, f = fract(p); ivec2 i = ivec2(floor(p));
    vec4 a = texel(i + ivec2(1, 0)), b = texel(i + ivec2(0, 1));
    if (f.x + f.y < 1.) { vec4 c = texel(i); return c + f.x * (a - c) + f.y * (b - c); }
    vec4 c = texel(i + ivec2(1)); return c + (1. - f.x) * (b - c) + (1. - f.y) * (a - c);
}
// Share of foam, and of the turquoise of shallow water. In squares of an eighth, as a drawn picture; repeats with every chunk and every 4 seconds, so no seams.
vec2 surf(float dist) {
    vec2 p = vSurf.xy, q = (floor(p * 8.) + .5) / 8.; float s = vSurf.z;
    mat2 j = mat2(dFdx(p), dFdy(p)); vec2 g = vec2(dFdx(s), dFdy(s));
    if (s <= 0.) return vec2(0);
    if (dist < 40. && abs(determinant(j)) > 1e-7) s += clamp(dot(g * inverse(j), q - p), -.13, .13);
    vec2 a = q * .3927; float t = floor(uTime * 4.) * .3927;     // eighths of pi
    float wave = s + .07 * sin(a.x * 5. + a.y * 3. + t) + .05 * sin(a.y * 9. - a.x * 5. - t * 2.);
    return vec2(wave > .74 ? 1. : wave > .5 && wave < .58 && s > .46 ? .5 : 0., s);
}
void main() {
    vec2 px = max(abs(dFdx(vUv.xy)), abs(dFdy(vUv.xy))) * 32.;
    vec4 t = uThreePoint && max(px.x, px.y) < 1. ? threePoint(vUv.xy) : texture(uTex, vUv);
    if (t.a < .5) discard;
    float dist = length(vRel);
    float sky = pow(.82, 15. * (1. - vLight.x));
    float lantern = .62 * pow(max(0., 1. - dist / 11.), 1.6);   // small glow round the player, so caves are playable
    float open = smoothstep(56., 74., vRel.y + uEyeY);   // high up, shade is never as dark as a cave
    float shade = vLight.y;
    if (uModel) { vec3 n = normalize(cross(dFdx(vRel), dFdy(vRel))); shade *= dot(n * n, mix(uMinus, uPlus, step(0., n))); }
    shade = mix(shade, min(1., shade * .55 + .42), uFlat * vLight.x);
    vec3 air = uSun * mix(vec3(1), mix(vec3(.80, .92, 1.20), vec3(1.04, 1., .94), smoothstep(.42, .98, shade)), uWater ? 0. : uCool);
    vec3 light = max(max(sky, .3 * open) * air, vec3(1., .82, .58) * lantern + vec3(.035, .035, .05));
    // Where it is dark, firelight takes the place of the blue of night and makes a warm pool; full daylight stays as it is.
    if (vLight.z > 0.) {
        float fire = pow(vLight.z, 1.35) * (1. - smoothstep(.55, .97, dot(light, vec3(.3, .5, .2))));
        light = light * (1. - .8 * fire) + vec3(1.36, .98, .56) * fire;
    }
    vec3 c = t.rgb * vTint * light * shade;
    float alpha = uAlpha;
    if (uWater) { vec2 s = surf(dist); c = mix(mix(c, vec3(.30, .66, .66) * light * shade, s.y * .35), vec3(.93, .97, .98) * light, s.x * .9); alpha = mix(alpha, .95, s.x); }
    c = mix(c, vec3(1), uFlash);
    float fog = clamp((dist - uFog.x) / (uFog.y - uFog.x), 0., 1.);
    float outside = max(open, smoothstep(.0, .55, vLight.x));   // unlit caves fade to dark, not to daylight
    vec3 dir = vRel / dist;
    if (uRain.a > 0. && !uUnder) c = mix(c, rainColour(dir), outside * wet(dir, dist));
    if (fog > 0.) c = mix(c, (uUnder ? uFogColour : skyColour(dir)) * mix(.03, 1., outside), fog);
    colour = vec4(c, alpha);
}
