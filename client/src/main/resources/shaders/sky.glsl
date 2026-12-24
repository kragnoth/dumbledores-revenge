// Shared by the sky and everything that fades into it.
uniform vec3 uBand[4];      // sky colours from the horizon up
uniform vec3 uSunDir;
uniform float uGlow;        // twilight: the side away from the sun is a band further on
uniform vec4 uRain;         // colour of rain seen from afar, and how much of it there is
uniform vec4 uFront;        // way the storm walks (x, z), how far its front is past the camera, its length
uniform float uEyeY, uMood;

float speck(float n) { return fract(sin(n * 127.1) * 43758.5453); }
// Broad bands with short passages between them.
vec3 bands(vec3 dir) {
    float up = max(0., dir.y);
    if (uGlow > 0.) { vec2 a = normalize(dir.xz + 1e-5), b = normalize(uSunDir.xz + 1e-5); up += uGlow * .16 * (1. - smoothstep(-.6, .9, dot(a, b))); }
    vec3 c = mix(uBand[0], uBand[1], smoothstep(.02, .14, up));
    c = mix(c, uBand[2], smoothstep(.14, .28, up));
    c = mix(c, uBand[3], smoothstep(.26, .46, up));
    if (uMood > 0.) c = mix(c, vec3(1., .80, .50), uMood * uSunDir.y * 0. + .62 * uMood * pow(max(0., dot(dir, uSunDir)), 5.) * (1. - smoothstep(.2, .7, dir.y)));
    return c;
}
// How much of the view along a ray is taken by rain: it depends on the length of the way that lies inside the strip and below the clouds.
float wet(vec3 dir, float dist) {
    float v = dot(dir.xz, uFront.xy), lo = 0., hi = dist;
    if (abs(v) > 1e-4) { float a = (uFront.z - uFront.w) / v, b = uFront.z / v; lo = max(0., min(a, b)); hi = min(dist, max(a, b)); }
    else if (uFront.z < 0. || uFront.z > uFront.w) return 0.;
    float ragged = floor(atan(dir.x, dir.z) * 24.);
    if (dir.y > 0.) hi = min(hi, (165. + 30. * speck(ragged) - uEyeY) / dir.y);
    return uRain.a * (1. - smoothstep(380., 700., lo)) * (1. - exp(-max(0., hi - lo) / 110.));
}
// Hanging curtains, a little lighter and darker.
vec3 rainColour(vec3 dir) { float a = atan(dir.x, dir.z); return uRain.rgb * (.94 + .08 * speck(floor(a * 24.)) + .05 * speck(floor(a * 90. + dir.y * 9.))); }
vec3 skyColour(vec3 dir) {
    vec3 c = bands(dir);
    return uRain.a > 0. ? mix(c, rainColour(dir), wet(dir, 1e4)) : c;
}
