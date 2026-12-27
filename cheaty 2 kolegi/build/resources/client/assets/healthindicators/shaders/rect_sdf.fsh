#version 150

in vec2 v_localPos;
out vec4 fragColor;

uniform vec2 u_rectSize;
uniform vec4 u_radius; // x: top-left, y: top-right, z: bottom-right, w: bottom-left
uniform vec4 u_color1;
uniform vec4 u_color2;
uniform int u_gradientMode; // 0: solid, 1: vertical, 2: 135-deg, 3: horizontal
uniform float u_gradientOffset;

uniform vec4 u_borderColor;
uniform float u_borderWidth;

uniform vec2 u_cursorPos; // screen space cursor position
uniform vec4 u_cursorGlowColor; // radial magnetic highlight
uniform float u_cursorGlowRadius;

uniform float u_glassHighlight; // top edge glass sheen alpha

float roundedBoxSDF(vec2 p, vec2 b, vec4 r) {
    float rad = (p.x < 0.0) ? ((p.y < 0.0) ? r.x : r.w) : ((p.y < 0.0) ? r.y : r.z);
    rad = min(rad, min(b.x, b.y));
    vec2 q = abs(p) - b + rad;
    return min(max(q.x, q.y), 0.0) + length(max(q, 0.0)) - rad;
}

void main() {
    vec2 halfSize = u_rectSize * 0.5;
    vec2 p = v_localPos - halfSize;
    float d = roundedBoxSDF(p, halfSize - vec2(0.5, 0.5), u_radius);

    // 1px smoothstep anti-aliasing
    float fillAlpha = 1.0 - smoothstep(-0.5, 0.5, d);
    if (fillAlpha <= 0.001) {
        discard;
    }

    // Gradient calculation
    vec4 baseColor = u_color1;
    if (u_gradientMode == 1) {
        float t = clamp(v_localPos.y / u_rectSize.y, 0.0, 1.0);
        baseColor = mix(u_color1, u_color2, t);
    } else if (u_gradientMode == 2) {
        // 135 degree diagonal gradient (top-left to bottom-right)
        float t = (v_localPos.x + v_localPos.y) / (u_rectSize.x + u_rectSize.y);
        t = clamp(t + u_gradientOffset, 0.0, 1.0);
        baseColor = mix(u_color1, u_color2, t);
    } else if (u_gradientMode == 3) {
        float t = clamp(v_localPos.x / u_rectSize.x, 0.0, 1.0);
        baseColor = mix(u_color1, u_color2, t);
    }

    vec4 finalColor = vec4(baseColor.rgb, baseColor.a * fillAlpha);

    // Magnetic radial cursor glow
    if (u_cursorGlowColor.a > 0.001 && u_cursorGlowRadius > 0.0) {
        float dist = distance(gl_FragCoord.xy, u_cursorPos);
        if (dist < u_cursorGlowRadius) {
            float glowFactor = 1.0 - smoothstep(0.0, u_cursorGlowRadius, dist);
            float glowAlpha = u_cursorGlowColor.a * glowFactor * fillAlpha;
            finalColor.rgb = mix(finalColor.rgb, u_cursorGlowColor.rgb, glowAlpha);
        }
    }

    // Top-edge glass highlight (1px white specular line)
    if (u_glassHighlight > 0.001 && v_localPos.y <= 1.5) {
        float hFactor = (1.0 - smoothstep(0.0, 1.5, v_localPos.y)) * u_glassHighlight * fillAlpha;
        finalColor.rgb = mix(finalColor.rgb, vec3(1.0, 1.0, 1.0), hFactor);
    }

    // Inner border stroke
    if (u_borderWidth > 0.0 && u_borderColor.a > 0.001) {
        float bDist = abs(d + u_borderWidth * 0.5) - u_borderWidth * 0.5;
        float bAlpha = 1.0 - smoothstep(-0.5, 0.5, bDist);
        bAlpha = clamp(bAlpha * fillAlpha, 0.0, 1.0);
        finalColor = mix(finalColor, u_borderColor, bAlpha * u_borderColor.a);
    }

    fragColor = finalColor;
}
