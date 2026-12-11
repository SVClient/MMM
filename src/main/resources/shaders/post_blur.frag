#version 330 core
in vec2 vUv;
out vec4 FragColor;
uniform sampler2D uImage;
uniform bool uHorizontal;
void main() {
    float weights[5] = float[](0.227027, 0.1945946, 0.1216216, 0.054054, 0.016216);
    vec2 texel = 1.0 / vec2(textureSize(uImage, 0));
    vec3 result = texture(uImage, vUv).rgb * weights[0];
    vec2 offset = uHorizontal ? vec2(texel.x, 0.0) : vec2(0.0, texel.y);
    for (int i = 1; i < 5; i++) {
        result += texture(uImage, vUv + offset * float(i)).rgb * weights[i];
        result += texture(uImage, vUv - offset * float(i)).rgb * weights[i];
    }
    FragColor = vec4(result, 1.0);
}
