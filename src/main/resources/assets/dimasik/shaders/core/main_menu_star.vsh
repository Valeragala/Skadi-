#version 330

#moj_import <dimasik:defaults.glsl>

layout(std140) uniform StarMenu {
    vec4 ScreenData; // width, height, time, fade
    vec4 TintData;   // rgb tint, landing ring progress (<0 = none)
    vec4 PoseData;   // star centre y (fraction from bottom), scale, extra glow, rotation
};

in vec3 Position;

out vec2 FragCoord;
out vec2 Size;
out float Clock;
out float Fade;
out vec3 Tint;
out float Ring;
out vec4 Pose;

void main() {
    gl_Position = vec4(Position, 1.0);
    FragCoord = rvertexcoord(gl_VertexID).yx;
    Size = ScreenData.xy;
    Clock = ScreenData.z;
    Fade = ScreenData.w;
    Tint = TintData.rgb;
    Ring = TintData.w;
    Pose = PoseData;
}
