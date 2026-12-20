#version 330 core

layout(location = 0) in vec3 Position;
layout(location = 1) in vec3 Normal;

out vec3 v_View;
out vec3 v_Normal;
out vec3 v_Local;

layout(std140) uniform Projection { mat4 ProjMat; };

layout(std140) uniform MercuryUniforms {
    mat4 ModelViewMat;
    vec4 ColorA;   // rgb - first theme colour, a - opacity
    vec4 ColorB;   // rgb - second theme colour, a - time in seconds
    vec4 Params;   // x - presence 0..1, y - hurt 0..1, z - glow, w - preview
    vec4 Occluder; // xyz - the target's centre in this space, w - 1 when the target must hide what is behind it
    vec4 Radii;    // xyz - radii of the target's body, in blocks
};
#define Time ColorB.a

void main() {
    // The skin of the drop never settles: a ripple travels over it, which is what sells it as liquid rather than glass.
    float ripple = 0.010 * sin(Position.y * 34.0 + Time * 5.4)
                 + 0.007 * sin(Position.x * 27.0 - Time * 4.1)
                 + 0.005 * sin(Position.z * 31.0 + Time * 6.3);
    vec3 p = Position + Normal * ripple * 0.17;

    v_Local = Position;
    v_View = vec3(ModelViewMat * vec4(p, 1.0));
    // The matrix carries only the camera rotation and the body's position, so the rotation part is enough for normals.
    v_Normal = mat3(ModelViewMat) * Normal;
    gl_Position = ProjMat * vec4(v_View, 1.0);
}
