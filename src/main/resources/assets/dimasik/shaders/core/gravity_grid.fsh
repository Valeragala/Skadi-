#version 330

layout(std140) uniform GravityGrid {
    vec4 ResolutionAlphaSpacing;
    vec4 AccentTop;
    vec4 AccentBottom;
    vec4 ActiveGuides;
};

in vec2 TexCoord;
out vec4 fragColor;

float line(float distance, float halfWidth) {
    return 1.0 - smoothstep(max(0.0, halfWidth - 0.45), halfWidth + 0.45, distance);
}

float gridDistance(vec2 fromCenter, float spacing) {
    vec2 distance = abs(fract(fromCenter / spacing + 0.5) - 0.5) * spacing;
    return min(distance.x, distance.y);
}

void main() {
    vec2 resolution = ResolutionAlphaSpacing.xy;
    vec2 pixel = vec2(TexCoord.x * resolution.x, (1.0 - TexCoord.y) * resolution.y);
    vec2 fromCenter = pixel - resolution * 0.5;
    float spacing = ResolutionAlphaSpacing.w;
    float minor = line(gridDistance(fromCenter, spacing), 0.65) * 0.16;
    float major = line(gridDistance(fromCenter, spacing * 4.0), 0.85) * 0.32;
    float center = line(min(abs(fromCenter.x), abs(fromCenter.y)), 0.95) * 0.52;
    vec2 toBorder = min(pixel, resolution - pixel);
    float border = line(min(toBorder.x, toBorder.y), 1.0) * 0.40;
    float grid = max(max(minor, major), max(center, border));

    float vertical = ActiveGuides.x >= 0.0 ? abs(pixel.x - ActiveGuides.x) : 1e6;
    float horizontal = ActiveGuides.y >= 0.0 ? abs(pixel.y - ActiveGuides.y) : 1e6;
    float activeDistance = min(vertical, horizontal);
    float active = line(activeDistance, 1.35);
    float activeOutline = line(activeDistance, 2.25) * 0.78;
    vec3 theme = mix(AccentTop.rgb, AccentBottom.rgb, pixel.y / resolution.y);
    vec3 gridColor = mix(vec3(0.86, 0.91, 0.97), theme, 0.30);
    vec3 color = mix(gridColor, vec3(0.10, 0.15, 0.21), activeOutline);
    color = mix(color, vec3(0.53, 0.86, 1.0), active);
    fragColor = vec4(color, max(grid, max(active * 0.96, activeOutline)) * ResolutionAlphaSpacing.z);
}
