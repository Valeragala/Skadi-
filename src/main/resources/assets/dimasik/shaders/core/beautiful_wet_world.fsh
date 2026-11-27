#version 330

layout(std140) uniform WetWorld {
    mat4 ViewProj;
    mat4 InvViewProj;
    vec4 CamPosTime;
    vec4 SkyTintRefl;
    vec4 SunDirWet;
    vec4 RippleGloss;
    vec4 DistUp;
};

uniform sampler2D SceneSampler;
uniform sampler2D DepthSampler;

in vec2 TexCoord;
out vec4 fragColor;

const int MAX_STEPS = 48;
const int REFINE_STEPS = 5;
const float SURFACE_BIAS = 0.035;
const float EDGE_FADE = 0.12;
const float SILHOUETTE_LIMIT = 0.55;
const float SPEC_POWER = 110.0;

vec3 worldFromDepth(vec2 uv, float depth) {
    vec4 clip = vec4(uv * 2.0 - 1.0, DIMASIK_DEPTH_TO_CLIP(depth), 1.0);
    vec4 pos = InvViewProj * clip;
    return pos.xyz / pos.w;
}

vec3 faceNormal(vec2 uv, float depth, vec3 view, out float discontinuity) {
    vec2 texel = 1.0 / vec2(textureSize(DepthSampler, 0));

    vec2 uvL = uv - vec2(texel.x, 0.0);
    vec2 uvR = uv + vec2(texel.x, 0.0);
    vec2 uvD = uv - vec2(0.0, texel.y);
    vec2 uvU = uv + vec2(0.0, texel.y);

    float dL = texture(DepthSampler, uvL).r;
    float dR = texture(DepthSampler, uvR).r;
    float dD = texture(DepthSampler, uvD).r;
    float dU = texture(DepthSampler, uvU).r;

    // Extrapolated depth selects the same face at block edges, even at grazing angles.
    float eL = abs(2.0 * dL - texture(DepthSampler, uv - vec2(2.0 * texel.x, 0.0)).r - depth);
    float eR = abs(2.0 * dR - texture(DepthSampler, uv + vec2(2.0 * texel.x, 0.0)).r - depth);
    float eD = abs(2.0 * dD - texture(DepthSampler, uv - vec2(0.0, 2.0 * texel.y)).r - depth);
    float eU = abs(2.0 * dU - texture(DepthSampler, uv + vec2(0.0, 2.0 * texel.y)).r - depth);
    bool leftCloser = dL > 0.0 && (dR <= 0.0 || eL < eR);
    bool downCloser = dD > 0.0 && (dU <= 0.0 || eD < eU);
    if ((dL <= 0.0 && dR <= 0.0) || (dD <= 0.0 && dU <= 0.0)) {
        discontinuity = 1.0;
        return vec3(0.0, 1.0, 0.0);
    }

    vec3 ddx = leftCloser ? view - worldFromDepth(uvL, dL) : worldFromDepth(uvR, dR) - view;
    vec3 ddy = downCloser ? view - worldFromDepth(uvD, dD) : worldFromDepth(uvU, dU) - view;

    float depthDistance = length(view);
    discontinuity = max(length(ddx), length(ddy)) / max(depthDistance, 1.0);

    vec3 n = cross(ddx, ddy);
    float len = length(n);
    if (len < 1e-8) {
        discontinuity = 1.0;
        return vec3(0.0, 1.0, 0.0);
    }

    n /= len;
    return dot(n, -view) < 0.0 ? -n : n;
}

float hash12(vec2 p) {
    vec3 q = fract(vec3(p.xyx) * 0.1031);
    q += dot(q, q.yzx + 33.33);
    return fract((q.x + q.y) * q.z);
}

float rippleNoise(vec2 p) {
    vec2 i = floor(p);
    vec2 f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    return mix(mix(hash12(i), hash12(i + vec2(1.0, 0.0)), f.x),
               mix(hash12(i + vec2(0.0, 1.0)), hash12(i + vec2(1.0, 1.0)), f.x), f.y);
}

vec2 rippleGradient(vec2 p) {
    const float e = 0.25;
    return vec2(rippleNoise(p + vec2(e, 0.0)) - rippleNoise(p - vec2(e, 0.0)),
                rippleNoise(p + vec2(0.0, e)) - rippleNoise(p - vec2(0.0, e))) / (2.0 * e);
}

float edgeFade(vec2 uv) {
    vec2 fade = smoothstep(vec2(0.0), vec2(EDGE_FADE), uv)
              * smoothstep(vec2(0.0), vec2(EDGE_FADE), 1.0 - uv);
    return fade.x * fade.y;
}

void main() {
    vec4 src = texture(SceneSampler, TexCoord);
    float depth = texture(DepthSampler, TexCoord).r;
    if (depth <= 0.0) {
        fragColor = src;
        return;
    }

    vec3 view = worldFromDepth(TexCoord, depth);
    float discontinuity;
    vec3 normal = faceNormal(TexCoord, depth, view, discontinuity);
    if (discontinuity > SILHOUETTE_LIMIT) {
        fragColor = src;
        return;
    }

    float distanceToCamera = length(view);
    vec3 incident = view / max(distanceToCamera, 1e-4);
    vec3 surfaceNormal = normal;
    float facing = clamp(dot(normal, -incident), 0.0, 1.0);
    float distanceFade = 1.0 - smoothstep(DistUp.x * 2.5, DistUp.x * 6.0, distanceToCamera);
    float mask = mix(1.0, smoothstep(0.65, 0.94, normal.y), DistUp.y) * distanceFade;
    // Subpixel faces near the horizon cannot support stable screen-space reflections.
    mask *= smoothstep(0.008, 0.055, facing);
    if (mask <= 0.002) {
        fragColor = src;
        return;
    }

    vec3 world = CamPosTime.xyz + view;
    float time = CamPosTime.w;
    float reflectivity = SkyTintRefl.w;
    float wetness = SunDirWet.w;
    float ripple = RippleGloss.x;
    float gloss = RippleGloss.y;
    float maxDistance = DistUp.x;
    float hitThickness = RippleGloss.w;

    if (ripple > 0.001 && normal.y > 0.1) {
        vec2 flow = world.xz * 0.55 + vec2(time * 0.055, time * 0.035);
        vec2 gradient = rippleGradient(flow);
        float rippleFade = 1.0 - smoothstep(8.0, 32.0, distanceToCamera);
        normal = normalize(normal + vec3(gradient.x, 0.0, gradient.y) * ripple * 0.10 * rippleFade);
    }

    float lum = dot(src.rgb, vec3(0.2126, 0.7152, 0.0722));
    float coverage = mix(0.85, 1.0, smoothstep(0.25, 0.8, rippleNoise(world.xz * 0.18)));
    vec3 soaked = max(mix(vec3(lum), src.rgb, 1.0 + 0.12 * wetness), 0.0)
        * (1.0 - 0.22 * wetness * coverage);
    soaked = mix(src.rgb, soaked, mask);

    vec3 reflected = reflect(incident, normal);
    vec3 origin = view + surfaceNormal * SURFACE_BIAS;

    vec4 rayOrigin = ViewProj * vec4(origin, 1.0);
    vec4 rayDirection = ViewProj * vec4(reflected, 0.0);

    int steps = clamp(int(RippleGloss.z), 8, MAX_STEPS);
    float previous = 0.0;
    float previousBehind = -SURFACE_BIAS;
    bool previousValid = true;
    vec2 hitUv = vec2(0.0);
    float hit = 0.0;

    for (int i = 0; i < MAX_STEPS; i++) {
        if (i >= steps || reflectivity <= 0.0 || dot(reflected, surfaceNormal) <= 0.01) break;

        // Dense nearby samples, no pixel noise, and a strictly bounded ray length.
        float progress = float(i + 1) / float(steps);
        float travelled = mix(0.08, maxDistance, progress * progress);

        vec3 marchPos = origin + reflected * travelled;
        vec4 clip = rayOrigin + rayDirection * travelled;
        if (clip.w <= 0.001) break;

        vec2 uv = (clip.xy / clip.w) * 0.5 + 0.5;
        if (uv.x < 0.0 || uv.x > 1.0 || uv.y < 0.0 || uv.y > 1.0) break;

        float sceneDepth = texture(DepthSampler, uv).r;
        if (sceneDepth > 0.0) {
            vec3 scenePosition = worldFromDepth(uv, sceneDepth);
            // Nearest depth samples can straddle the receiving plane. They are not ray hits.
            float behind = dot(scenePosition - view, surfaceNormal) > SURFACE_BIAS
                ? length(marchPos) - length(scenePosition) : -SURFACE_BIAS;
            if (previousValid && previousBehind <= 0.0 && behind > 0.0) {
                float lo = previous;
                float hi = travelled;
                for (int r = 0; r < REFINE_STEPS; r++) {
                    float mid = (lo + hi) * 0.5;
                    vec3 probe = origin + reflected * mid;
                    vec4 probeClip = rayOrigin + rayDirection * mid;
                    vec2 probeUv = (probeClip.xy / probeClip.w) * 0.5 + 0.5;
                    float probeDepth = texture(DepthSampler, probeUv).r;
                    float probeBehind = -SURFACE_BIAS;
                    if (probeDepth > 0.0) {
                        vec3 probeSurface = worldFromDepth(probeUv, probeDepth);
                        if (dot(probeSurface - view, surfaceNormal) > SURFACE_BIAS) {
                            probeBehind = length(probe) - length(probeSurface);
                        }
                    }
                    if (probeBehind > 0.0) {
                        hi = mid;
                    } else {
                        lo = mid;
                    }
                }
                vec4 hitClip = rayOrigin + rayDirection * hi;
                hitUv = (hitClip.xy / hitClip.w) * 0.5 + 0.5;
                float hitDepth = texture(DepthSampler, hitUv).r;
                if (hitDepth > 0.0) {
                    vec3 hitPosition = worldFromDepth(hitUv, hitDepth);
                    float error = length(origin + reflected * hi) - length(hitPosition);
                    float separation = dot(hitPosition - view, surfaceNormal);
                    float pixelDistance = length((hitUv - TexCoord) * vec2(textureSize(DepthSampler, 0)));
                    // Reject depth-edge crossings and reflections of the receiving face itself.
                    hit = (1.0 - smoothstep(hitThickness * 0.25, hitThickness, abs(error)))
                        * smoothstep(SURFACE_BIAS, SURFACE_BIAS * 4.0, separation)
                        * smoothstep(1.5, 4.0, pixelDistance)
                        * edgeFade(hitUv)
                        * (1.0 - smoothstep(maxDistance * 0.65, maxDistance, hi));
                }
                break;
            }
            previousBehind = behind;
            previousValid = true;
        } else {
            previousValid = false;
        }

        previous = travelled;
    }

    vec3 reflectedScene = texture(SceneSampler, hitUv).rgb;
    if (hit > 0.0 && steps >= 32) {
        vec2 radius = vec2(1.25) / vec2(textureSize(SceneSampler, 0));
        reflectedScene = reflectedScene * 0.4
            + texture(SceneSampler, hitUv + vec2(radius.x, 0.0)).rgb * 0.15
            + texture(SceneSampler, hitUv - vec2(radius.x, 0.0)).rgb * 0.15
            + texture(SceneSampler, hitUv + vec2(0.0, radius.y)).rgb * 0.15
            + texture(SceneSampler, hitUv - vec2(0.0, radius.y)).rgb * 0.15;
    }
    // Keep ambient reflections subdued in dark scenes, without a luminous sky coating.
    float ambientVisibility = smoothstep(0.025, 0.35, lum);
    vec3 skyReflection = SkyTintRefl.rgb * mix(0.25, 0.90, ambientVisibility);
    vec3 reflection = mix(skyReflection, reflectedScene, hit);
    float fresnel = 0.02 + 0.98 * pow(1.0 - clamp(dot(normal, -incident), 0.0, 1.0), 5.0);
    float amount = clamp(reflectivity * (0.10 + 0.86 * fresnel), 0.0, 0.90) * mask * coverage;

    vec3 sunDir = SunDirWet.xyz;
    vec3 halfway = sunDir - incident;
    halfway /= max(length(halfway), 1e-4);
    float specular = pow(max(dot(normal, halfway), 0.0), SPEC_POWER)
        * gloss * mask * coverage * max(sunDir.y, 0.0)
        * max(dot(normal, sunDir), 0.0) * ambientVisibility * reflectivity * 0.65;

    vec3 lit = mix(soaked, reflection, amount);
    lit += (1.0 - lit) * specular;
    fragColor = vec4(clamp(lit, 0.0, 1.0), src.a);
}
