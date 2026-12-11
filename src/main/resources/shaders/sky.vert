#version 330 core
layout (location = 0) in vec3 aPos;
out vec3 vWorldDir;
uniform mat4 uViewNoTrans;
uniform mat4 uProjection;
void main() {
    vWorldDir = aPos;
    vec4 pos = uProjection * uViewNoTrans * vec4(aPos, 1.0);
    gl_Position = pos.xyww;
}
