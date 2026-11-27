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
    vec2 stepSize = radius / vec2(textureSize(Sampler10, 0));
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

void main() {
    if (Instruction >= 0 && Instruction <= 1) {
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
        float alpha = ralpha(Size, FragCoord, Radius, 1.5);
        vec4 sampled;
        if (TexCoord.x >= 20.0) {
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
        vec2 multiplier = Thickness / textureSize(Sampler10, 0);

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

        vec2 stepSize = vec2(Thickness * 0.25) / vec2(textureSize(Sampler10, 0));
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
