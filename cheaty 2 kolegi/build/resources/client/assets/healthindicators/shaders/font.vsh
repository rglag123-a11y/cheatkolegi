#version 150

in vec2 a_pos;
in vec2 a_uv;
uniform vec2 u_screenSize;

out vec2 v_uv;

void main() {
    v_uv = a_uv;
    vec2 ndc = (a_pos / u_screenSize) * 2.0 - 1.0;
    gl_Position = vec4(ndc.x, -ndc.y, 0.0, 1.0);
}
