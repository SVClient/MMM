#version 330 core
in vec3 vWorldDir;
out vec4 FragColor;

uniform vec3 uSunDir;
uniform vec3 uZenithColor;
uniform vec3 uHorizonColor;
uniform float uTime;
uniform float uCloudCoverage;
uniform float uSunIntensity;

float hash(vec2 p) {
    p = fract(p * vec2(123.34, 456.21));
    p += dot(p, p + 45.32);
    return fract(p.x * p.y);
}

float noise(vec2 p) {
    vec2 i = floor(p);
    vec2 f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    float a = hash(i);
    float b = hash(i + vec2(1.0, 0.0));
    float c = hash(i + vec2(0.0, 1.0));
    float d = hash(i + vec2(1.0, 1.0));
    return mix(mix(a, b, f.x), mix(c, d, f.x), f.y);
}

float fbm(vec2 p) {
    float v = 0.0;
    float a = 0.5;
    for (int i = 0; i < 4; i++) {
        v += a * noise(p);
        p *= 2.04;
        a *= 0.5;
    }
    return v;
}

void main() {
    vec3 dir = normalize(vWorldDir);
    vec3 sunDir = normalize(uSunDir);
    float sunElev = sunDir.y;

    float dayFactor = smoothstep(-0.18, 0.25, sunElev);
    float sunsetFactor = smoothstep(-0.2, 0.05, sunElev) * (1.0 - smoothstep(0.05, 0.35, sunElev));

    vec3 dayZenith = uZenithColor;
    vec3 dayHorizon = uHorizonColor;
    vec3 nightZenith = vec3(0.015, 0.025, 0.06);
    vec3 nightHorizon = vec3(0.04, 0.06, 0.12);
    vec3 sunsetHorizon = vec3(0.95, 0.42, 0.18);

    vec3 zenith = mix(nightZenith, dayZenith, dayFactor);
    vec3 horizon = mix(nightHorizon, dayHorizon, dayFactor);
    horizon = mix(horizon, sunsetHorizon, sunsetFactor * 0.75);

    float h = clamp(dir.y, 0.0, 1.0);
    vec3 sky = mix(horizon, zenith, pow(h, 0.52));

    if (dir.y < 0.0) {
        vec3 groundCol = mix(vec3(0.03, 0.035, 0.04), vec3(0.16, 0.15, 0.14), dayFactor);
        sky = mix(horizon, groundCol, clamp(-dir.y * 4.0, 0.0, 1.0));
    }

    float sunDot = max(dot(dir, sunDir), 0.0);
    vec3 mieTint = mix(vec3(1.0, 0.5, 0.25), vec3(1.0, 0.94, 0.84), smoothstep(0.0, 0.3, sunElev));
    float mieGlow = pow(sunDot, 12.0) * 0.35 + pow(sunDot, 128.0) * 0.7;
    float sunDisk = smoothstep(0.99935, 0.99975, sunDot) * 14.0;
    sky += mieTint * (mieGlow + sunDisk) * uSunIntensity * smoothstep(-0.12, 0.05, sunElev);

    if (dir.y > 0.02 && uCloudCoverage > 0.01) {
        vec2 cloudUv = dir.xz / (dir.y + 0.18) * 1.4 + vec2(uTime * 0.015, uTime * 0.008);
        float n = fbm(cloudUv);
        float cloudMask = smoothstep(1.0 - uCloudCoverage * 0.65, 1.0 - uCloudCoverage * 0.65 + 0.25, n);
        cloudMask *= smoothstep(0.02, 0.22, dir.y);
        vec3 cloudCol = mix(vec3(0.15, 0.18, 0.25), vec3(1.0, 0.97, 0.94), dayFactor);
        cloudCol = mix(cloudCol, sunsetHorizon * 1.1, sunsetFactor * 0.6);
        sky = mix(sky, cloudCol, cloudMask * 0.55);
    }

    float nightMask = 1.0 - smoothstep(-0.15, 0.12, sunElev);
    if (dir.y > 0.0 && nightMask > 0.01) {
        vec2 starUv = dir.xz / (dir.y + 0.35) * 95.0;
        float starVal = hash(floor(starUv));
        if (starVal > 0.9955) {
            float twinkle = 0.65 + 0.35 * sin(uTime * 3.0 + starVal * 100.0);
            sky += vec3(0.85, 0.9, 1.0) * twinkle * nightMask * smoothstep(0.0, 0.25, dir.y) * 1.5;
        }
    }

    FragColor = vec4(sky, 1.0);
}
