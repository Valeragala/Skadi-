#version 330 core

layout(location = 0) in vec3 Position;
layout(location = 1) in vec4 Tint;
layout(location = 2) in vec3 Shape;   // x - along the figure, y - across it (-1..1), z - glow weight

out vec4 v_Tint;
out vec3 v_Shape;
out vec3 v_View;

layout(std140) uniform Projection { mat4 ProjMat; };

layout(std140) uniform GlowUniforms {
    mat4 ModelViewMat;
    vec4 Params;   // x - opacity, y - glow strength, z - time in seconds, w - unused
    vec4 Occluder; // xyz - the target's centre in this space, w - 1 when the target must hide what is behind it
    vec4 Radii;    // xyz - radii of the target's body, in blocks
};

void main() {
    v_Tint = Tint;
    v_Shape = Shape;
    v_View = vec3(ModelViewMat * vec4(Position, 1.0));
    gl_Position = ProjMat * vec4(v_View, 1.0);
}
