#version 330 core

layout(location = 0) in vec3 Position;
layout(location = 1) in vec3 Normal;

out vec3 v_View;
out vec3 v_Normal;
out vec3 v_Local;

layout(std140) uniform Projection { mat4 ProjMat; };

layout(std140) uniform NebulaUniforms {
    mat4 ModelViewMat;
    vec4 ColorA;   // rgb - first theme colour, a - opacity
    vec4 ColorB;   // rgb - second theme colour, a - time in seconds
    vec4 Params;   // x - appear 0..1, y - hurt 0..1, z - +1 materialising / -1 dissolving, w - shell seed
    vec4 Occluder; // xyz - the target's centre in this space, w - 1 when the target must hide what is behind it
    vec4 Radii;    // xyz - radii of the target's body, in blocks
};
#define Time ColorB.a
#define Appear Params.x
#define Hurt Params.y

void main() {
    // Unit-sphere direction of this vertex: a seam-free, scale independent domain for the noise.
    v_Local = normalize(Position);

    // The field billows: the surface the filaments are painted on swells and sags, so the clouds churn in depth as well
    // as drifting sideways. Multiples of the longitude keep it continuous round the seam.
    float lon = atan(v_Local.z, v_Local.x);
    float billow = 0.085 * sin(v_Local.y * 4.1 + Time * 2.0)
                 + 0.065 * sin(lon * 3.0 - Time * 1.7)
                 + 0.045 * sin(lon * 2.0 + v_Local.y * 5.0 + Time * 2.9);
    float swell = 1.0 + billow + Hurt * 0.10 + (1.0 - clamp(Appear, 0.0, 1.0)) * 0.12;
    vec3 p = Position * swell;

    v_View = vec3(ModelViewMat * vec4(p, 1.0));
    // The shell is an ellipsoid, so normals need the inverse transpose.
    v_Normal = mat3(transpose(inverse(ModelViewMat))) * Normal;
    gl_Position = ProjMat * vec4(v_View, 1.0);
}
