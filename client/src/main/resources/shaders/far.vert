#version 330 core
layout(location = 0) in vec4 aAt;   // across, height, how far the real slope reaches towards the camera there, and which place it is
uniform mat4 uMatrix; uniform float uEyeY, uHaze, uDot;  // half as wide as one dot of the picture, one block away
uniform vec4 uPlace[32];            // middle from the camera (x, z), how strong it is, below which height a hill hides it
uniform vec2 uFoot[32];             // heights between which it comes out of the haze above the ground
out vec3 vRel; flat out vec4 vPlace; flat out vec2 vFoot;
void main() {
    int i = int(aAt.w + .5); vPlace = uPlace[i]; vFoot = uFoot[i];
    float d = max(1., length(vPlace.xy)); vec2 to = vPlace.xy / d;
    // Never thinner than a dot, or a column far away would fall between two of them.
    float across = sign(aAt.x) * max(abs(aAt.x), uDot * d);
    vRel = vec3(vPlace.x - to.y * across, aAt.y - uEyeY, vPlace.y + to.x * across);
    // A little nearer and smaller, which looks the same: just before its own slope, so that trees standing there are not covered,
    // and never behind the end of the haze, where land has the colour of the sky and would cut holes.
    gl_Position = uMatrix * vec4(vRel * max(.3, min(d - aAt.z - 5., uHaze) / d), 1);
}
