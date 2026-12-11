#version 330 core
in vec3 vWorldPos;
in vec2 vUv;
in vec4 vLightSpacePos;
in mat3 vTBN;

out vec4 FragColor;

// Material
uniform vec4 uAlbedo;
uniform float uMetallic;
uniform float uRoughness;
uniform float uAo;
uniform vec3 uEmissive;
uniform float uEmissiveIntensity;
uniform bool uHasAlbedoMap;
uniform bool uHasNormalMap;
uniform bool uHasMetallicRoughnessMap;
uniform bool uReceiveShadow;

uniform sampler2D uAlbedoMap;
uniform sampler2D uNormalMap;
uniform sampler2D uMetallicRoughnessMap;
uniform sampler2D uShadowMap;

// Camera & Sky IBL
uniform vec3 uCamPos;
uniform vec3 uSkyZenithColor;
uniform vec3 uSkyHorizonColor;

// Directional light
uniform bool uHasDirLight;
uniform vec3 uDirLightDir;
uniform vec3 uDirLightColor;
uniform float uDirLightIntensity;
uniform bool uShadowsEnabled;

// Local lights (point = 0, spot = 1)
uniform int uNumLights;
uniform int uLightType[16];
uniform vec3 uLightPos[16];
uniform vec3 uLightDir[16];
uniform vec3 uLightColor[16];
uniform float uLightIntensity[16];
uniform float uLightRange[16];
uniform float uLightInnerCos[16];
uniform float uLightOuterCos[16];

const float PI = 3.14159265359;

float distributionGGX(vec3 N, vec3 H, float roughness) {
    float a = roughness * roughness;
    float a2 = a * a;
    float NdotH = max(dot(N, H), 0.0);
    float NdotH2 = NdotH * NdotH;
    float denom = (NdotH2 * (a2 - 1.0) + 1.0);
    return a2 / max(PI * denom * denom, 0.00001);
}

float geometrySchlickGGX(float NdotV, float roughness) {
    float r = roughness + 1.0;
    float k = (r * r) / 8.0;
    return NdotV / max(NdotV * (1.0 - k) + k, 0.00001);
}

float geometrySmith(vec3 N, vec3 V, vec3 L, float roughness) {
    float NdotV = max(dot(N, V), 0.0);
    float NdotL = max(dot(N, L), 0.0);
    return geometrySchlickGGX(NdotV, roughness) * geometrySchlickGGX(NdotL, roughness);
}

vec3 fresnelSchlick(float cosTheta, vec3 F0) {
    return F0 + (1.0 - F0) * pow(clamp(1.0 - cosTheta, 0.0, 1.0), 5.0);
}

vec3 fresnelSchlickRoughness(float cosTheta, vec3 F0, float roughness) {
    return F0 + (max(vec3(1.0 - roughness), F0) - F0) * pow(clamp(1.0 - cosTheta, 0.0, 1.0), 5.0);
}

vec3 evaluatePbr(vec3 N, vec3 V, vec3 L, vec3 radiance, vec3 albedo, float metallic, float roughness, vec3 F0) {
    vec3 H = normalize(V + L);
    float NDF = distributionGGX(N, H, roughness);
    float G = geometrySmith(N, V, L, roughness);
    vec3 F = fresnelSchlick(max(dot(H, V), 0.0), F0);

    vec3 numerator = NDF * G * F;
    float denominator = 4.0 * max(dot(N, V), 0.0) * max(dot(N, L), 0.0) + 0.0001;
    vec3 specular = numerator / denominator;

    vec3 kS = F;
    vec3 kD = (vec3(1.0) - kS) * (1.0 - metallic);
    float NdotL = max(dot(N, L), 0.0);
    return (kD * albedo / PI + specular) * radiance * NdotL;
}

float computeShadow(vec4 lightSpacePos, vec3 N, vec3 lightDir) {
    if (!uShadowsEnabled || !uReceiveShadow) {
        return 0.0;
    }
    vec3 projCoords = lightSpacePos.xyz / lightSpacePos.w;
    projCoords = projCoords * 0.5 + 0.5;
    if (projCoords.z > 1.0 || projCoords.x < 0.0 || projCoords.x > 1.0 || projCoords.y < 0.0 || projCoords.y > 1.0) {
        return 0.0;
    }
    float bias = max(0.0022 * (1.0 - max(dot(N, lightDir), 0.0)), 0.0005);
    vec2 texelSize = 1.0 / vec2(textureSize(uShadowMap, 0));
    float shadow = 0.0;
    shadow += (projCoords.z - bias > texture(uShadowMap, projCoords.xy + vec2(-0.9, -0.3) * texelSize).r) ? 1.0 : 0.0;
    shadow += (projCoords.z - bias > texture(uShadowMap, projCoords.xy + vec2( 0.9,  0.3) * texelSize).r) ? 1.0 : 0.0;
    shadow += (projCoords.z - bias > texture(uShadowMap, projCoords.xy + vec2(-0.3,  0.9) * texelSize).r) ? 1.0 : 0.0;
    shadow += (projCoords.z - bias > texture(uShadowMap, projCoords.xy + vec2( 0.3, -0.9) * texelSize).r) ? 1.0 : 0.0;
    return shadow * 0.25;
}

vec3 sampleSkyIrradiance(vec3 dir) {
    float up = clamp(dir.y * 0.5 + 0.5, 0.0, 1.0);
    vec3 ground = uSkyHorizonColor * 0.16;
    vec3 sky = mix(uSkyHorizonColor * 0.9, uSkyZenithColor * 1.1, clamp(dir.y, 0.0, 1.0));
    return mix(ground, sky, up);
}

vec3 sampleSkyReflection(vec3 dir, float roughness) {
    float horizonBlend = smoothstep(-0.06, 0.08 + roughness * 0.25, dir.y);
    vec3 ground = uSkyHorizonColor * 0.10;
    vec3 sky = mix(uSkyHorizonColor * 0.95, uSkyZenithColor * 1.25, pow(clamp(dir.y, 0.0, 1.0), 0.6));
    vec3 env = mix(ground, sky, horizonBlend);

    if (uHasDirLight) {
        vec3 sunDir = normalize(-uDirLightDir);
        float sunDot = max(dot(dir, sunDir), 0.0);
        float power = mix(320.0, 10.0, roughness * roughness);
        float specHighlight = pow(sunDot, power) * mix(2.8, 0.25, roughness);
        env += uDirLightColor * specHighlight * uDirLightIntensity * 0.35;
    }
    return env;
}

void main() {
    vec4 albedoSample = uAlbedo;
    if (uHasAlbedoMap) {
        vec4 tex = texture(uAlbedoMap, vUv);
        albedoSample *= vec4(pow(tex.rgb, vec3(2.2)), tex.a);
    }
    if (albedoSample.a < 0.01) {
        discard;
    }

    float metallic = uMetallic;
    float roughness = uRoughness;
    if (uHasMetallicRoughnessMap) {
        vec3 mr = texture(uMetallicRoughnessMap, vUv).rgb;
        roughness *= mr.g;
        metallic *= mr.b;
    }
    roughness = clamp(roughness, 0.04, 1.0);

    vec3 N = normalize(vTBN[2]);
    if (uHasNormalMap) {
        vec3 tangentNormal = texture(uNormalMap, vUv).xyz * 2.0 - 1.0;
        N = normalize(vTBN * tangentNormal);
    }
    if (!gl_FrontFacing) {
        N = -N;
    }

    vec3 toCam = uCamPos - vWorldPos;
    float camDist = length(toCam);
    vec3 V = toCam / max(camDist, 0.0001);
    vec3 F0 = mix(vec3(0.04), albedoSample.rgb, metallic);
    vec3 Lo = vec3(0.0);

    if (uHasDirLight) {
        vec3 L = normalize(-uDirLightDir);
        vec3 radiance = uDirLightColor * uDirLightIntensity;
        float shadow = computeShadow(vLightSpacePos, N, L);
        Lo += (1.0 - shadow) * evaluatePbr(N, V, L, radiance, albedoSample.rgb, metallic, roughness, F0);
    }

    for (int i = 0; i < uNumLights; i++) {
        vec3 toLight = uLightPos[i] - vWorldPos;
        float dist = length(toLight);
        float range = max(uLightRange[i], 0.001);
        if (dist >= range) {
            continue;
        }
        vec3 L = toLight / max(dist, 0.0001);
        float attenuation = clamp(1.0 - pow(dist / range, 4.0), 0.0, 1.0);
        attenuation = (attenuation * attenuation) / (dist * dist + 1.0);

        if (uLightType[i] == 1) {
            float theta = dot(L, normalize(-uLightDir[i]));
            float epsilon = max(uLightInnerCos[i] - uLightOuterCos[i], 0.0001);
            float spotFactor = clamp((theta - uLightOuterCos[i]) / epsilon, 0.0, 1.0);
            attenuation *= spotFactor;
        }

        vec3 radiance = uLightColor[i] * uLightIntensity[i] * attenuation;
        Lo += evaluatePbr(N, V, L, radiance, albedoSample.rgb, metallic, roughness, F0);
    }

    vec3 F_ibl = fresnelSchlickRoughness(max(dot(N, V), 0.0), F0, roughness);
    vec3 kD_ibl = (1.0 - F_ibl) * (1.0 - metallic);
    vec3 irradiance = sampleSkyIrradiance(N);
    vec3 diffuseIbl = irradiance * albedoSample.rgb;

    vec3 R = reflect(-V, N);
    vec3 prefiltered = sampleSkyReflection(R, roughness);
    vec3 specularIbl = prefiltered * F_ibl * (1.0 - roughness * 0.35);

    vec3 ambient = (kD_ibl * diffuseIbl + specularIbl) * uAo * 0.52;
    vec3 emissive = uEmissive * uEmissiveIntensity;
    vec3 color = ambient + Lo + emissive;

    // Atmospheric distance fog blending smoothly into horizon
    float fogFactor = smoothstep(28.0, 110.0, camDist);
    color = mix(color, uSkyHorizonColor * 0.75, fogFactor * 0.85);

    FragColor = vec4(color, albedoSample.a);
}
