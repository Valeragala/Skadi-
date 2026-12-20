#version 330 core

in vec3 v_View;
in vec3 v_Normal;
in vec3 v_Local;

out vec4 FragColor;

uniform sampler2D Tex0;

layout(std140) uniform NebulaUniforms {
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
#define Seed Params.w

// How many filaments are wrapped round the body. Must stay a whole number: that is what keeps the arms continuous
// across the +-PI seam of the longitude.
#define ARMS 3.0

// ---------------------------------------------------------------------------
// Value-noise fbm lifted from the Nebula HUD panel (core/batch.fsh) so the ESP
// is built out of the very same aurora clouds the HUD is painted with.
// ---------------------------------------------------------------------------
float nebulaHash(vec2 p) {
    return fract(sin(dot(p, vec2(127.1, 311.7))) * 43758.5453);
}

float nebulaNoise(vec2 p) {
    vec2 i = floor(p);
    vec2 f = fract(p);
    vec2 u = f * f * (3.0 - 2.0 * f);
    return mix(mix(nebulaHash(i), nebulaHash(i + vec2(1.0, 0.0)), u.x),
               mix(nebulaHash(i + vec2(0.0, 1.0)), nebulaHash(i + vec2(1.0, 1.0)), u.x), u.y);
}

float nebulaFbm(vec2 p) {
    float value = 0.0;
    float amplitude = 0.5;
    for (int i = 0; i < 4; i++) {
        value += amplitude * nebulaNoise(p);
        p = p * 2.03 + vec2(1.7, 9.2);
        amplitude *= 0.5;
    }
    return value;
}

float bell(float x, float width) {
    float k = x / width;
    return exp(-k * k);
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

    float t = Time;
    float appear = clamp(Appear, 0.0, 1.0);
    vec3 l = normalize(v_Local);
    float height = l.y * 0.5 + 0.5;            // 0 at the feet, 1 at the crown

    // Linear function of the sphere direction: continuous all the way round, no uv seam.
    vec2 uv = vec2(l.x * 2.7 + l.y * 1.4, l.z * 2.7 - l.y * 1.1) * 1.6 + Seed;

    // ---------------------------------------------------------------------
    // The field is NOT a closed shell: three noise-eaten filaments spiral up
    // round the body and everything between them is thrown away.
    // ---------------------------------------------------------------------
    float swirl = atan(l.z, l.x) + l.y * 2.7 - t * 1.05;
    float band = fract(swirl * ARMS / 6.2831853) - 0.5;
    float across = abs(band) * 2.0;            // 0 along the filament's spine, 1 at its edge

    vec2 warp = vec2(nebulaFbm(uv + vec2(t * 0.07, -t * 0.05)),
                     nebulaFbm(uv + vec2(5.2 - t * 0.06, 1.3 + t * 0.08)));
    float width = 0.22 + 0.40 * nebulaFbm(uv * 1.15 + warp * 0.8 + vec2(t * 0.11, 0.0));
    float arm = 1.0 - smoothstep(width * 0.25, width, across);
    // Gaps along the filament, so it breaks into drifting clumps instead of a solid ribbon.
    float clump = nebulaFbm(uv * 1.9 + warp * 1.4 + vec2(-t * 0.15, t * 0.23));
    arm *= smoothstep(0.30, 0.64, clump);
    if (arm <= 0.002 && across > 0.35) {
        // Nothing of the cloud here; only a star may still survive below.
        arm = 0.0;
    }

    float dust = texture(Tex0, fract(uv * 0.22 + vec2(t * 0.012, -t * 0.008))).r;
    float density = clamp(clump * 0.85 + dust * 0.25, 0.0, 1.0) * arm;
    // Light running along the filaments, which is what makes the field read as flowing rather than hanging.
    float pulse = 0.5 + 0.5 * sin(swirl * 2.1 - t * 3.4 + clump * 5.0);
    float spine = bell(across, 0.11) * arm;

    float ribbon = 0.5 + 0.5 * sin(height * 7.0 + clump * 5.0 - t * 1.4);
    vec3 aurora = mix(ColorA.rgb, ColorB.rgb, ribbon);

    // Rim light: the filaments burn brightest where they turn away from the camera.
    vec3 n = normalize(v_Normal);
    vec3 view = normalize(-v_View);
    float fresnel = pow(1.0 - abs(dot(n, view)), 2.3) * arm;

    // Star dust pinned to the field, twinkling out of phase; these live outside the filaments too.
    vec2 q = uv * 7.0;
    vec2 cell = floor(q);
    float seed = nebulaHash(cell);
    float star = 0.0;
    if (seed > 0.93) {
        vec2 jitter = vec2(nebulaHash(cell + 3.1), nebulaHash(cell + 7.7)) - 0.5;
        vec2 point = cell + 0.5 + jitter * 0.7;
        float core = 1.0 - smoothstep(0.0, 0.30, length(q - point));
        star = core * core * (0.45 + 0.55 * sin(t * (1.9 + seed * 3.4) + seed * 40.0));
    }

    float reveal = 1.0;
    float frontGlow = 0.0;
    if (Dir > 0.0) {
        // Materialising: the filaments wind themselves on from the feet upwards.
        float front = appear * 1.3 - 0.15 + (clump - 0.5) * 0.12;
        reveal = 1.0 - smoothstep(front - 0.14, front + 0.01, height);
        float edge = (height - front) / 0.055;
        frontGlow = exp(-edge * edge) * step(0.001, appear) * (1.0 - appear);
    } else {
        // Dissolving: the clumps erode away, brightest right at the burning edge.
        float limit = appear * 1.20;
        if (clump > limit) discard;
        reveal = smoothstep(0.0, 0.26, limit - clump);
        float edge = (clump - limit) / 0.06;
        frontGlow = exp(-edge * edge) * (1.0 - appear);
    }

    vec3 color = aurora * (density * 0.85 + pulse * arm * 0.55);
    color += aurora * fresnel * 1.35;
    color += mix(aurora, vec3(1.0), 0.55) * spine * (0.65 + pulse * 0.75);
    color += vec3(1.0) * star * 0.95;
    color += mix(aurora, vec3(1.0), 0.65) * frontGlow * 1.2;
    color = mix(color, vec3(1.0, 0.16, 0.16), Hurt * 0.7);
    color *= 1.0 + Hurt * 0.5;

    float a = Opacity * reveal
        * (density * 0.34 + fresnel * 0.60 + spine * 0.55 + pulse * arm * 0.22
           + star * 0.75 + frontGlow * arm * 0.9);
    a *= 1.0 + Hurt * 0.45;
    if (a <= 0.004) discard;

    FragColor = vec4(color, clamp(a, 0.0, 1.0));
}
