#version 330

uniform sampler2D Sampler0;
// Full scene depth including water and glass. The pass itself is tested against the depth without them.
uniform sampler2D SceneDepth;

in vec2 texCoord;
in vec4 vertexColor;

out vec4 fragColor;

void main() {
    vec4 sampled = texture(Sampler0, texCoord);
    float alpha = sampled.a * vertexColor.a;
    // Depth is reversed: a larger value is closer to the camera.
    if (gl_FragCoord.z < texelFetch(SceneDepth, ivec2(gl_FragCoord.xy), 0).r) alpha *= 0.45;
    if (alpha <= 0.001) discard;
    fragColor = vec4(sampled.rgb * vertexColor.rgb * alpha, alpha);
}
