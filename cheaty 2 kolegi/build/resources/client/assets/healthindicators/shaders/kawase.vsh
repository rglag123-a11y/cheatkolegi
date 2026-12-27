#version 150

in vec2 a_pos;
out vec2 v_uv;

void main() {
    v_uv = a_pos;
    // Map [0, 1] to NDC [-1, 1]
    gl_Position = vec4(a_pos.x * 2.0 - 1.0, a_pos.y * 2.0 - 1.0, 0.0, 1.0);
}
