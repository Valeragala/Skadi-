#version 330

in vec2 TexCoord;

uniform sampler2D Sampler0;

out vec4 fragColor;

// Four bilinear taps average the 4x4 block of the full-size scene under this pixel.
void main() {
    vec2 texel = 1.0 / vec2(textureSize(Sampler0, 0));
    vec3 sum = texture(Sampler0, TexCoord + texel * vec2(-1.0, -1.0)).rgb
             + texture(Sampler0, TexCoord + texel * vec2(1.0, -1.0)).rgb
             + texture(Sampler0, TexCoord + texel * vec2(-1.0, 1.0)).rgb
             + texture(Sampler0, TexCoord + texel * vec2(1.0, 1.0)).rgb;
    fragColor = vec4(sum * 0.25, 1.0);
}
