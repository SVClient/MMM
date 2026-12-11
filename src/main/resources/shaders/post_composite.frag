#version 330 core
in vec2 vUv;
out vec4 FragColor;

uniform sampler2D uHdrTex;
uniform sampler2D uBloomTex;
uniform bool uBloomEnabled;
uniform float uBloomIntensity;
uniform float uExposure;
uniform float uVignetteIntensity;
uniform bool uFxaaEnabled;

vec3 acesFilm(vec3 x) {
    float a = 2.51;
    float b = 0.03;
    float c = 2.43;
    float d = 0.59;
    float e = 0.14;
    return clamp((x * (a * x + b)) / (x * (c * x + d) + e), 0.0, 1.0);
}

float hdrLuma(vec3 hdr) {
    return dot(hdr, vec3(0.299, 0.587, 0.114));
}

void main() {
    vec3 hdr;
    if (uFxaaEnabled) {
        vec2 texel = 1.0 / vec2(textureSize(uHdrTex, 0));
        vec3 rgbM  = texture(uHdrTex, vUv).rgb;
        vec3 rgbNW = texture(uHdrTex, vUv + vec2(-1.0, -1.0) * texel).rgb;
        vec3 rgbNE = texture(uHdrTex, vUv + vec2( 1.0, -1.0) * texel).rgb;
        vec3 rgbSW = texture(uHdrTex, vUv + vec2(-1.0,  1.0) * texel).rgb;
        vec3 rgbSE = texture(uHdrTex, vUv + vec2( 1.0,  1.0) * texel).rgb;

        float lM  = hdrLuma(rgbM);
        float lNW = hdrLuma(rgbNW);
        float lNE = hdrLuma(rgbNE);
        float lSW = hdrLuma(rgbSW);
        float lSE = hdrLuma(rgbSE);

        float lMin = min(lM, min(min(lNW, lNE), min(lSW, lSE)));
        float lMax = max(lM, max(max(lNW, lNE), max(lSW, lSE)));

        vec2 dir;
        dir.x = -((lNW + lNE) - (lSW + lSE));
        dir.y =  ((lNW + lSW) - (lNE + lSE));
        float dirReduce = max((lNW + lNE + lSW + lSE) * 0.03125, 0.0078125);
        float rcpDirMin = 1.0 / (min(abs(dir.x), abs(dir.y)) + dirReduce);
        dir = clamp(dir * rcpDirMin, vec2(-6.0), vec2(6.0)) * texel;

        vec3 rgbA = 0.5 * (
            texture(uHdrTex, vUv + dir * (1.0 / 3.0 - 0.5)).rgb +
            texture(uHdrTex, vUv + dir * (2.0 / 3.0 - 0.5)).rgb);
        vec3 rgbB = rgbA * 0.5 + 0.25 * (
            texture(uHdrTex, vUv + dir * -0.5).rgb +
            texture(uHdrTex, vUv + dir * 0.5).rgb);
        float lB = hdrLuma(rgbB);
        hdr = (lB < lMin || lB > lMax) ? rgbA : rgbB;
    } else {
        hdr = texture(uHdrTex, vUv).rgb;
    }

    if (uBloomEnabled) {
        hdr += texture(uBloomTex, vUv).rgb * uBloomIntensity;
    }

    vec3 mapped = acesFilm(hdr * uExposure);
    vec3 color = pow(mapped, vec3(1.0 / 2.2));

    vec2 centered = vUv - 0.5;
    float vig = 1.0 - dot(centered, centered) * uVignetteIntensity * 2.0;
    color *= clamp(vig, 0.0, 1.0);

    FragColor = vec4(color, 1.0);
}
