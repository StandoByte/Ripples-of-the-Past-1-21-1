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

vec3 rgb2hsv(vec3 c) {
    vec4 K = vec4(0.0, -1.0 / 3.0, 2.0 / 3.0, -1.0);
    vec4 p = mix(vec4(c.bg, K.wz), vec4(c.gb, K.xy), step(c.b, c.g));
    vec4 q = mix(vec4(p.xyw, c.r), vec4(c.r, p.yzx), step(p.x, c.r));
    float d = q.x - min(q.w, q.y);
    float e = 1.0e-10;
    return vec3(abs(q.z + (q.w - q.y) / (6.0 * d + e)), d / (q.x + e), q.x);
}

vec3 hsv2rgb(vec3 c) {
    vec4 K = vec4(1.0, 2.0 / 3.0, 1.0 / 3.0, 3.0);
    vec3 p = abs(fract(c.xxx + K.xyz) * 6.0 - K.www);
    return c.z * mix(K.xxx, clamp(p - K.xxx, 0.0, 1.0), c.y);
}

vec3 uniformJojoWaveColor(vec3 rgb) {
    vec3 hsv = rgb2hsv(rgb);
    float detail = fract(hsv.z * 3.0);
    hsv.z = mix(0.28, 0.62, smoothstep(0.0, 1.0, hsv.z)) + (detail - 0.5) * 0.08;
    hsv.x = fract(hsv.x + 0.52);
    hsv.y = clamp(hsv.y * 1.3 + 0.35, 0.35, 0.95);
    vec3 col = hsv2rgb(hsv);
    col = clamp((col - 0.5) * 1.25 + 0.5, 0.0, 1.0);
    return col;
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

            float effectRadiusWorld;
            bool isExpanding = false;
            bool isCollapsing = false;

            if (TSEffectTiming < 0.28) {
                float p = TSEffectTiming / 0.28;
                effectRadiusWorld = maxRadius * (1.0 - pow(1.0 - p, 2.0));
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

            float expandFlash = exp(-pow((TSEffectTiming - 0.28) * 22.0, 2.0)) * 0.55;
            float collapseFlash = exp(-pow((TSEffectTiming - 0.78) * 25.0, 2.0)) * 0.45;
            float flashIntensity = expandFlash + collapseFlash;

            float ringProgress = clamp((TSEffectTiming - 0.04) / 0.48, 0.0, 1.0);
            float shockRingRadius = screenCornerDist * 1.45 * (1.0 - pow(1.0 - ringProgress, 1.6));
            float ringThickness = 0.022;
            float shockRing = exp(-pow((distFromCenter - shockRingRadius) / ringThickness, 2.0));
            float ringActive = step(0.04, TSEffectTiming) * (1.0 - smoothstep(0.45, 0.54, TSEffectTiming));
            shockRing *= ringActive;

            if (distFromCenter < effectRadiusWorld) {
                float edgeRatio = distFromCenter / max(effectRadiusWorld, 0.0001);

                float shakeEnv = isExpanding ? 1.5 : (isCollapsing ? 1.3 : (1.0 - TSEffectTiming * 0.6));
                float shakeStrength = 0.014 * shakeEnv;
                vec2 shakeOffset = vec2(
                    sin(TSTicks * 3.4) * cos(TSTicks * 1.7),
                    cos(TSTicks * 4.1) * sin(TSTicks * 2.1)
                ) * shakeStrength;

                float distortionAmount = 0.52;
                float ringWave1 = sin(distFromCenter * 48.0 - TSTicks * 2.2) * 0.032 * (1.0 - edgeRatio * 0.5);
                float ringWave2 = sin(distFromCenter * 95.0 - TSTicks * 4.0) * 0.015 * smoothstep(0.2, 0.98, edgeRatio);
                float edgeWarp = smoothstep(0.75, 1.0, edgeRatio) * 0.16;
                float f = 1.0 - distortionAmount * edgeRatio + ringWave1 + ringWave2 - edgeWarp;

                vec2 baseCoord = CenterScreenCoord + (texCoordCorr - centerCoord) * f / sizeCorr + shakeOffset;

                vec2 dirFromCenter = normalize(texCoord - CenterScreenCoord + vec2(0.0001));
                float chromaShift = 0.008 + pow(edgeRatio, 1.6) * 0.028;

                float r = texture(DiffuseSampler, clamp(baseCoord + dirFromCenter * chromaShift, 0.001, 0.999)).r;
                float g = texture(DiffuseSampler, clamp(baseCoord, 0.001, 0.999)).g;
                float b = texture(DiffuseSampler, clamp(baseCoord - dirFromCenter * chromaShift, 0.001, 0.999)).b;
                vec3 rgbNew = vec3(r, g, b);

                vec3 invertedColor = uniformJojoWaveColor(rgbNew);

                float broadRim = smoothstep(0.68, 0.99, edgeRatio);
                float sharpEdge = smoothstep(0.92, 1.0, edgeRatio);
                vec3 rainbow = animeRainbow(edgeRatio * 3.0 - TSTicks * 0.08);

                invertedColor = mix(invertedColor, rainbow, broadRim * 0.65);
                invertedColor += animeRainbow(distFromCenter * 4.0 - TSTicks * 0.08) * shockRing * 0.55;
                invertedColor = mix(invertedColor, vec3(0.75, 0.95, 1.0), sharpEdge * 0.85);
                invertedColor += vec3(0.85, 0.95, 1.0) * flashIntensity;

                fragColor = vec4(invertedColor, 1.0);
            }
            else {
                float outerDist = distFromCenter - effectRadiusWorld;
                float outerBand = exp(-pow(outerDist * 28.0, 2.0)) * ((isExpanding || isCollapsing) ? 1.0 : 0.35);

                vec3 baseOut = (TSEffectTiming < 0.28) ? rgb : applyTimeStopMask(rgb, maskAlpha);

                if (outerBand > 0.01) {
                    vec2 dirFromCenter = normalize(texCoord - CenterScreenCoord + vec2(0.0001));
                    vec2 warpedCoord = clamp(texCoord - dirFromCenter * outerBand * 0.025, 0.001, 0.999);
                    vec3 warpedRgb = texture(DiffuseSampler, warpedCoord).rgb;
                    if (TSEffectTiming >= 0.28) {
                        warpedRgb = applyTimeStopMask(warpedRgb, maskAlpha);
                    }
                    vec3 outerRainbow = animeRainbow(outerDist * 12.0 - TSTicks * 0.10);
                    baseOut = mix(warpedRgb, warpedRgb + outerRainbow * 0.55, outerBand);
                }

                baseOut += animeRainbow(distFromCenter * 4.0 - TSTicks * 0.08) * shockRing * 0.55;
                baseOut += vec3(0.85, 0.95, 1.0) * flashIntensity;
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
