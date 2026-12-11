#version 330 core
layout (location = 0) in vec2 aPos;
layout (location = 1) in vec2 aUv;
layout (location = 2) in vec4 aColor;
layout (location = 3) in vec4 aBorderColor;
layout (location = 4) in vec4 aRectParams;
layout (location = 5) in vec4 aExtra;

uniform vec2 uScreenSize;

out vec2 vUv;
out vec4 vColor;
out vec4 vBorderColor;
out vec4 vRectParams;
out vec4 vExtra;

void main() {
    vec2 ndc = (aPos / uScreenSize) * 2.0 - 1.0;
    gl_Position = vec4(ndc.x, -ndc.y, 0.0, 1.0);
    vUv = aUv;
    vColor = aColor;
    vBorderColor = aBorderColor;
    vRectParams = aRectParams;
    vExtra = aExtra;
}
