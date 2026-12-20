#version 330 core

in vec3 v_View;
in vec3 v_Normal;
in vec3 v_Local;

out vec4 FragColor;

uniform sampler2D Tex0;

layout(std140) uniform MercuryUniforms {
    mat4 ModelViewMat;
    vec4 ColorA;
    vec4 ColorB;
    vec4 Params;
    vec4 Occluder; // xyz - the target's centre in this space, w - 1 when the target must hide what is behind it
    vec4 Radii;    // xyz - radii of the target's body, in blocks
};
#define Opacity ColorA.a
#define Time ColorB.a
#define Appear Params.x
#define Hurt Params.y
#define Dir Params.z

float bell(float x, float width) {
    float k = x / width;
    return exp(-k * k);
}

/**
 * A procedural studio: bright softbox overhead, a dark floor, a horizon line where they meet and a slow swirl of
 * streaks. Reflecting this off the drop is what makes it read as polished chrome without an environment map.
 */
vec3 studio(vec3 r) {
    float h = clamp(r.y, -1.0, 1.0);
    vec3 ground = mix(vec3(0.03, 0.03, 0.06), vec3(0.26, 0.25, 0.38), smoothstep(-1.0, -0.02, h));
    vec3 sky = mix(vec3(0.58, 0.60, 0.78), vec3(1.0), smoothstep(0.04, 0.82, h));
    vec3 c = mix(ground, sky, smoothstep(-0.05, 0.12, h));
    // Two light strips, the main one above and a weak fill below.
    c += vec3(1.0) * (bell(h - 0.60, 0.13) * 1.15 + bell(h + 0.32, 0.17) * 0.45);
    // Streaks drifting round the drop, so the reflection itself is in motion.
    float swirl = 0.5 + 0.5 * sin(atan(r.z, r.x) * 3.0 + h * 4.0 + Time * 1.25);
    return c + swirl * 0.10;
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

    vec3 n = normalize(v_Normal);
    vec3 view = Params.w > 0.5 ? vec3(0,0,1) : normalize(-v_View);
    // Only the surface turned towards the camera is kept: one layer per drop, so the blend never needs sorting.
    float facing = dot(n, view);
    if (facing <= 0.0) discard;

    float fresnel = pow(1.0 - facing, 3.0);
    vec3 refl = reflect(-view, n);
    vec3 color = studio(refl) * 0.76;

    // Theme tint: the metal is cold where it faces away and takes the second colour towards its belly.
    vec3 tint = mix(ColorA.rgb, ColorB.rgb, 0.5 + 0.5 * n.y);
    color *= mix(vec3(1.0), tint * 1.35, 0.42);
    vec3 film = 0.5 + 0.5 * cos(8.0 * facing + 1.6 * refl.y + Time * 0.7 + vec3(0,2,4));
    color += Params.z * (mix(tint, film, 0.43) * (0.95 * fresnel + 0.55 * bell(facing - 0.38, 0.13))
        + vec3(0.64,0.88,1.0) * bell(refl.x + 0.36 * refl.y - 0.52, 0.065));

    // Two sharp speculars give the drop the hard glints the reference has.
    vec3 keyLight = normalize(vec3(0.45, 0.85, 0.55));
    vec3 fillLight = normalize(vec3(-0.62, 0.22, 0.72));
    color += vec3(1.0) * pow(max(dot(n, normalize(keyLight + view)), 0.0), 150.0) * 1.9;
    color += tint * pow(max(dot(n, normalize(fillLight + view)), 0.0), 36.0) * 0.55;

    float sheen = texture(Tex0, refl.xy * 0.5 + 0.5 + vec2(Time * 0.02, -Time * 0.015)).r;
    color += vec3(1.0) * sheen * fresnel * 0.45;

    color = mix(color, vec3(1.0, 0.18, 0.18), Hurt * 0.65);
    color *= 1.0 + Hurt * 0.25;

    float a = Opacity * clamp(Appear * 1.5, 0.0, 1.0) * (0.96 + fresnel * 0.04);
    if (a <= 0.004) discard;

    FragColor = vec4(color, clamp(a, 0.0, 1.0));
}
