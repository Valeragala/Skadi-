#version 330 core

layout(location = 0) in vec3 Position;
layout(location = 1) in vec3 Local;
layout(location = 2) in vec3 Info;       // x - body seed, y - body's appear 0..1, z - body radius

out vec3 v_View;
out vec3 v_Normal;
out vec3 v_Local;
out vec3 v_Ray;
out float v_Seed;
out float v_Appear;

layout(std140) uniform Projection { mat4 ProjMat; };

layout(std140) uniform ShellUniforms {
    mat4 ModelViewMat;
    vec4 ColorA;
    vec4 ColorB;
    vec4 Params;
    vec4 Occluder; // xyz - the target's centre in this space, w - 1 when the target must hide what is behind it
    vec4 Radii;    // xyz - radii of the target's body, in blocks
};
#define Time ColorB.a
#define Env Params.x
#define Hurt Params.y
#define Dir Params.z

void main() {
    float seed = Info.x;
    float radius = Info.z;
    float lon = atan(Local.z, Local.x);

    // The skin of the orb churns; the plasma inside it is marched in the fragment shader.
    float churn = 0.085 * sin(Local.y * 4.2 - Time * 2.5 + seed * 19.0)
                + 0.060 * sin(lon * 4.0 + Time * 2.1 + seed * 7.0);
    // Leaving: the orb puffs out as it thins.
    float blow = Dir > 0.0 ? 1.0 : 1.0 + (1.0 - Env) * 0.40;

    vec3 p = Position + Local * (churn + Hurt * 0.12) * radius;
    p += Local * (blow - 1.0) * radius;

    v_Local = Local;
    v_Seed = seed;
    v_Appear = Info.y;
    v_View = vec3(ModelViewMat * vec4(p, 1.0));
    v_Normal = mat3(ModelViewMat) * Local;
    // The ray back to the camera in the batch's space. A body is an unrotated, uniformly scaled sphere, so that is
    // already the body's own space and the marching needs no further transform.
    v_Ray = inverse(mat3(ModelViewMat)) * (-v_View);
    gl_Position = ProjMat * vec4(v_View, 1.0);
}
