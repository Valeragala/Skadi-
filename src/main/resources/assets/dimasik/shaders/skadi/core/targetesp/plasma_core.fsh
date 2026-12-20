#version 330 core

in vec3 v_View;
in vec3 v_Normal;
in vec3 v_Local;
in vec3 v_Ray;
in float v_Seed;
in float v_Appear;

out vec4 FragColor;

uniform sampler2D Tex0;

layout(std140) uniform ShellUniforms {
    mat4 ModelViewMat;
    vec4 ColorA;
    vec4 ColorB;
    vec4 Params;
    vec4 Occluder; // xyz - the target's centre in this space, w - 1 when the target must hide what is behind it
    vec4 Radii;    // xyz - radii of the target's body, in blocks
};
#define Opacity ColorA.a
#define Time ColorB.a
#define Env Params.x
#define Hurt Params.y
#define Dir Params.z

#define STEPS 9

/** Density of the plasma at a point inside one orb; {@code r} is its distance from that orb's centre, 0..1. */
float plasma(vec3 q, float r, float seed) {
    float body = smoothstep(1.04, 0.28, r);
    if (body <= 0.0) return 0.0;
    vec3 s = q * 5.4 + vec3(Time * 0.45, -Time * 0.65, Time * 0.30) + seed * 13.0;
    // A lattice of sines reads as a web of filaments once it is ridged and marched through.
    float web = sin(s.x) * sin(s.y) * sin(s.z);
    float fine = sin(s.x * 2.1 - Time * 1.5) * sin(s.z * 1.9 + Time * 1.1);
    float f = clamp(abs(web) * 0.85 + abs(fine) * 0.30, 0.0, 1.0);
    return body * f * f * (1.0 + Hurt * 0.9);
}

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

    float appear = clamp(v_Appear, 0.0, 1.0);
    if (appear <= 0.004) discard;

    vec3 n = normalize(v_Normal);
    vec3 view = normalize(-v_View);
    // Enter each orb once, through the wall facing the camera.
    if (dot(n, view) <= 0.0) discard;

    vec3 entry = v_Local;
    vec3 dir = -normalize(v_Ray);          // away from the camera, into the orb
    // Igniting from the middle outwards, and pulled back in the same way when the target is let go.
    float front = appear * 1.25;

    float stepLen = 2.0 / float(STEPS);
    float jitter = fract(sin(dot(v_Local.xy, vec2(23.17, 71.31)) + v_Seed) * 3571.0) * stepLen;
    float sum = 0.0;
    float hot = 0.0;
    float depth = 0.0;
    for (int i = 0; i < STEPS; i++) {
        vec3 q = entry + dir * (jitter + stepLen * float(i));
        float r = length(q);
        if (r > 1.06) continue;
        float gate = smoothstep(front + 0.12, front - 0.18, r);
        float d = plasma(q, r, v_Seed) * gate;
        sum += d;
        hot += d * smoothstep(0.80, 0.20, r);
        depth += d * r;
    }
    if (sum <= 0.0005) discard;
    depth /= sum;
    sum *= stepLen * 2.9;

    // Colour by how deep in the orb the light came from, then burn the densest parts out to white.
    vec3 color = mix(ColorB.rgb, ColorA.rgb, clamp(depth, 0.0, 1.0));
    color = mix(color, vec3(1.0), clamp(hot * 0.55, 0.0, 0.72));
    // Flares licking off the rim.
    float rim = pow(1.0 - dot(n, view), 2.4);
    float flare = texture(Tex0, vec2(atan(v_Local.z, v_Local.x) * 0.159 + Time * 0.08 + v_Seed,
                                     v_Local.y * 0.5 + 0.5 - Time * 0.06)).r;
    color += mix(ColorA.rgb, vec3(1.0), 0.45) * rim * flare * 1.25;
    color = mix(color, vec3(1.0, 0.20, 0.20), Hurt * 0.6);
    color *= 1.0 + Hurt * 0.4;

    float a = Opacity * clamp(sum * 1.35 + rim * flare * 0.35, 0.0, 0.78) * clamp(appear * 1.4, 0.0, 1.0);
    if (a <= 0.004) discard;

    FragColor = vec4(color, a);
}
