#version 150

in vec2 v_localPos;
out vec4 fragColor;

uniform vec2 u_rectSize; // size of original panel
uniform vec4 u_radius;   // corner radii
uniform vec4 u_shadowColor; // shadow color with base alpha (e.g. 0.35)
uniform float u_blur;    // blur radius (e.g. 16.0)

float roundedBoxSDF(vec2 p, vec2 b, vec4 r) {
    float rad = (p.x < 0.0) ? ((p.y < 0.0) ? r.x : r.w) : ((p.y < 0.0) ? r.y : r.z);
    rad = min(rad, min(b.x, b.y));
    vec2 q = abs(p) - b + rad;
    return min(max(q.x, q.y), 0.0) + length(max(q, 0.0)) - rad;
}

void main() {
    // Local pos is relative to the expanded shadow bounding box.
    // The original panel is centered inside this box.
    float margin = u_blur * 1.5;
    vec2 p = v_localPos - margin - (u_rectSize * 0.5);
    float d = roundedBoxSDF(p, u_rectSize * 0.5, u_radius);

    // Soft mathematical exponential falloff for natural ambient shadow
    if (d <= 0.0) {
        // Inner region: for glass panels, keep soft ambient fill or fade towards center
        fragColor = vec4(u_shadowColor.rgb, u_shadowColor.a * 0.5);
    } else {
        float shadowAlpha = exp(-d / (u_blur * 0.42));
        shadowAlpha *= smoothstep(u_blur * 1.5, 0.0, d);
        if (shadowAlpha <= 0.002) {
            discard;
        }
        fragColor = vec4(u_shadowColor.rgb, u_shadowColor.a * shadowAlpha);
    }
}
