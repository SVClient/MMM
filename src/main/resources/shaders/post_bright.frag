#version 330 core
in vec2 vUv;
out vec4 FragColor;
uniform sampler2D uHdrTex;
uniform float uThreshold;
void main() {
    vec3 col = texture(uHdrTex, vUv).rgb;
    float brightness = dot(col, vec3(0.2126, 0.7152, 0.0722));
    float knee = max(brightness - uThreshold, 0.0);
    float factor = knee / max(brightness, 0.0001);
    FragColor = vec4(col * factor, 1.0);
}
