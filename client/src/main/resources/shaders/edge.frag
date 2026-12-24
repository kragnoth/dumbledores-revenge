#version 330 core
// Puts a dark edge round the picture of a thing, once, when it is made.
in vec2 vUv; out vec4 colour;
uniform sampler2D uImage; uniform vec2 uAt; uniform float uEdge;
void main() {
    ivec2 p = ivec2(gl_FragCoord.xy - uAt); int e = int(uEdge); colour = texelFetch(uImage, p, 0); if (colour.a > .5) return;
    for (int y = -e; y <= e; y++) for (int x = -e; x <= e; x++) { ivec2 q = p + ivec2(x, y); if (abs(x) + abs(y) <= e && min(q.x, q.y) >= 0 && texelFetch(uImage, q, 0).a > .5) { colour = vec4(.078, .067, .059, 1); return; } }
    colour = vec4(.078, .067, .059, 0);
}
