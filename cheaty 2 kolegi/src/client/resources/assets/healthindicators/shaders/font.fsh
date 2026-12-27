#version 150

in vec2 v_uv;
out vec4 fragColor;

uniform sampler2D u_texture;
uniform vec4 u_color;

void main() {
    float a = texture(u_texture, v_uv).a;
    if (a <= 0.005) {
        discard;
    }
    fragColor = vec4(u_color.rgb, u_color.a * a);
}
