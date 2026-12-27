#version 150

in vec2 v_localPos;
out vec4 fragColor;

uniform vec2 u_rectSize;
uniform vec4 u_radius;

uniform sampler2D u_blurTexture;
uniform vec2 u_screenResolution; // physical screen resolution for texture sampling

uniform vec4 u_overlayColor;    // #0F0F14 alpha 0.88
uniform vec4 u_borderColor;     // #FFFFFF alpha 0.06
uniform float u_borderWidth;    // 1.0

uniform float u_glassHighlight; // 0.08
uniform vec2 u_cursorPos;       // physical cursor position
uniform vec4 u_cursorGlowColor; // radial magnetic highlight (alpha ~0.04)
uniform float u_cursorGlowRadius;

float roundedBoxSDF(vec2 p, vec2 b, vec4 r) {
    float rad = (p.x < 0.0) ? ((p.y < 0.0) ? r.x : r.w) : ((p.y < 0.0) ? r.y : r.z);
    rad = min(rad, min(b.x, b.y));
    vec2 q = abs(p) - b + rad;
    return min(max(q.x, q.y), 0.0) + length(max(q, 0.0)) - rad;
}

// Pseudo-random noise for dithering against color banding
float ditherNoise(vec2 coord) {
    return fract(sin(dot(coord, vec2(12.9898, 78.233))) * 43758.5453);
}

void main() {
    vec2 halfSize = u_rectSize * 0.5;
    vec2 p = v_localPos - halfSize;
    float d = roundedBoxSDF(p, halfSize - vec2(0.5, 0.5), u_radius);

    float fillAlpha = 1.0 - smoothstep(-0.5, 0.5, d);
    if (fillAlpha <= 0.001) {
        discard;
    }

    // Sample blurred background using screen coordinates
    vec2 screenUv = gl_FragCoord.xy / u_screenResolution;
    vec4 blurredBg = texture(u_blurTexture, screenUv);

    // Blend blurred background with acrylic dark tint
    vec3 mixedRgb = mix(blurredBg.rgb, u_overlayColor.rgb, u_overlayColor.a);

    // Subtle 2% dither noise to eliminate 8-bit color banding
    float noise = (ditherNoise(gl_FragCoord.xy) - 0.5) * 0.02;
    mixedRgb += noise;

    // Top-edge glass highlight (1px white specular line)
    if (u_glassHighlight > 0.001 && v_localPos.y <= 1.5) {
        float hFactor = (1.0 - smoothstep(0.0, 1.5, v_localPos.y)) * u_glassHighlight;
        mixedRgb = mix(mixedRgb, vec3(1.0, 1.0, 1.0), hFactor);
    }

    // Cursor magnetic radial illumination
    if (u_cursorGlowColor.a > 0.001 && u_cursorGlowRadius > 0.0) {
        float dist = distance(gl_FragCoord.xy, u_cursorPos);
        if (dist < u_cursorGlowRadius) {
            float glowFactor = 1.0 - smoothstep(0.0, u_cursorGlowRadius, dist);
            float glowAlpha = u_cursorGlowColor.a * glowFactor;
            mixedRgb = mix(mixedRgb, u_cursorGlowColor.rgb, glowAlpha);
        }
    }

    vec4 finalColor = vec4(mixedRgb, fillAlpha);

    // Inner 1px border stroke
    if (u_borderWidth > 0.0 && u_borderColor.a > 0.001) {
        float bDist = abs(d + u_borderWidth * 0.5) - u_borderWidth * 0.5;
        float bAlpha = 1.0 - smoothstep(-0.5, 0.5, bDist);
        bAlpha = clamp(bAlpha * fillAlpha, 0.0, 1.0);
        finalColor = mix(finalColor, u_borderColor, bAlpha * u_borderColor.a);
    }

    fragColor = finalColor;
}
