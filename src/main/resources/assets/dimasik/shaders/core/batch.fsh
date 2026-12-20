#version 330

#moj_import <dimasik:defaults.glsl>

in float Instruction;
in float Thickness;
in float Range;
flat in int Type;
in vec4 Colors;
in vec4 Radius;
in vec2 FragCoord;
in vec2 TexCoord;
in vec2 Size;

uniform sampler2D Sampler0;
uniform sampler2D Sampler1;
uniform sampler2D Sampler2;
uniform sampler2D Sampler3;
uniform sampler2D Sampler4;
uniform sampler2D Sampler5;
uniform sampler2D Sampler6;
uniform sampler2D Sampler10;
uniform sampler2D Sampler11;
uniform sampler2D Sampler12;
uniform sampler2D Sampler13;

out vec4 fragColor;

const float DPI = 6.28318530718;
const float STEP = DPI / 16.0;

#define NOISE 0.5 / 255.0

// One screen pixel in scene coordinates. Sampler10 may hold a quarter-size scene, so its own size is not used.
vec2 sceneTexel;

float median(vec3 color) {
    return max(min(color.r, color.g), min(max(color.r, color.g), color.b));
}

vec4 getSample(int type, vec2 uv) {
    switch (type) {
        case 0: return texture(Sampler0, uv);
        case 1: return texture(Sampler1, uv);
        case 2: return texture(Sampler2, uv);
        case 3: return texture(Sampler3, uv);
        case 4: return texture(Sampler4, uv);
        case 5: return texture(Sampler5, uv);
        case 6: return texture(Sampler6, uv);
        default: return texture(Sampler0, uv);
    }
}

vec3 watermarkBlur(vec2 uv, float radius) {
    vec2 stepSize = radius * sceneTexel;
    vec2 dx = vec2(stepSize.x, 0.0);
    vec2 dy = vec2(0.0, stepSize.y);
    vec3 center = texture(Sampler10, uv).rgb;
    vec3 cross = texture(Sampler10, uv - dx).rgb + texture(Sampler10, uv + dx).rgb
               + texture(Sampler10, uv - dy).rgb + texture(Sampler10, uv + dy).rgb;
    vec3 corners = texture(Sampler10, uv - dx - dy).rgb + texture(Sampler10, uv + dx - dy).rgb
                 + texture(Sampler10, uv - dx + dy).rgb + texture(Sampler10, uv + dx + dy).rgb;
    return (4.0 * center + 2.0 * cross + corners) / 16.0;
}

vec4 prismGlass() {
    // The batch stores size and corner coordinates in (height, width) order.
    vec2 panel = vec2(FragCoord.y, 1.0 - FragCoord.x);
    vec2 pixel = panel * Size.yx;
    vec2 center = Size * 0.5;
    float distance = rdist(center - (FragCoord * Size), center - 1.0, Radius);
    float alpha = 1.0 - smoothstep(-0.5, 1.0, distance);
    if (alpha <= 0.0) discard;

    float edgeWidth = min(8.0, Size.y * 0.19);
    float facet = mix(edgeWidth, edgeWidth * 0.38, panel.y);
    if (Instruction == 13) {
        facet = mix(54.0, 34.0, panel.y);
    } else if (Instruction == 15) {
        // Keep the brighter facet behind the header icon on tall cards.
        float header = 1.0 - smoothstep(24.0, 33.0, pixel.y);
        facet = mix(facet, min(Size.y * 0.40, 32.0) - pixel.y * 0.14, header);
    }
    float seam = pixel.x - facet;
    float seamAa = max(fwidth(seam), 0.6);
    float glassSide = smoothstep(-seamAa, seamAa, seam);
    vec3 frost = mix(vec3(0.14, 0.18, 0.25), vec3(0.045, 0.062, 0.095), panel.y);
    vec3 glass = frost;
    if (Thickness > 0.0 && glassSide > 0.0) {
        vec3 scene = watermarkBlur(TexCoord, Thickness);
        glass = mix(scene, frost, mix(0.68, 0.84, panel.y));
    }

    vec3 prism = mix(mix(Colors.rgb, vec3(0.95, 0.98, 1.0), 0.30),
                     Colors.rgb * 0.77, panel.y);
    vec3 color = mix(prism, glass, glassSide);
    float edgeLight = smoothstep(-1.35, 0.0, distance) * mix(0.36, 0.10, panel.y);
    float seamLight = (1.0 - smoothstep(0.0, 2.0, abs(seam))) * 0.26;
    color = mix(color, vec3(0.89, 0.94, 1.0), max(edgeLight, seamLight));
    return vec4(color, alpha * Colors.a);
}

vec4 amberPanel() {
    vec2 extent = Size.yx;
    vec2 p = vec2(FragCoord.y, 1.0 - FragCoord.x) * extent;
    vec2 far = extent - p;
    float cut = clamp(extent.y * 0.14, 3.0, 8.0);
    float edge = 0.5 - min(min(p.x, far.x), min(p.y, far.y));
    float tl = (cut - p.x - p.y) * 0.7071;
    float tr = (cut - far.x - p.y) * 0.7071;
    float br = (cut - far.x - far.y) * 0.7071;
    float distance = max(edge, max(tl, max(tr, br)));
    float alpha = 1.0 - smoothstep(-0.45, 0.55, distance);
    float accentReach = min(2.8 * cut, extent.x * 0.29);
    bool accent = p.x + p.y < accentReach;
    float border = smoothstep(accent ? -1.65 : -1.15, -0.25, distance);
    vec3 fill = vec3(27.0, 30.0, 33.0) / 255.0;
    vec3 outline = vec3(68.0, 66.0, 61.0) / 255.0;
    if (far.x + far.y < 2.1 * cut) {
        outline = vec3(109.0, 91.0, 69.0) / 255.0;
    }
    return vec4(mix(fill, accent ? Colors.rgb : outline, border), Colors.a * alpha * 0.965);
}

vec4 voltPanel() {
    // Same (height, width) packing as the other HUD panels: p is in pixels from the top-left corner.
    vec2 extent = Size.yx;
    vec2 p = vec2(FragCoord.y, 1.0 - FragCoord.x) * extent;
    float r = min(Radius.x, min(extent.x, extent.y) * 0.5);
    vec2 q = abs(p - extent * 0.5) - (extent * 0.5 - vec2(r));
    float d = length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - r;
    float aa = max(fwidth(d), 0.5);
    float alpha = 1.0 - smoothstep(-aa, aa, d);
    if (alpha <= 0.0) discard;

    vec3 body = vec3(15.0, 17.0, 16.0) / 255.0;
    vec3 head = vec3(29.0, 32.0, 30.0) / 255.0;
    vec3 color = body;
    float band = Thickness;
    if (band > 0.0) {
        color = mix(head, body, smoothstep(band - 0.5, band + 0.5, p.y));
        float seam = 1.0 - smoothstep(0.0, 1.0, abs(p.y - band));
        color = mix(color, vec3(0.0), seam * 0.45);
    }
    // 1px rim so panels stay readable over dark scenes, a touch brighter along the top edge.
    float rim = smoothstep(-1.6, -0.4, d);
    float top = 1.0 - smoothstep(0.0, 2.0, p.y);
    color = mix(color, vec3(1.0), rim * mix(0.055, 0.11, top));
    return vec4(color, Colors.a * alpha * 0.94);
}

// ---------------------------------------------------------------------------
// Nebula: animated aurora panel tinted by the two theme colours.
//   Colors.rgb  - theme colour A, Colors.a - opacity
//   Radius.x    - corner radius, Radius.yzw - theme colour B (0..255)
//   Thickness   - time in seconds (drives every animation)
//   Instruction - 18 opaque, 19 frosted (blurs the scene behind, Sampler10)
// ---------------------------------------------------------------------------
float nebulaHash(vec2 p) {
    return fract(sin(dot(p, vec2(127.1, 311.7))) * 43758.5453);
}

// Adjacent cells must hash their shared corners identically even when the
// driver contracts floating-point multiply/adds differently at each corner.
float latticeValue(ivec2 corner) {
    uvec2 bits = uvec2(corner);
    uint h = bits.x * 0x9e3779b1u + bits.y * 0x85ebca77u;
    h ^= h >> 16u;
    h *= 0x7feb352du;
    h ^= h >> 15u;
    h *= 0x846ca68bu;
    h ^= h >> 16u;
    return float(h >> 8u) * (1.0 / 16777216.0);
}

float nebulaNoise(vec2 p) {
    ivec2 i = ivec2(floor(p));
    vec2 f = fract(p);
    vec2 u = f * f * (3.0 - 2.0 * f);
    return mix(mix(latticeValue(i), latticeValue(i + ivec2(1, 0)), u.x),
               mix(latticeValue(i + ivec2(0, 1)), latticeValue(i + ivec2(1, 1)), u.x), u.y);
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

// ClickGUI patterns share the rounded panel mask with Nebula.
vec3 menuWaves(vec2 uv, float t, vec3 tint) {
    vec3 color = vec3(0.022, 0.036, 0.072);
    for (int i = 0; i < 4; ++i) {
        float k = float(i);
        float y = uv.y - 0.24 - k * 0.17
            - 0.14 * sin(uv.x * 5.0 + t * 0.38 + k)
            - 0.06 * cos(uv.x * 9.0 - t * 0.24 + k * 1.6);
        vec3 ink = mix(vec3(0.14, 0.65, 0.95), tint, k / 3.0);
        color += ink * (0.16 * exp(-abs(y) * 14.0) + 0.18 * exp(-abs(y) * 300.0));
    }
    return color;
}

vec3 menuTopo(vec2 uv, float t, vec3 tint) {
    vec2 p = uv * vec2(7.0, 4.5);
    float height = nebulaNoise(p + vec2(0.09, -0.04) * t)
                 + 0.28 * nebulaNoise(p * 2.1 + vec2(0.0, 0.08 * t));
    float level = height * 10.0;
    float dist = abs(fract(level + 0.5) - 0.5);
    float aa = max(0.012, fwidth(level));
    float line = 1.0 - smoothstep(0.0, aa * 1.25, dist);
    vec3 ink = mix(vec3(0.16, 0.84, 0.64), tint, smoothstep(0.2, 1.0, height));
    return vec3(0.022, 0.045, 0.055) + ink * (0.08 * height + 0.20 * line);
}

vec4 nebulaPanel() {
    vec2 extent = Size.yx;
    vec2 p = vec2(FragCoord.y, 1.0 - FragCoord.x) * extent;
    float r = min(Radius.x, min(extent.x, extent.y) * 0.5);
    vec2 q = abs(p - extent * 0.5) - (extent * 0.5 - vec2(r));
    float d = length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - r;
    float aa = max(fwidth(d), 0.5);
    float alpha = 1.0 - smoothstep(-aa, aa, d);
    if (alpha <= 0.0) discard;

    float t = Thickness;
    vec3 colorA = Colors.rgb;
    vec3 colorB = Radius.yzw / 255.0;

    if (Instruction == 21) return vec4(menuWaves(p / extent, t, colorA), Colors.a * alpha);
    if (Instruction == 22) {
        // Crop the pattern on small HUD chips instead of squeezing all contours into a few pixels.
        vec2 topoExtent = max(extent, vec2(420.0, 270.0));
        return vec4(menuTopo(p / topoExtent, t, colorA), Colors.a * alpha);
    }

    // Deep space base; the frosted variant lets a blurred scene show through.
    vec3 base = mix(vec3(0.045, 0.040, 0.075), vec3(0.020, 0.022, 0.040), p.y / extent.y);
    if (Instruction == 19) {
        vec3 scene = watermarkBlur(TexCoord, 6.0);
        base = mix(scene, base, 0.80);
    }

    // Domain-warped fbm in pixel space so every panel size gets the same grain.
    vec2 uv = p / 46.0;
    vec2 warp = vec2(nebulaFbm(uv + vec2(t * 0.05, -t * 0.03)),
                     nebulaFbm(uv + vec2(5.2 - t * 0.04, 1.3 + t * 0.06)));
    float cloud = nebulaFbm(uv * 1.25 + warp * 1.7 + vec2(t * 0.08, 0.0));
    float ribbon = 0.5 + 0.5 * sin(p.x / max(extent.x, 1.0) * 3.2 + cloud * 5.0 - t * 0.7);
    vec3 aurora = mix(colorA, colorB, ribbon);
    float density = smoothstep(0.30, 0.95, cloud);
    vec3 color = base + aurora * density * 0.34;

    // Soft colour bloom hugging the top edge, like light leaking over the rim.
    float topBloom = exp(-p.y / max(extent.y * 0.35, 4.0));
    color += aurora * topBloom * 0.10;

    // Twinkling star dust.
    vec2 cell = floor(p / 7.0);
    float seed = nebulaHash(cell);
    if (seed > 0.92) {
        vec2 jitter = vec2(nebulaHash(cell + 3.1), nebulaHash(cell + 7.7)) - 0.5;
        vec2 star = (cell + 0.5 + jitter * 0.6) * 7.0;
        float core = 1.0 - smoothstep(0.0, 1.1, length(p - star));
        float twinkle = 0.5 + 0.5 * sin(t * (1.5 + seed * 3.0) + seed * 40.0);
        color += mix(colorA, vec3(1.0), 0.65) * core * twinkle * 0.6;
    }

    // Diagonal glass sheen sweeping across every ~7 seconds.
    float span = extent.x + extent.y * 0.6;
    float sweep = fract(t / 7.0) * span * 1.8 - span * 0.4;
    float sheenDist = (p.x + p.y * 0.6 - sweep) / 16.0;
    float sheen = exp(-sheenDist * sheenDist);
    color += vec3(sheen * 0.07);

    // Gradient rim with a bright comet orbiting the panel.
    vec2 c = (p - extent * 0.5) / max(extent, vec2(1.0));
    float angle = atan(c.y, c.x);
    float orbit = 0.5 + 0.5 * sin(angle + t * 1.8);
    vec3 rimColor = mix(colorA, colorB, 0.5 + 0.5 * sin(angle * 2.0 - t * 0.9));
    float comet = pow(orbit, 8.0);
    float rim = 1.0 - smoothstep(0.0, 1.2, abs(d + 0.8));
    float innerGlow = exp(min(d, 0.0) / 5.0) * 0.16;
    color = mix(color, rimColor + comet * 0.35, rim * (0.40 + 0.60 * comet));
    color += rimColor * innerGlow * (0.35 + 0.65 * comet);

    return vec4(color, Colors.a * alpha * 0.94);
}

// ---------------------------------------------------------------------------
// Liquid glass (iOS-style): the scene behind is blurred, saturated and bent by a
// convex bevel along the edges, with chromatic dispersion and a specular rim.
//   Thickness - blur radius in pixels, Colors - tint (rgb) and opacity (a)
//   Radius.x  - corner radius, Radius.y - refraction strength in pixels,
//   Radius.z  - bevel width in pixels, Radius.w - tint amount (0..255)
// ---------------------------------------------------------------------------
vec3 glassBlur(vec2 uv, float radius, int taps) {
    vec2 texel = sceneTexel;
    vec3 sum = texture(Sampler10, uv).rgb;
    float total = 1.0;
    float count = float(taps);
    for (int i = 1; i <= taps; i++) {
        float fi = float(i);
        // Golden-angle spiral: even disc coverage with few taps.
        float dist = sqrt(fi / count) * radius;
        float angle = fi * 2.39996323;
        float weight = 1.0 - 0.6 * (fi / count);
        sum += texture(Sampler10, uv + vec2(cos(angle), sin(angle)) * dist * texel).rgb * weight;
        total += weight;
    }
    return sum / total;
}

vec4 liquidGlass() {
    vec2 extent = Size.yx;
    vec2 p = vec2(FragCoord.y, 1.0 - FragCoord.x) * extent;
    vec2 halfExtent = extent * 0.5;
    vec2 rel = p - halfExtent;
    float r = min(Radius.x, min(extent.x, extent.y) * 0.5);
    vec2 q = abs(rel) - (halfExtent - vec2(r));
    float d = length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - r;
    float aa = max(fwidth(d), 0.5);
    float alpha = 1.0 - smoothstep(-aa, aa, d);
    if (alpha <= 0.0) discard;

    // Outward normal of the rounded rectangle, in pixels with y pointing down.
    vec2 side = vec2(rel.x < 0.0 ? -1.0 : 1.0, rel.y < 0.0 ? -1.0 : 1.0);
    vec2 n = (q.x > 0.0 && q.y > 0.0) ? normalize(q) * side
           : (q.x > q.y ? vec2(side.x, 0.0) : vec2(0.0, side.y));

    // Circular bevel profile: steep right at the rim, flat over the body.
    float bevel = max(Radius.z, 1.0);
    float inside = clamp(-d / bevel, 0.0, 1.0);
    float edge = 1.0 - inside;
    float lens = 1.0 - sqrt(max(0.0, 1.0 - edge * edge));

    vec2 texel = sceneTexel;
    vec2 bendPx = -n * lens * Radius.y;
    vec2 bend = vec2(bendPx.x, -bendPx.y) * texel;
    float blur = max(Thickness, 0.0);

    vec3 scene = glassBlur(TexCoord + bend, blur, 24);
    if (lens > 0.02) {
        // Dispersion: red and blue bend by different amounts near the rim.
        float spread = 0.45 * lens;
        float red = glassBlur(TexCoord + bend * (1.0 + spread), blur, 8).r;
        float blue = glassBlur(TexCoord + bend * (1.0 - spread), blur, 8).b;
        scene = mix(scene, vec3(red, scene.g, blue), clamp(lens * 1.6, 0.0, 1.0));
    }

    // Vibrancy: lift saturation like the system material does.
    float luma = dot(scene, vec3(0.2126, 0.7152, 0.0722));
    scene = clamp(mix(vec3(luma), scene, 1.45), 0.0, 1.0);

    // Dark glass so white text stays readable, softly tinted.
    vec3 color = mix(scene * 0.66, Colors.rgb, Radius.w / 255.0);
    float vertical = p.y / max(extent.y, 1.0);
    color += vec3(0.045) * (1.0 - vertical);

    // Specular rim lit from the top-left, weaker bounce on the opposite side.
    float facing = dot(n, normalize(vec2(-0.55, -0.83)));
    float key = pow(max(facing, 0.0), 1.6);
    float bounce = pow(max(-facing, 0.0), 2.0);
    float rim = 1.0 - smoothstep(0.0, 1.8, -d);
    float bevelLight = edge * edge;
    color += vec3(1.0) * rim * (0.12 + 0.60 * key + 0.25 * bounce);
    color += vec3(1.0) * bevelLight * (0.16 * key + 0.06 * bounce);

    // Thin shadow line just inside the rim gives the slab its thickness.
    float groove = smoothstep(1.8, 3.0, -d) * (1.0 - smoothstep(3.0, 6.0, -d));
    color *= 1.0 - groove * 0.10;

    // Broad gloss over the upper-left area.
    float gloss = 1.0 - smoothstep(0.0, 0.9, p.x / max(extent.x, 1.0) * 0.55 + vertical);
    color += vec3(0.05) * gloss;

    return vec4(clamp(color, 0.0, 1.0), Colors.a * alpha);
}

vec2 slotSize(int type) {
    switch (type) {
        case 1: return vec2(textureSize(Sampler1, 0));
        case 2: return vec2(textureSize(Sampler2, 0));
        case 3: return vec2(textureSize(Sampler3, 0));
        case 4: return vec2(textureSize(Sampler4, 0));
        default: return vec2(textureSize(Sampler0, 0));
    }
}

// The coverage of core/font for text collected by HudBatch.
float sharpText(int slot) {
    float dist = median(getSample(slot, TexCoord).rgb) - 0.5;
    vec2 h = vec2(dFdx(TexCoord.x), dFdy(TexCoord.y)) * slotSize(slot);
    float pixels = max(Range * inversesqrt(0.5 * (h.x * h.x + h.y * h.y)), 1.0);
    float weight = 0.1 * clamp(2.5 - pixels, 0.0, 1.0);
    return smoothstep(-0.5, 0.5, dist * pixels + weight);
}

// Sum of the old shadow: layers of growing size whose opacity falls off as 0.12 * (1 - r / spread)^2.
// density is the number of layers per pixel of radius.
float layeredShadow(float opacity, float density) {
    float spread = max(Thickness, 1.0);
    vec2 center = Size * 0.5;
    float distance = rdist(center - FragCoord * Size, center - vec2(Thickness), Radius);
    float start = max(distance + 0.25, 0.5);
    float rest = max(1.0 - start / spread, 0.0);
    float sum = 0.12 * opacity * density * spread / 3.0 * rest * rest * rest;
    // Every layer used to lose half a colour step to integer rounding.
    sum = max(sum - 0.5 / 255.0 * density * spread * rest, 0.0);
    return 1.0 - exp(-sum);
}

void main() {
    sceneTexel = abs(vec2(dFdx(TexCoord.x), dFdy(TexCoord.y)));
    if (Instruction == 23 || Instruction == 26) {
        fragColor = vec4(Colors.rgb, layeredShadow(Colors.a, Instruction == 23 ? 1.0 : 0.5));
        if (fragColor.a <= 0.0) discard;
    } else if (Instruction == 24) {
        float alpha = Radius.x > 0.0 ? ralpha(Size, FragCoord, Radius, 1.5) : 1.0;
        vec4 color = Colors;
        color += mix(NOISE, -NOISE, fract(sin(dot(FragCoord.xy, vec2(12.9898, 78.233))) * 43758.5453));
        fragColor = vec4(color.rgb, color.a * alpha);
        if (fragColor.a == 0.0) discard;
    } else if (Instruction == 25) {
        vec2 center = Size * 0.5;
        float dist = rdist(center - (FragCoord.xy * Size), center - 1.0, Radius);
        float inner = 1.0 - (Thickness - 1.5);
        float alpha = Radius.x > 0.0
                ? smoothstep(inner - 3.0, inner - 1.5, dist) * (1.0 - smoothstep(-0.5, 1.0, dist))
                : step(inner, dist);
        vec4 color = Colors;
        color += mix(NOISE, -NOISE, fract(sin(dot(FragCoord.xy, vec2(12.9898, 78.233))) * 43758.5453));
        fragColor = vec4(color.rgb, color.a * alpha);
        if (fragColor.a == 0.0) discard;
    } else if (Instruction >= 0 && Instruction <= 1) {
        if (Type >= 256) {
            fragColor = vec4(Colors.rgb, Colors.a * sharpText(Type - 256));
            return;
        }

        float dist = median(getSample(Type, TexCoord).rgb) - 0.5;
        vec2 h = vec2(dFdx(TexCoord.x), dFdy(TexCoord.y)) * textureSize(Sampler0, 0);
        float pixels = Range * inversesqrt(h.x * h.x + h.y * h.y);
        float alpha = smoothstep(-0.5, 0.5, dist * pixels);
        vec4 color = vec4(Colors.rgb, Colors.a * alpha);

        fragColor = color;
    } else if (Instruction >= 2 && Instruction <= 3) {
        float alpha = ralpha(Size, FragCoord, Radius, 1.5);

        vec4 color = Colors;
        color += mix(NOISE, -NOISE, fract(sin(dot(FragCoord.xy, vec2(12.9898, 78.233))) * 43758.5453));

        vec4 colors = vec4(1.0, 1.0, 1.0, alpha) * texture(Sampler11, TexCoord) * color;

        if (colors.a == 0.0) {
            discard;
        }

        fragColor = colors;
    } else if (Instruction >= 4 && Instruction <= 5) {
        bool exact = TexCoord.x >= 60.0;
        float alpha = exact && Radius.x <= 0.0 ? 1.0 : ralpha(Size, FragCoord, Radius, 1.5);
        vec4 sampled;
        if (exact) {
            int samplerIndex = int(floor((TexCoord.x - 64.0) * 0.5));
            float base = 64.0 + float(samplerIndex) * 2.0;
            sampled = getSample(samplerIndex, vec2(TexCoord.x - base, TexCoord.y - 4.0));
        } else if (TexCoord.x >= 20.0) {
            int samplerIndex = int(floor((TexCoord.x - 20.0) * 0.5));
            float base = 20.0 + float(samplerIndex) * 2.0;
            sampled = getSample(samplerIndex, vec2(TexCoord.x - base, TexCoord.y - 4.0));
        } else {
            sampled = texture(Sampler12, TexCoord - vec2(4.0));
        }
        vec4 colors = vec4(1.0, 1.0, 1.0, alpha) * sampled * Colors;

        if (colors.a == 0.0) {
            discard;
        }

        fragColor = colors;
    } else if (Instruction >= 30.0 && Instruction <= 31.0) {
        float alpha = ralpha(Size, FragCoord, Radius, 1.5);

        vec2 uv = TexCoord - vec2(30.0);
        vec4 sampled = texture(Sampler13, uv);

        vec4 color = sampled * Colors;
        color.a *= alpha;

        fragColor = color;
    } else if (Instruction == 7) {
        float alpha = ralpha(Size, FragCoord, Radius, 1.5);

        vec4 color = Colors;
        color += mix(NOISE, -NOISE, fract(sin(dot(FragCoord.xy, vec2(12.9898, 78.233))) * 43758.5453));

        fragColor = vec4(color.rgb, color.a * alpha);
    } else if (Instruction == 8) {
        vec2 center = Size * 0.5;
        float dist = rdist(center - (FragCoord.xy * Size), center - 1.0, Radius);
        float alpha = smoothstep(1.0 - Thickness - 3.0,
                                 1.0 - Thickness - 1.5, dist);
        alpha *= 1.0 - smoothstep(1.0 - 1.5, 1.0, dist);

        vec4 color = vec4(Colors.rgb, Colors.a * alpha);

        fragColor = color;
    } else if (Instruction == 9) {
        vec2 multiplier = Thickness * sceneTexel;

        // Pixels of the quarter-size scene are already averaged, so a sparse 5x5 grid without corners covers the same disc.
        if (float(textureSize(Sampler10, 0).x) * sceneTexel.x < 0.5) {
            vec2 cell = multiplier * 0.32;
            vec3 sum = vec3(0.0);
            for (int x = -2; x <= 2; x++) {
                for (int y = -2; y <= 2; y++) {
                    if (abs(x * y) < 4) sum += texture(Sampler10, TexCoord + vec2(x, y) * cell).rgb;
                }
            }
            fragColor = vec4(sum / 21.0, 1.0) * Colors;
            fragColor.a *= ralpha(Size, FragCoord, Radius, 1.5);
            return;
        }

        vec3 average = texture(Sampler10, TexCoord).rgb;
        for (float d = 0.0; d < DPI; d += STEP) {
            for (float i = 0.2; i <= 1.0; i += 0.2) {
                average += texture(Sampler10, TexCoord + vec2(cos(d), sin(d)) * multiplier * i).rgb;
            }
        }
        average /= 80.0;

        vec4 color = vec4(average, 1.0) * Colors;

        color.a *= ralpha(Size, FragCoord, Radius, 1.5);

        fragColor = color;
    } else if (Instruction == 11) {
        float alpha = Colors.a * ralpha(Size, FragCoord, Radius, 1.5);
        if (alpha <= 0.0) discard;

        vec2 stepSize = vec2(Thickness * 0.25) * sceneTexel;
        vec3 average = texture(Sampler10, TexCoord).rgb * 0.125;
        average += (texture(Sampler10, TexCoord + stepSize * vec2(-1.0, -1.0)).rgb
                  + texture(Sampler10, TexCoord + stepSize * vec2(1.0, -1.0)).rgb
                  + texture(Sampler10, TexCoord + stepSize * vec2(-1.0, 1.0)).rgb
                  + texture(Sampler10, TexCoord + stepSize * vec2(1.0, 1.0)).rgb) * 0.125;
        average += (texture(Sampler10, TexCoord + stepSize * vec2(-2.0, 0.0)).rgb
                  + texture(Sampler10, TexCoord + stepSize * vec2(2.0, 0.0)).rgb
                  + texture(Sampler10, TexCoord + stepSize * vec2(0.0, -2.0)).rgb
                  + texture(Sampler10, TexCoord + stepSize * vec2(0.0, 2.0)).rgb) * 0.0625;
        average += (texture(Sampler10, TexCoord + stepSize * vec2(-2.0, -2.0)).rgb
                  + texture(Sampler10, TexCoord + stepSize * vec2(2.0, -2.0)).rgb
                  + texture(Sampler10, TexCoord + stepSize * vec2(-2.0, 2.0)).rgb
                  + texture(Sampler10, TexCoord + stepSize * vec2(2.0, 2.0)).rgb) * 0.03125;

        fragColor = vec4(average * Colors.rgb, alpha);
    } else if (Instruction >= 13 && Instruction <= 15) {
        fragColor = prismGlass();
    } else if (Instruction == 16) {
        fragColor = amberPanel();
    } else if (Instruction == 17) {
        fragColor = voltPanel();
    } else if (Instruction == 18 || Instruction == 19 || Instruction == 21 || Instruction == 22) {
        fragColor = nebulaPanel();
    } else if (Instruction == 20) {
        fragColor = liquidGlass();
    } else if (Instruction == 12) {
        vec2 center = Size * 0.5;
        float distance = rdist(center - FragCoord * Size, center - vec2(Thickness), Radius);
        float falloff = max(distance, 0.0) / max(Thickness, 0.001);
        float alpha = exp(-4.5 * falloff * falloff) * (1.0 - smoothstep(0.8, 1.0, falloff));
        fragColor = vec4(Colors.rgb, Colors.a * alpha * 0.35);
    } else if (Instruction == 10) {
        vec2 p = (FragCoord - 0.5) * Size;
        float stroke = max(Radius.x, 0.75);
        float radius = min(Size.x, Size.y) * 0.5 - stroke * 0.5 - 0.35;
        float radialDistance = abs(length(p) - radius);
        float radialAa = max(fwidth(radialDistance), 0.35);
        float ring = 1.0 - smoothstep(stroke * 0.5 - radialAa,
                                     stroke * 0.5 + radialAa, radialDistance);

        float progress = clamp(Thickness, 0.0, 1.0);
        float angle = atan(p.x, -p.y);
        float turn = mod(angle + DPI, DPI) / DPI;
        float angularAa = max(fwidth(turn), 0.0025);
        float body = progress >= 0.999
                ? ring
                : ring * (1.0 - smoothstep(progress - angularAa,
                                           progress + angularAa, turn));

        float alpha = body;
        if (progress > 0.001 && progress < 0.999) {
            float endAngle = progress * DPI;
            vec2 startPoint = vec2(0.0, -radius);
            vec2 endPoint = vec2(sin(endAngle), -cos(endAngle)) * radius;
            float capRadius = stroke * 0.5;
            float startCap = 1.0 - smoothstep(capRadius - radialAa,
                                             capRadius + radialAa, length(p - startPoint));
            float endCap = 1.0 - smoothstep(capRadius - radialAa,
                                           capRadius + radialAa, length(p - endPoint));
            alpha = max(alpha, max(startCap, endCap));
        }

        fragColor = vec4(Colors.rgb, Colors.a * alpha);
    }
}
