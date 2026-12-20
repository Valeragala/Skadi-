#version 330 core
layout(location=0) in vec2 Position;
layout(std140) uniform Projection { mat4 ProjMat; };
layout(std140) uniform FieldUniforms {
    mat4 Model;
    vec4 A, B, Pulse, Style, Lag, Bounds;
};
out vec2 point;
flat out vec2 drift;
out vec2 uvScale;
flat out mat4 clipToLocal;
void main() {
    vec3 center = Model[3].xyz;
    vec3 up = normalize(Model[1].xyz);
    vec3 eye = Lag.w > .5 ? vec3(0,0,1) : normalize(-center);
    vec3 side = cross(up,eye);
    if(dot(side,side)<.00001) side=cross(up,vec3(0,0,1));
    if(dot(side,side)<.00001) side=cross(up,vec3(1,0,0));
    side=normalize(side);
    // Keep the height axis in world space. Only tip the field when looking nearly
    // straight down/up, where a vertical plane would disappear edge-on.
    float overhead=smoothstep(.72,.99,abs(dot(up,eye)));
    vec3 vertical=normalize(mix(up,cross(eye,side),overhead));
    float unit=length(Model[1].xyz);
    vec2 extent=unit*vec2(max(Bounds.x*2.5,Style.x),max(Style.x,Bounds.x*.85));
    extent=max(extent,vec2(.05*unit));
    extent.y=mix(extent.y,extent.x*.62,overhead);
    point=Position*.88;
    vec3 position=center+side*(point.x*extent.x)+vertical*(point.y*extent.y);
    gl_Position=ProjMat*vec4(position,1.);
    uvScale=.5*vec2(ProjMat[0][0],ProjMat[1][1])*extent/max(gl_Position.w,.001);
    vec3 velocity=mat3(Model)*Lag.xyz;
    drift=clamp(vec2(dot(velocity,side),dot(velocity,vertical))/extent,vec2(-.29),vec2(.29));
    clipToLocal=inverse(ProjMat*Model);
}
