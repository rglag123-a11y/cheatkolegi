#version 150

in vec2 a_pos;

uniform vec2 u_screenSize;
uniform vec2 u_rectPos;
uniform vec2 u_rectSize;

out vec2 v_localPos;

void main() {
    v_localPos = a_pos * u_rectSize;
    vec2 pixelPos = u_rectPos + v_localPos;
    vec2 ndc = (pixelPos / u_screenSize) * 2.0 - 1.0;
    gl_Position = vec4(ndc.x, -ndc.y, 0.0, 1.0);
}
