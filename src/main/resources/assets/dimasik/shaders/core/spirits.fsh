#version 330
uniform sampler2D Sampler0;
in vec2 uv; in vec4 color; out vec4 fragColor;
void main() { vec4 value = texture(Sampler0, uv) * color; fragColor = vec4(value.rgb * value.a, value.a); }
