#version 330

#moj_import <dimasik:defaults.glsl>

in vec3 Position;
in vec4 Color;
in vec2 UV0;
in ivec2 UV1;
in ivec2 UV2;

out float Instruction;
out float Thickness;
out float Range;
flat out int Type;
out vec4 Colors;
out vec4 Radius;
out vec2 FragCoord;
out vec2 TexCoord;
out vec2 Size;

void main() {
    FragCoord = rvertexcoord(gl_VertexID);
    Colors = Color;
    Size = vec2(UV2);
    Thickness = UV0.x;
    Instruction = UV0.y;

    gl_Position = vec4(Position, 1.0);

    if (Instruction == 9 || Instruction == 11 || (Instruction >= 13 && Instruction <= 15) || Instruction == 19 || Instruction == 20) {
        TexCoord = gl_Position.xy * 0.5 + 0.5;
    } else {
        TexCoord = UV0;
    }

    if (Instruction >= 0 && Instruction <= 1) {
        Range = UV1.x;
        Type = UV1.y;
    } else {
        uint xy = uint(UV1.x) & 0xFFFFu;
        uint zw = uint(UV1.y) & 0xFFFFu;

        Radius = vec4(
            float(xy & 0xFFu),
            float((xy >> 8u) & 0xFFu),
            float(zw & 0xFFu),
            float((zw >> 8u) & 0xFFu)
        );

        // Exact shapes and textures of HudBatch carry size in 1/8 and radius in 1/64 of a pixel.
        bool exactTexture = Instruction >= 4 && Instruction <= 5 && UV0.x >= 60.0;
        if (Instruction == 24 || Instruction == 25 || exactTexture) {
            Size /= 8.0;
            Radius = vec4(float(UV1.x) / 64.0);
        }

        if (Instruction == 25) {
            Thickness = float(UV1.y) / 64.0;
        }
    }
}
