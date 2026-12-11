#version 330 core
layout (location = 0) in vec3 aPos;
layout (location = 1) in vec3 aNormal;
layout (location = 2) in vec2 aUv;
layout (location = 3) in vec3 aTangent;

out vec3 vWorldPos;
out vec2 vUv;
out vec4 vLightSpacePos;
out mat3 vTBN;

uniform mat4 uModel;
uniform mat4 uViewProj;
uniform mat4 uLightSpaceMatrix;
uniform vec2 uUvScale;

void main() {
    vec4 worldPos = uModel * vec4(aPos, 1.0);
    vWorldPos = worldPos.xyz;
    vUv = aUv * uUvScale;
    vLightSpacePos = uLightSpaceMatrix * worldPos;

    mat3 normalMat = transpose(inverse(mat3(uModel)));
    vec3 N = normalize(normalMat * aNormal);
    vec3 T = normalize(normalMat * aTangent);
    T = normalize(T - dot(T, N) * N);
    vec3 B = cross(N, T);
    vTBN = mat3(T, B, N);

    gl_Position = uViewProj * worldPos;
}
