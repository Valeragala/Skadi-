#version 330 core

layout(location = 0) in vec3 Position;
layout(location = 1) in vec3 Normal;
layout(location = 2) in vec3 Facet;   // unit direction of the facet's centroid
layout(location = 3) in vec3 Bary;    // which corner of the facet this vertex is

out vec3 v_View;
out vec3 v_Normal;
out vec3 v_Bary;
out float v_Pop;
out float v_Seed;

layout(std140) uniform Projection { mat4 ProjMat; };

layout(std140) uniform PrismUniforms {
    mat4 ModelViewMat;
    vec4 ColorA;   // rgb - first theme colour, a - opacity
    vec4 ColorB;   // rgb - second theme colour, a - time in seconds
    vec4 Params;   // x - presence 0..1, y - hurt 0..1, z - +1 assembling / -1 breaking up, w - unused
    vec4 Occluder; // xyz - the target's centre in this space, w - 1 when the target must hide what is behind it
    vec4 Radii;    // xyz - radii of the target's body, in blocks
};
#define Time ColorB.a
#define Appear Params.x
#define Hurt Params.y
#define Dir Params.z

float facetHash(vec3 p) {
    return fract(sin(dot(p, vec3(12.9898, 78.233, 37.719))) * 43758.5453);
}

vec3 spin(vec3 p, vec3 axis, float angle) {
    float c = cos(angle);
    float s = sin(angle);
    return p * c + cross(axis, p) * s + axis * dot(axis, p) * (1.0 - c);
}

void main() {
    float seed = facetHash(Facet);
    v_Seed = seed;

    // The shell knits itself bottom-first and comes apart top-first, so the two animations are not each other's reverse.
    float order = Dir > 0.0 ? (0.5 - Facet.y * 0.5) : (0.5 + Facet.y * 0.5);
    float delay = order * 0.50 + seed * 0.20;
    float local = clamp((Appear - delay) / 0.42, 0.0, 1.0);
    v_Pop = local;

    // Back-out: the facet overshoots the shell slightly before it locks in.
    float c1 = 1.70158;
    float c3 = c1 + 1.0;
    float u = local - 1.0;
    float pop = 1.0 + c3 * u * u * u + c1 * u * u;

    // While it is held the cage breathes and a slow ripple runs up it.
    float breathe = 1.0 + 0.035 * sin(Time * 1.9 + seed * 6.2831)
                        + 0.055 * sin(Facet.y * 5.0 - Time * 2.3)
                        + Hurt * 0.14;
    vec3 rest = Position * breathe;

    // Out of place the shard sits further from the body, collapsed onto its own centre and spinning.
    vec3 away = Facet * (1.0 + (1.0 - local) * 1.35);
    vec3 axis = normalize(Facet + vec3(0.21, 0.37, 0.11));
    vec3 offset = spin(rest - Facet, axis, (1.0 - local) * 5.4 * (0.4 + seed));
    vec3 p = away + offset * pop;

    v_Bary = Bary;
    v_View = vec3(ModelViewMat * vec4(p, 1.0));
    // The shell is an ellipsoid, so the normals need the inverse transpose.
    v_Normal = mat3(transpose(inverse(ModelViewMat))) * Normal;
    gl_Position = ProjMat * vec4(v_View, 1.0);
}
