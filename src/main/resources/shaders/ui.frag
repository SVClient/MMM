#version 330 core
in vec2 vUv;
in vec4 vColor;
in vec4 vBorderColor;
in vec4 vRectParams;
in vec4 vExtra;

uniform sampler2D uTexture;

out vec4 fragColor;

float roundedBoxSdf(vec2 p, vec2 halfSize, float radius) {
    float r = min(radius, min(halfSize.x, halfSize.y));
    vec2 q = abs(p) - halfSize + vec2(r);
    return length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - r;
}

void main() {
    float mode = vExtra.x;
    if (mode < 0.5) {
        vec2 halfSize = vRectParams.xy * 0.5;
        vec2 p = vUv - halfSize;
        float dist = roundedBoxSdf(p, halfSize, vRectParams.z);
        float aa = max(fwidth(dist), 0.75);
        float fillAlpha = 1.0 - smoothstep(-aa, aa, dist);
        vec4 color = vColor;
        if (vRectParams.w > 0.001) {
            float borderFactor = smoothstep(-vRectParams.w - aa, -vRectParams.w + aa, dist);
            color = mix(vColor, vBorderColor, borderFactor);
        }
        color.a *= fillAlpha;
        if (color.a <= 0.001) discard;
        fragColor = color;
    } else if (mode < 1.5) {
        vec2 halfSize = vRectParams.xy * 0.5;
        vec2 p = vUv - halfSize;
        float dist = roundedBoxSdf(p, halfSize, vRectParams.z);
        float blur = max(vExtra.y, 1.0);
        float alpha = 1.0 - smoothstep(-blur * 0.35, blur, dist);
        vec4 color = vColor;
        color.a *= alpha * alpha;
        if (color.a <= 0.001) discard;
        fragColor = color;
    } else {
        vec4 tex = texture(uTexture, vUv);
        vec4 color = tex * vColor;
        if (color.a <= 0.001) discard;
        fragColor = color;
    }
}
