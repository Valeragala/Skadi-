#version 330 core

in vec4 v_Tint;
in vec3 v_Shape;
in vec3 v_View;

out vec4 FragColor;

uniform sampler2D Tex0;

layout(std140) uniform GlowUniforms {
    mat4 ModelViewMat;
    vec4 Params;
    vec4 Occluder; // xyz - the target's centre in this space, w - 1 when the target must hide what is behind it
    vec4 Radii;    // xyz - radii of the target's body, in blocks
};
#define Opacity Params.x
#define Glow    Params.y
#define Time    Params.z

#define TAU 6.2831853

/**
 * True when the straight line from the camera to this fragment enters the target's body first. The body is an
 * ellipsoid the size of its hitbox, so a piece of the effect that has swung behind the target can be dropped while
 * walls are still ignored. Normalising the matrix columns recovers the world axes whatever scale or spin it carries.
 */
bool behindTarget(vec3 viewPos) {
    if (Occluder.w < 0.5) return false;
    mat3 mv = mat3(ModelViewMat);
    vec3 centre = vec3(ModelViewMat * vec4(Occluder.xyz, 1.0));
    vec3 ax = normalize(mv[0]);
    vec3 ay = normalize(mv[1]);
    vec3 az = normalize(mv[2]);
    vec3 r = max(Radii.xyz, vec3(1.0e-3));
    vec3 rel = viewPos - centre;
    vec3 f = vec3(dot(rel, ax), dot(rel, ay), dot(rel, az)) / r;
    vec3 c = vec3(dot(-centre, ax), dot(-centre, ay), dot(-centre, az)) / r;
    vec3 d = f - c;
    float a = dot(d, d);
    if (a < 1.0e-8) return false;
    float h = -dot(c, d);
    float k = dot(c, c) - 1.0;
    float disc = h * h - a * k;
    if (disc <= 0.0) return false;
    float t = (h - sqrt(disc)) / a;
    return t > 0.0 && t < 1.0;
}

void main() {
    if (behindTarget(v_View)) discard;

    float along = v_Shape.x;
    float across = v_Shape.y;
    float weight = v_Shape.z;
    if (weight <= 0.0) discard;

    // Light distortion: the bright middle of the shape breathes, so the glow bends instead of sitting flat.
    float warp = 0.075 * sin(along * TAU * 4.0 - Time * 2.4)
               + 0.042 * sin(along * TAU * 2.0 + Time * 1.5);
    float d = min(abs(across + warp), 1.8);

    // Soft glow: a filled core that holds full brightness out to a fifth of the shape before it falls away, wrapped
    // in a wide weak halo. The plateau is what makes a small shard readable instead of a faint smudge.
    float core = 1.0 - smoothstep(0.20, 0.92, d);
    float halo = exp(-d * d * 2.2);
    float dust = texture(Tex0, vec2(along * 2.0 + Time * 0.05, 0.5 + across * 0.45)).r;

    float intensity = (core * 1.05 + halo * 0.40 + core * dust * 0.22) * weight * Glow;
    if (intensity <= 0.002) discard;

    // The colour itself is the gradient the geometry handed over; the core only whitens towards the centre line.
    vec3 color = mix(v_Tint.rgb, vec3(1.0), clamp(core * 0.45 * Glow, 0.0, 0.65));
    // A hint of dispersion out at the soft edge, where the light bends away from the core.
    color = mix(color, color.gbr, halo * (1.0 - core) * 0.14);

    float a = v_Tint.a * Opacity * min(intensity, 1.0);
    // The outer halo has to stay faint, or the swarm starts washing the model out.
    a *= 0.34 + 0.66 * core;
    if (a <= 0.003) discard;

    FragColor = vec4(color, min(a, 1.0));
}
