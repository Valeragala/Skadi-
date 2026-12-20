#version 330 core

in vec3 v_View;
in vec3 v_Normal;
in vec3 v_Bary;
in float v_Pop;
in float v_Seed;

out vec4 FragColor;

uniform sampler2D Tex0;

layout(std140) uniform PrismUniforms {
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

    if (v_Pop <= 0.002) discard;

    vec3 n = normalize(v_Normal);
    vec3 view = normalize(-v_View);
    float facing = abs(dot(n, view));
    float rim = 1.0 - facing;
    float fresnel = rim * rim * rim;

    // Thin-film interference: the band the facet shows depends on the angle, so the cage shifts colour as you move.
    float phase = rim * 2.4 + Time * 0.20 + v_Seed * 1.3;
    float wave = sin(phase * 6.2831);
    vec3 film = mix(ColorA.rgb, ColorB.rgb, 0.5 + 0.5 * wave);
    film = mix(film, vec3(1.0), 0.18 + 0.22 * max(0.0, sin(phase * 6.2831 + 2.1)));

    // Every facet catches the light on its own beat.
    float glint = 0.5 + 0.5 * sin(v_Seed * 23.0 - Time * 2.1);
    // Glowing edges: the barycentric corner tells us how close this fragment is to one of the facet's three sides.
    float edge = min(min(v_Bary.x, v_Bary.y), v_Bary.z);
    float line = 1.0 - smoothstep(0.0, 0.085, edge);
    float sparkle = texture(Tex0, v_Bary.xy * 0.85 + vec2(Time * 0.05, v_Seed)).r;

    vec3 color = film * (0.20 + fresnel * 0.95 + glint * 0.22);
    color += mix(film, vec3(1.0), 0.72) * line * (1.05 + glint * 0.55);
    color += vec3(1.0) * sparkle * line * 0.30;
    // The shard flashes white the moment it locks into the shell.
    float lock = exp(-((v_Pop - 0.82) / 0.13) * ((v_Pop - 0.82) / 0.13)) * (1.0 - Appear * 0.35);
    color += vec3(1.0) * lock * 0.55;

    color = mix(color, vec3(1.0, 0.18, 0.18), Hurt * 0.7);
    color *= 1.0 + Hurt * 0.4;

    float a = Opacity * v_Pop * (0.05 + fresnel * 0.40 + line * 0.72 + glint * 0.05 + lock * 0.5);
    a *= 1.0 + Hurt * 0.4;
    if (a <= 0.004) discard;

    FragColor = vec4(color, clamp(a, 0.0, 1.0));
}
