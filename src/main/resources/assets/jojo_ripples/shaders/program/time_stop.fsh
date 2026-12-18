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
            float maxRadius = screenCornerDist * 0.78;

            float effectRadiusWorld;
            bool isExpanding = false;
            bool isCollapsing = false;

            if (TSEffectTiming < 0.14) {
                float p = TSEffectTiming / 0.14;
                effectRadiusWorld = maxRadius * (1.0 - pow(1.0 - p, 2.2));
                isExpanding = true;
            }
            else if (TSEffectTiming < 0.78) {
                effectRadiusWorld = maxRadius;
            }
            else {
                float p = (1.0 - TSEffectTiming) / 0.22;
                effectRadiusWorld = maxRadius * pow(p, 1.7);
                isCollapsing = true;
            }

            float distFromCenter = distance(texCoordCorr, centerCoord);

            float ringProgress = clamp((TSEffectTiming - 0.02) / 0.42, 0.0, 1.0);
            float shockRingRadius = screenCornerDist * 1.45 * (1.0 - pow(1.0 - ringProgress, 1.6));
            float ringThickness = 0.022;
            float shockRing = exp(-pow((distFromCenter - shockRingRadius) / ringThickness, 2.0));
            float ringActive = step(0.02, TSEffectTiming) * (1.0 - smoothstep(0.38, 0.46, TSEffectTiming));
            shockRing *= ringActive;

            if (distFromCenter < effectRadiusWorld) {
                float edgeRatio = distFromCenter / max(effectRadiusWorld, 0.0001);

                float shakeEnv = isExpanding ? 1.4 : (isCollapsing ? 1.2 : (1.0 - TSEffectTiming * 0.6));
                float shakeStrength = 0.010 * shakeEnv;
                vec2 shakeOffset = vec2(
                    sin(TSTicks * 3.4) * cos(TSTicks * 1.7),
                    cos(TSTicks * 4.1) * sin(TSTicks * 2.1)
                ) * shakeStrength;

                float distortionAmount = 0.42;
                float ringWave1 = sin(distFromCenter * 52.0 - TSTicks * 2.2) * 0.026 * (1.0 - edgeRatio * 0.4);
                float ringWave2 = sin(distFromCenter * 95.0 - TSTicks * 4.0) * 0.014 * smoothstep(0.2, 0.98, edgeRatio);
                float edgeWarp = smoothstep(0.70, 1.0, edgeRatio) * 0.14;
                float f = 1.0 - distortionAmount * edgeRatio + ringWave1 + ringWave2 - edgeWarp;

                vec2 baseCoord = CenterScreenCoord + (texCoordCorr - centerCoord) * f / sizeCorr + shakeOffset;

                vec2 dirFromCenter = normalize(texCoord - CenterScreenCoord + vec2(0.0001));
                float chromaShift = 0.006 + pow(edgeRatio, 1.5) * 0.024;

                float r = texture(DiffuseSampler, clamp(baseCoord + dirFromCenter * chromaShift, 0.001, 0.999)).r;
                float g = texture(DiffuseSampler, clamp(baseCoord, 0.001, 0.999)).g;
                float b = texture(DiffuseSampler, clamp(baseCoord - dirFromCenter * chromaShift, 0.001, 0.999)).b;
                vec3 rgbNew = vec3(r, g, b);

                vec3 invertedColor = 1.0 - rgbNew;
                invertedColor = clamp((invertedColor - 0.5) * 1.25 + 0.5, 0.0, 1.0);
                invertedColor = mix(invertedColor, vec3(0.82, 0.65, 1.0), 0.25);

                float broadRim = smoothstep(0.62, 0.98, edgeRatio);
                float sharpEdge = smoothstep(0.91, 1.0, edgeRatio);
                vec3 rainbow = animeRainbow(edgeRatio * 2.4 - TSTicks * 0.08);

                invertedColor = mix(invertedColor, rainbow, broadRim * 0.85);
                invertedColor += animeRainbow(distFromCenter * 4.0 - TSTicks * 0.08) * shockRing * 0.45;
                invertedColor = mix(invertedColor, vec3(0.75, 0.95, 1.0), sharpEdge * 0.90);

                fragColor = vec4(invertedColor, 1.0);
            }
            else {
                float outerDist = distFromCenter - effectRadiusWorld;
                float outerBand = exp(-pow(outerDist * 32.0, 2.0)) * ((isExpanding || isCollapsing) ? 1.0 : 0.65);

                vec3 baseOut = (TSEffectTiming < 0.14) ? rgb : applyTimeStopMask(rgb, maskAlpha);

                if (outerBand > 0.01) {
                    vec2 dirFromCenter = normalize(texCoord - CenterScreenCoord + vec2(0.0001));
                    vec2 warpedCoord = clamp(texCoord - dirFromCenter * outerBand * 0.022, 0.001, 0.999);
                    vec3 warpedRgb = texture(DiffuseSampler, warpedCoord).rgb;
                    if (TSEffectTiming >= 0.14) {
                        warpedRgb = applyTimeStopMask(warpedRgb, maskAlpha);
                    }
                    vec3 outerRainbow = animeRainbow(outerDist * 14.0 - TSTicks * 0.10);
                    baseOut = mix(warpedRgb, warpedRgb + outerRainbow * 0.65, outerBand);
                }

                baseOut += animeRainbow(distFromCenter * 4.0 - TSTicks * 0.08) * shockRing * 0.45;
                fragColor = vec4(baseOut, 1.0);
            }
        }
        else {
            fragColor = vec4(applyTimeStopMask(rgb, maskAlpha), 1.0);
        }
    }
    else {
        fragColor = vec4(applyTimeStopMask(rgb, maskAlpha), 1.0);
    }
}
