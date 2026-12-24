#version 330 core
layout(location = 0) in vec3 aPos;
layout(location = 1) in vec3 aUv;     // u, v, texture layer
layout(location = 2) in vec3 aLight;  // sky light, face shade, light from blocks; all 0..1
layout(location = 3) in vec4 aTint;   // half the biome's colour factor; then which way the face looks, see Mesher.look
uniform mat4 uViewProj;
uniform vec3 uOffset;                 // model origin relative to the camera
uniform float uScale, uTime, uSlide;
uniform mat3 uTurn;                   // turns a machine part about its centre
uniform float uSide[16];               // how much more or less light each way gets now than at the bake
uniform bool uModel;                    // turns: only what the bake added to the shade of the side counts, see world.frag
const float BAKED[6] = float[](1., .5, .8, .8, .64, .64);
uniform vec2 uLit;                    // light on a machine part; negative x = use the light in the vertices
out vec3 vUv; out vec3 vLight; out vec3 vTint; out vec3 vRel;
flat out int vWay;
out vec3 vSurf;                        // place in the chunk, and 1 where water meets land
void main() {
    int way = int(aTint.a * 255. + .5) & 15; vSurf = vec3(aPos.xz, way == 14 ? 1. : way == 13 ? .45 : 0.);
    vWay = way;
    vec3 rel = uOffset + uTurn * aPos * uScale;
    vUv = aUv; vLight = uLit.x < 0. ? aLight : vec3(uLit.x, aLight.y, uLit.y); vLight.y = !uModel ? aLight.y * uSide[way] : way < 6 ? aLight.y / BAKED[way] : 1.; vRel = rel; vTint = aTint.rgb * 255. / 127.;
    float run = fract(aUv.z);                                 // running liquid: water .25, lava .4
    if (run > .1 && run < .2) vUv.y -= uSlide;                // top of a belt
    else if (run > .1) vUv.y -= uTime * (run > .3 ? .25 : 1.);
    gl_Position = uViewProj * vec4(rel, 1);
}
