#version 330 core

layout(location = 0) in vec3 Position;
layout(location = 1) in vec3 Normal;

out vec3 v_Normal;
out vec3 v_FragPos;


layout(std140) uniform Projection { mat4 ProjMat; };


layout(std140) uniform TorusUniforms {
    mat4 ModelViewMat;
    vec4 CameraFreq;
    vec4 Fade;
};
#define CamPos CameraFreq.xyz
#define Freq CameraFreq.w
#define Opacity Fade.x

void main() {
    v_FragPos = vec3(ModelViewMat * vec4(Position, 1.0));
    v_Normal = mat3(transpose(inverse(ModelViewMat))) * Normal;
    gl_Position = ProjMat * vec4(v_FragPos, 1.0);
}
