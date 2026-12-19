#version 150
#define PI 3.1415926538

uniform sampler2D DiffuseSampler;
uniform sampler2D MaskSampler;

in vec2 texCoord;
out vec4 fragColor;

uniform vec2 InSize;

uniform float TSEffectLength;
uniform float TSTicks;
uniform float TSLength;
uniform vec2 CenterScreenCoord;
uniform float FadeInLength;

uniform vec3 Gray;
uniform vec3 RedMatrix;
uniform vec3 GreenMatrix;
uniform vec3 BlueMatrix;
uniform vec3 Offset;
uniform vec3 ColorScale;
uniform float Saturation;

vec3 safeInversionWave(vec3 rgb) {
    float luma = dot(rgb, vec3(0.299, 0.587, 0.114));
    vec3 inv = 1.0 - rgb;
    inv = clamp((inv - 0.5) * 1.25 + 0.5, 0.0, 1.0);
    vec3 tintedInv = vec3(inv.r * 0.82, inv.g * 0.94, inv.b * 1.12);
    float nightCap = mix(0.56, 0.92, smoothstep(0.05, 0.35, luma));
    return clamp(tintedInv * nightCap, 0.0, 1.0);
}

vec3 zaWarudoPaletteWave(vec3 rgb) {
    float luma = dot(rgb, vec3(0.299, 0.587, 0.114));
    float normLuma = clamp(pow(luma, 0.65) * 1.15, 0.0, 1.0);

    vec3 darkWindow = vec3(0.58, 0.52, 0.82);
    vec3 deepShadow = vec3(0.22, 0.14, 0.34);
    vec3 wallOlive = vec3(0.56, 0.66, 0.14);
    vec3 brightCyan = vec3(0.32, 0.72, 0.82);
    vec3 auraPink = vec3(0.85, 0.45, 0.78);

    float colorBias = clamp((rgb.r - rgb.b) * 1.5 + 0.5, 0.0, 1.0);
    vec3 midPalette = mix(brightCyan, wallOlive, colorBias);

    vec3 result = mix(darkWindow, deepShadow, smoothstep(0.0, 0.18, normLuma));
    result = mix(result, midPalette, smoothstep(0.16, 0.48, normLuma));
    result = mix(result, wallOlive * 1.15, smoothstep(0.45, 0.78, normLuma));
    result = mix(result, auraPink, smoothstep(0.76, 1.0, normLuma));

    float edgeContrast = fract(normLuma * 4.0) - 0.5;
    result += edgeContrast * 0.06;

    return clamp(result, 0.0, 1.0);
}

vec3 desaturate(vec3 rgb) {
    float saturation = Saturation;
    float fadeIn = 1.0;
    float timeLeft = TSLength - TSTicks;
    if (FadeInLength > 0.0 && timeLeft < FadeInLength) {
        fadeIn = max(timeLeft, 0.0) / FadeInLength;
        saturation = 1.0 - fadeIn * (1.0 - saturation);
    }

    float RedValue = dot(rgb, mix(vec3(1.0, 0.0, 0.0), RedMatrix, fadeIn));
    float GreenValue = dot(rgb, mix(vec3(0.0, 1.0, 0.0), GreenMatrix, fadeIn));
    float BlueValue = dot(rgb, mix(vec3(0.0, 0.0, 1.0), BlueMatrix, fadeIn));
    vec3 OutColor = vec3(RedValue, GreenValue, BlueValue);

    OutColor = (OutColor * ColorScale) + Offset * fadeIn;

    float Luma = dot(OutColor, Gray);
    vec3 Chroma = OutColor - Luma;
    OutColor = (Chroma * saturation) + Luma;

    return OutColor;
}

vec3 applyTimeStopMask(vec3 rgb, float maskAlpha) {
    float maskWeight = smoothstep(0.88, 0.98, maskAlpha);
    return mix(desaturate(rgb), rgb, maskWeight);
}

vec3 animeRainbow(float phase) {
    vec3 col = 0.55 + 0.45 * cos(6.28318 * (phase + vec3(0.0, 0.33, 0.67)));
    return pow(col, vec3(0.85));
}

void main() {
    vec3 rgb = texture(DiffuseSampler, texCoord).rgb;
    float maskAlpha = texture(MaskSampler, texCoord).a;

    if (TSEffectLength > 0.0) {
        float TSEffectTiming = TSTicks / TSEffectLength;
        if (TSLength < 0.0 || TSEffectTiming <= 0.0) {
            fragColor = vec4(rgb, 1.0);
        }
        else if (TSLength >= 100.0 && TSEffectTiming < 1.0) {
            float sizeMax = max(InSize.x, InSize.y) * 2.0;
            vec2 sizeCorr = InSize / sizeMax;
            vec2 texCoordCorr = texCoord * sizeCorr;
            vec2 centerCoord = CenterScreenCoord * sizeCorr;

            float screenCornerDist = max(
                max(distance(centerCoord, vec2(0.0, 0.0)), distance(centerCoord, vec2(sizeCorr.x, 0.0))),
                max(distance(centerCoord, vec2(0.0, sizeCorr.y)), distance(centerCoord, sizeCorr))
            );
            float maxRadius = screenCornerDist * 1.85;
            float distFromCenter = distance(texCoordCorr, centerCoord);

            float r1 = 0.0;
            float r2 = 0.0;
            float r3 = 0.0;
            bool isCollapsing = TSEffectTiming >= 0.72;

            if (!isCollapsing) {
                float p1 = clamp(TSEffectTiming / 0.26, 0.0, 1.0);
                r1 = maxRadius * (1.0 - pow(1.0 - p1, 2.1));

                float p2 = clamp((TSEffectTiming - 0.11) / 0.30, 0.0, 1.0);
                r2 = maxRadius * (1.0 - pow(1.0 - p2, 1.9));

                float p3 = clamp((TSEffectTiming - 0.34) / 0.22, 0.0, 1.0);
                r3 = maxRadius * (1.0 - pow(1.0 - p3, 1.7));
            }
            else {
                float cp = (TSEffectTiming - 0.72) / 0.28;
                float c1 = clamp(1.0 - cp / 0.96, 0.0, 1.0);
                float c2 = clamp(1.0 - (cp - 0.04) / 0.88, 0.0, 1.0);
                float c3 = clamp(1.0 - (cp - 0.10) / 0.78, 0.0, 1.0);

                r1 = maxRadius * pow(c1, 1.6);
                r2 = maxRadius * pow(c2, 1.7);
                r3 = maxRadius * pow(c3, 1.8);
            }

            float flash1 = exp(-pow((TSEffectTiming - 0.26) * 24.0, 2.0)) * 0.42;
            float flash2 = exp(-pow((TSEffectTiming - 0.41) * 22.0, 2.0)) * 0.50;
            float flashCollapse = exp(-pow((TSEffectTiming - 0.72) * 24.0, 2.0)) * 0.45;
            float flashEnd = exp(-pow((TSEffectTiming - 0.98) * 30.0, 2.0)) * 0.55;
            float flashIntensity = flash1 + flash2 + flashCollapse + flashEnd;

            float activeWaveMask = smoothstep(r1 + 0.02, r1 - 0.04, distFromCenter) * (1.0 - smoothstep(r3 + 0.02, r3 - 0.05, distFromCenter));

            vec2 dirFromCenter = normalize(texCoord - CenterScreenCoord + vec2(0.0001));
            float edgeRatio1 = clamp(distFromCenter / max(r1, 0.0001), 0.0, 1.0);

            float shakeStrength = 0.015 * activeWaveMask;
            vec2 shakeOffset = vec2(
                sin(TSTicks * 3.4) * cos(TSTicks * 1.7),
                cos(TSTicks * 4.1) * sin(TSTicks * 2.1)
            ) * shakeStrength;

            float warpSign = isCollapsing ? -1.0 : 1.0;
            float distortionAmount = 0.46 * activeWaveMask * warpSign;
            float ringWave1 = sin(distFromCenter * 48.0 - TSTicks * 2.2 * warpSign) * 0.028 * activeWaveMask;
            float ringWave2 = sin(distFromCenter * 95.0 - TSTicks * 4.0 * warpSign) * 0.014 * activeWaveMask;
            float f = 1.0 - distortionAmount * edgeRatio1 + ringWave1 + ringWave2;

            vec2 baseCoord = mix(texCoord, CenterScreenCoord + (texCoordCorr - centerCoord) * f / sizeCorr + shakeOffset, activeWaveMask);
            float chromaShift = (0.010 + pow(edgeRatio1, 1.5) * 0.028) * activeWaveMask;

            float r = texture(DiffuseSampler, clamp(baseCoord + dirFromCenter * chromaShift, 0.001, 0.999)).r;
            float g = texture(DiffuseSampler, clamp(baseCoord, 0.001, 0.999)).g;
            float b = texture(DiffuseSampler, clamp(baseCoord - dirFromCenter * chromaShift, 0.001, 0.999)).b;
            vec3 sampledRgb = vec3(r, g, b);

            vec3 stage0 = rgb;
            vec3 stage1 = safeInversionWave(sampledRgb);
            vec3 stage2 = zaWarudoPaletteWave(sampledRgb);
            vec3 stage3 = applyTimeStopMask(sampledRgb, maskAlpha);

            float w1 = smoothstep(r1 + 0.015, r1 - 0.035, distFromCenter) * step(0.0001, r1);
            float w2 = smoothstep(r2 + 0.015, r2 - 0.040, distFromCenter) * step(0.0001, r2);
            float w3 = smoothstep(r3 + 0.015, r3 - 0.045, distFromCenter) * step(0.0001, r3);

            vec3 color = mix(stage0, stage1, w1);
            color = mix(color, stage2, w2);
            color = mix(color, stage3, w3);

            float maskWeight = smoothstep(0.88, 0.98, maskAlpha);
            color = mix(color, sampledRgb, maskWeight * 0.85);

            float rim1 = exp(-pow((distFromCenter - r1) / 0.018, 2.0)) * step(0.005, r1) * step(r1, maxRadius * 0.98);
            float rim2 = exp(-pow((distFromCenter - r2) / 0.024, 2.0)) * step(0.005, r2) * step(r2, maxRadius * 0.98);
            float rim3 = exp(-pow((distFromCenter - r3) / 0.020, 2.0)) * step(0.005, r3) * step(r3, maxRadius * 0.98);

            vec3 rainbow1 = animeRainbow(distFromCenter * 4.0 - TSTicks * 0.08 * warpSign);
            vec3 rainbow2 = animeRainbow(distFromCenter * 5.5 - TSTicks * 0.11 * warpSign + 0.33);

            color += vec3(0.55, 0.85, 1.0) * rim1 * 0.75;
            color = mix(color, rainbow2, clamp(rim2 * 0.85, 0.0, 1.0));
            color += rainbow1 * rim3 * 0.65;
            color += vec3(0.85, 0.95, 1.0) * flashIntensity;

            fragColor = vec4(clamp(color, 0.0, 1.0), 1.0);
        }
        else {
            fragColor = vec4(applyTimeStopMask(rgb, maskAlpha), 1.0);
        }
    }
    else {
        fragColor = vec4(applyTimeStopMask(rgb, maskAlpha), 1.0);
    }
}
