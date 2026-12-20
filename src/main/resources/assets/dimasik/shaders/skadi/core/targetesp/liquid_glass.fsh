#version 330 core

in vec3 v_View;
in vec3 v_Normal;
in vec3 v_Local;
in float v_Seed;
in float v_Appear;

out vec4 FragColor;

/** A copy of the frame as it stood before this pass, read as a camera-space environment. */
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

/**
 * Projects a direction onto the frame copy, the same cube unwrap the torus shader uses. It turns the captured frame
 * into an environment the drop can refract and reflect, which is what makes the glass show the world rather than a
 * flat tint.
 */
vec2 cubeUv(vec3 dir) {
    vec3 d = normalize(dir);
    vec3 a = abs(d);
    float maxAxis;
    float uc;
    float vc;
    if (a.x >= a.y && a.x >= a.z) {
        maxAxis = a.x;
        uc = d.x > 0.0 ? -d.z : d.z;
        vc = d.y;
    } else if (a.y >= a.x && a.y >= a.z) {
        maxAxis = a.y;
        uc = d.x;
        vc = d.y > 0.0 ? -d.z : d.z;
    } else {
        maxAxis = a.z;
        uc = d.z > 0.0 ? d.x : -d.x;
        vc = d.y;
    }
    return 0.5 * (vec2(uc, vc) / max(maxAxis, 1.0e-4) + 1.0);
}

float ripples(vec3 p, float seed) {
    return sin(p.x * 3.1 + Time * 1.9 + seed * 17.0) * sin(p.y * 2.7 - Time * 1.4) * sin(p.z * 3.4 + Time * 1.2)
         + 0.55 * sin(p.y * 6.2 + Time * 2.6) * sin(p.x * 5.8 - Time * 2.1 + seed * 9.0);
}

float hash13(vec3 p) {
    return fract(sin(dot(p, vec3(127.1, 311.7, 74.7))) * 43758.5453);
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
    // Only the near wall of each drop is kept, so the glass is one clean layer and needs no sorting.
    float facing = dot(n, view);
    if (facing <= 0.0) discard;

    // Gathering: the drop fills from its underside up. Leaving: it boils away in flecks.
    float height = v_Local.y * 0.5 + 0.5;
    float grain = hash13(floor(v_Local * 7.0 + v_Seed * 31.0));
    if (Dir > 0.0) {
        if (height > appear * 1.30 - 0.14 + grain * 0.12) discard;
    } else if (grain > appear * 1.15) {
        discard;
    }

    // Surface detail: the gradient of a travelling ripple field bends the normal, which is the whole look of liquid.
    vec3 q = v_Local * 3.2 + v_Seed * 4.0;
    float h = ripples(q, v_Seed);
    float e = 0.085;
    vec3 grad = vec3(ripples(q + vec3(e, 0.0, 0.0), v_Seed) - h,
                     ripples(q + vec3(0.0, e, 0.0), v_Seed) - h,
                     ripples(q + vec3(0.0, 0.0, e), v_Seed) - h) / e;
    grad -= n * dot(grad, n);                     // keep it in the tangent plane
    vec3 wet = normalize(n - grad * 0.080);

    // Refraction through the drop, with the three channels pulled apart a little for dispersion.
    vec3 incident = -view;
    vec3 rr = refract(incident, wet, 0.80);
    vec3 rg = refract(incident, wet, 0.775);
    vec3 rb = refract(incident, wet, 0.75);
    vec3 through;
    through.r = texture(Tex0, cubeUv(length(rr) > 0.0 ? rr : incident)).r;
    through.g = texture(Tex0, cubeUv(length(rg) > 0.0 ? rg : incident)).g;
    through.b = texture(Tex0, cubeUv(length(rb) > 0.0 ? rb : incident)).b;

    // Reflection on top of it, strongest at the rim: that is what reads as a hard, wet surface.
    vec3 mirror = texture(Tex0, cubeUv(reflect(incident, wet))).rgb;
    float fresnel = pow(1.0 - facing, 3.0);

    vec3 tint = mix(ColorA.rgb, ColorB.rgb, 0.5 + 0.5 * wet.y);
    vec3 color = mix(through, mirror, clamp(0.12 + fresnel * 0.80, 0.0, 1.0));
    color *= mix(vec3(1.0), tint * 1.25, 0.32);
    color += tint * fresnel * 1.05;

    // Wet highlight.
    vec3 key = normalize(vec3(0.42, 0.86, 0.52));
    color += vec3(1.0) * pow(max(dot(wet, normalize(key + view)), 0.0), 90.0) * 1.25;

    color = mix(color, vec3(1.0, 0.20, 0.20), Hurt * 0.55);

    float a = Opacity * clamp(appear * 1.4, 0.0, 1.0) * (0.52 + fresnel * 0.46 + Hurt * 0.12);
    if (a <= 0.004) discard;

    FragColor = vec4(color, clamp(a, 0.0, 1.0));
}
