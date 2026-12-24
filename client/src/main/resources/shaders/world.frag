#version 330 core
in vec3 vUv; in vec3 vLight; in vec3 vTint; in vec3 vRel; in vec3 vSurf; flat in int vWay;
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
uniform vec4 uHeld;   // the lantern in the hand, from the eye; its strength
uniform sampler2D uTops; uniform vec3 uEyeAt;   // heights round the camera; the eye in that map
// How much sun gets here: walks towards it over the map of heights.
float sunlit(vec3 n) {
    if (uSunDir.y < .03) return 1.;
    vec3 p = vRel + uEyeAt + n * .06; float at = .35, step = .55;
    for (int i = 0; i < 18; i++) {
        vec3 q = p + uSunDir * at / max(.2, length(uSunDir.xz)); vec4 h = texelFetch(uTops, ivec2(q.xz), 0) * 255.;
        if (q.y < h.b || q.y < h.r && q.y > h.g) return 0.;
        at += step; step *= 1.19;
    }
    return 1.;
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
    if (uMood > 0.) lantern *= .28;
    float open = smoothstep(56., 74., vRel.y + uEyeY);   // high up, shade is never as dark as a cave
    float shade = vLight.y;
    if (uModel) { vec3 n = normalize(cross(dFdx(vRel), dFdy(vRel))); shade *= dot(n * n, mix(uMinus, uPlus, step(0., n))); }
    vec3 nn = vec3(0, 1, 0);
    if (uMood > 0.) {
        nn = normalize(cross(dFdx(vRel), dFdy(vRel))); float facing = dot(nn, uSunDir);
        float s = facing > .02 || uWater ? sunlit(nn) : 0.; if (dist > 100.) s = 1.;
        shade *= mix(.62, 1.10, s * smoothstep(0., .25, facing + (uWater ? .3 : 0.)));
        if (!uWater) shade = max(shade, .40);
    }
    shade = mix(shade, min(1., shade * .55 + .42), uFlat * vLight.x);
    vec3 air = uSun * mix(vec3(1), mix(vec3(.80, .92, 1.20), vec3(1.04, 1., .94), smoothstep(.42, .98, shade)), uWater ? 0. : uCool);
    if (uMood > 0.) air = uSun * mix(vec3(.72, .92, 1.34), vec3(1.10, .99, .80), smoothstep(.5, .95, shade));
    vec3 light = max(max(sky, .3 * open) * air, vec3(1., .82, .58) * lantern + vec3(.035, .035, .05));
    // Where it is dark, firelight takes the place of the blue of night and makes a warm pool; full daylight stays as it is.
    if (vLight.z > 0.) {
        float fire = pow(vLight.z, uMood > 0. ? 2.6 : 1.35) * (1. - smoothstep(.55, .97, dot(light, vec3(.3, .5, .2))));
        light = light * (1. - .8 * fire) + vec3(1.36, .98, .56) * fire;
    }
    vec3 base = t.rgb * vTint;
    if (uMood > 0. && !uWater) {
        base = mix(base, vec3(dot(base, vec3(.3, .55, .15))) * vec3(.94, 1., 1.08), .22 * vLight.x);
        vec2 px8 = floor(fract(vUv.xy) * 32.); vec3 w = vRel + uEyeAt; float n = fract(sin(dot(px8 + floor(w.xz), vec2(12.9898, 78.233))) * 43758.5453), rim = 0.;
        vec4 own = texelFetch(uTops, ivec2(w.xz - nn.xz * .1), 0) * 255.; float top = abs(w.y - own.r) < .3 ? own.r : own.b;
        if (nn.y > .9) { vec2 f = fract(w.xz) - .5; vec2 far = abs(f.x) > abs(f.y) ? vec2(sign(f.x), 0) : vec2(0, sign(f.y)); vec4 h = texelFetch(uTops, ivec2(floor(w.xz) + far), 0) * 255.; bool drop = h.b < w.y - .4 && (h.r < w.y - .4 || h.g > w.y + .5);
            rim = (drop ? smoothstep(.22, .5, max(abs(f.x), abs(f.y))) * 1.1 : 0.); }
        else if (abs(nn.y) < .3 && w.y > top - .2 && w.y < top + .02) rim = .85;
        base = mix(base, vec3(.86, .93, 1.), step(n, rim) * .6 * step(.6, vLight.x));
    }
    if (uMood > 0. && uWater) base = mix(base, vec3(.10, .50, .54), .55);
    vec3 c = base * light * shade;
    if (uMood > 0. && vLight.z > 0.) c += base * vec3(1.5, .72, .22) * pow(vLight.z, 2.6) * .8;
    float alpha = uAlpha;
    if (uWater) { vec2 s = surf(dist); c = mix(mix(c, vec3(.30, .66, .66) * light * shade, s.y * .35), vec3(.93, .97, .98) * light, s.x * .9); alpha = mix(alpha, .95, s.x); }
    c = mix(c, vec3(1), uFlash);
    float fog = clamp((dist - uFog.x) / (uFog.y - uFog.x), 0., 1.);
    if (uMood > 0. && !uUnder) fog = max(fog, uMood * (1. - exp(-pow(dist / uFog.y * 1.75, 1.6))) * (1. - .0 * vLight.z));
    float outside = max(open, smoothstep(.0, .55, vLight.x));   // unlit caves fade to dark, not to daylight
    vec3 dir = vRel / dist;
    if (uRain.a > 0. && !uUnder) c = mix(c, rainColour(dir), outside * wet(dir, dist));
    if (fog > 0.) c = mix(c, (uUnder ? uFogColour : skyColour(dir)) * mix(.03, 1., outside), fog);
    if (uHeld.w > 0.) {   // its light in the haze: how much of the way to here runs close by it
        vec3 to = vRel - uHeld.xyz; vec3 lampOn = vec3(1., .50, .17) * uHeld.w * pow(max(0., 1. - length(to) / 13.), 2.) * .62;
        c += base * lampOn * (1. - fog);
        float b = dot(uHeld.xyz, dir), h = max(.35, length(uHeld.xyz - dir * b)), way = (atan((min(dist, 30.) - b) / h) + atan(b / h)) / h; c += vec3(1., .47, .14) * uHeld.w * min(way, 4.) * .05;
    }
    colour = vec4(c, alpha);
}
