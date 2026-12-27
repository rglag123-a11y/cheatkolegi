#version 150

in vec2 v_uv;
out vec4 fragColor;

uniform sampler2D u_texture;
uniform vec2 u_halfpixel;
uniform float u_offset;

void main() {
    vec2 d = u_halfpixel * u_offset;

    vec4 sum = vec4(0.0);
    sum += texture(u_texture, v_uv + vec2(-d.x * 2.0, 0.0));
    sum += texture(u_texture, v_uv + vec2(-d.x, d.y)) * 2.0;
    sum += texture(u_texture, v_uv + vec2(0.0, d.y * 2.0));
    sum += texture(u_texture, v_uv + vec2(d.x, d.y)) * 2.0;
    sum += texture(u_texture, v_uv + vec2(d.x * 2.0, 0.0));
    sum += texture(u_texture, v_uv + vec2(d.x, -d.y)) * 2.0;
    sum += texture(u_texture, v_uv + vec2(0.0, -d.y * 2.0));
    sum += texture(u_texture, v_uv + vec2(-d.x, -d.y)) * 2.0;

    fragColor = sum / 12.0;
}
