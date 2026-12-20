#version 330 core

layout(location = 0) in vec3 Position;   // already placed in the swarm, in blocks
layout(location = 1) in vec3 Local;      // unit direction on this body
layout(location = 2) in vec3 Info;       // x - body seed, y - body's appear 0..1, z - body radius

out vec3 v_View;
out vec3 v_Normal;
out vec3 v_Local;
out float v_Seed;
out float v_Appear;

layout(std140) uniform Projection { mat4 ProjMat; };

layout(std140) uniform ShellUniforms {
    mat4 ModelViewMat;
    vec4 ColorA;   // rgb - first theme colour, a - opacity
    vec4 ColorB;   // rgb - second theme colour, a - time in seconds
    vec4 Params;   // x - presence 0..1, y - hurt 0..1, z - +1 gathering / -1 leaving, w - per-shell channel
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

    // Each drop is a body of liquid: slow swells travel over it, out of phase with its neighbours. Whole multiples of
    // the longitude keep them continuous round the seam.
    float swell = 0.090 * sin(Local.y * 3.4 + Time * 1.6 + seed * 24.0)
                + 0.060 * sin(lon * 3.0 - Time * 1.25 + seed * 11.0)
                + 0.040 * sin(lon * 2.0 + Local.y * 6.0 + Time * 2.2);
    // Leaving: the drop stretches as it is flung away.
    float stretch = Dir > 0.0 ? 1.0 : 1.0 + (1.0 - Env) * 0.35;

    vec3 p = Position + Local * (swell + Hurt * 0.06) * radius;
    p.y += Local.y * (stretch - 1.0) * radius;

    v_Local = Local;
    v_Seed = seed;
    v_Appear = Info.y;
    v_View = vec3(ModelViewMat * vec4(p, 1.0));
    // The matrix carries only the camera rotation and the target's position, so its rotation part is enough: a body is
    // an unrotated sphere, which makes its own space the batch's space scaled and shifted.
    v_Normal = mat3(ModelViewMat) * Local;
    gl_Position = ProjMat * vec4(v_View, 1.0);
}
