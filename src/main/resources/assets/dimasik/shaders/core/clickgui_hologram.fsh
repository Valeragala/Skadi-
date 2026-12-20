#version 330

uniform sampler2D Sampler0;

in vec2 texCoord;
in vec4 vertexColor;

out vec4 fragColor;

// Снимок меню хранит цвет, уже умноженный на прозрачность.
// Координата больше единицы — сплошной цвет без снимка: кромки осколков, блики, искры.
void main() {
    vec4 color = texCoord.x > 1.5 ? vertexColor : texture(Sampler0, texCoord) * vertexColor;
    if (max(color.a, max(color.r, max(color.g, color.b))) <= 0.002) discard;
    fragColor = color;
}
