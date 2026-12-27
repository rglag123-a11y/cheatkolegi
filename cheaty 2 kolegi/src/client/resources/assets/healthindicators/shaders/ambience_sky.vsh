#version 330
layout(std140) uniform DynamicTransforms {
    mat4 ModelViewMat;
    vec4 ColorModulator;
    vec3 ModelOffset;
    mat4 TextureMat;
};
layout(std140) uniform Projection { mat4 ProjMat; };
in vec3 Position;
in vec2 UV0;
in vec4 Color;
out vec3 skyDirection;
flat out vec4 skySettings;
flat out float skyTime;
void main() {
    // Ignore translation; the scene is anchored to world directions, never to the mouse.
    vec4 clip = ProjMat * vec4(mat3(ModelViewMat) * (Position * 64.0), 1.0);
    gl_Position = clip.xyww;
    skyDirection = Position;
    skySettings = Color;
    skyTime = UV0.x;
}
