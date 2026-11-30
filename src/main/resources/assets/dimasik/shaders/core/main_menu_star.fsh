#version 330

in vec2 FragCoord;
in vec2 Size;
in float Clock;
in float Fade;
in vec3 Tint;
in float Ring;
in vec4 Pose;

out vec4 fragColor;

// star shape (2d distance estimate): n = sides, r = radius, i = inset
float starDistance(vec2 p, float n, float r, float i) {
    float rep = floor(-atan(p.x, p.y) * (n / 6.28) + 0.5) / (n / 6.28);
    float c = cos(rep);
    float s = -sin(rep);
    p = mat2(c, s, -s, c) * p;
    float a = (i + 1.0) * 3.14 / n;
    c = cos(a);
    s = -sin(a);
    p = mat2(c, s, -s, c) * vec2(-abs(p.x), p.y - r);
    return length(max(vec2(0.0), p));
}

// star with blinking eyes
float starGuy(vec2 p, float n, float r, float i, vec2 look) {
    float blink = pow(abs(fract(0.1 * Clock - 0.1) - 0.5) * 2.0, 72.0);
    vec2 eye = p + look;
    float eyes = -length(vec2(
        min(0.0, -abs(abs(eye.x) - r * 0.2) + r * blink * 0.1),
        min(0.0, -abs(eye.y) + r * (1.0 - blink) * 0.1)
    )) + r * 0.13;
    return max(starDistance(p, n, r, i), eyes);
}

void main() {
    vec2 frag = FragCoord * Size;
    vec2 p = (frag - Size * 0.5) / Size.y;
    float t = 0.7 * Clock;

    // position relative to the star centre (Pose.x = 0.8 is the original menu spot)
    vec2 rel = vec2(p.x, (frag.y - Size.y * Pose.x) / Size.y);

    // bob up and down, then scale + spin the whole star about its centre
    vec2 p2 = rel;
    p2.y += 0.025 * sin(4.0 * t);
    p2 /= max(Pose.y, 0.001);
    float c = cos(Pose.w);
    float s = sin(Pose.w);
    p2 = mat2(c, s, -s, c) * p2;

    // warping (pinned inversion)
    p2 = p2 / dot(p2, p2) - 0.17 * vec2(sin(Clock), cos(4.0 * t));
    p2 = p2 / dot(p2, p2);

    vec2 look = 0.01 * vec2(cos(0.71 * Clock * 2.0), sin(0.44 * Clock));
    // inset follows the star so its shape stays the same wherever it is
    float inset = 0.85 - length(rel / max(Pose.y, 0.001) + vec2(0.0, 0.3));
    float star = starGuy(p2, 5.0, 0.15, inset, look);

    vec3 col = mix(vec3(1.0), vec3(0.0), clamp(star / 0.01, 0.0, 1.0))
        + (4.5 + Pose.z) * Tint * (1.0 - pow(star, 0.1));

    // shockwave ring when the star lands in the menu
    if (Ring >= 0.0 && Ring < 1.0) {
        float d = length(rel);
        float radius = 0.13 + 0.6 * Ring;
        float width = 0.01 + 0.035 * Ring;
        float ring = exp(-pow((d - radius) / width, 2.0)) * pow(1.0 - Ring, 1.6);
        col += ring * (Tint * 2.5 + vec3(0.3));
    }

    fragColor = vec4(col, Fade);
}
