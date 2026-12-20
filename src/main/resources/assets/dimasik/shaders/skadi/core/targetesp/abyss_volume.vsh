#version 330 core
layout(location=0) in vec2 Position;
layout(std140) uniform Projection { mat4 ProjMat; };
layout(std140) uniform FieldUniforms {
    mat4 Model;
    vec4 A, B, Pulse, Style, Lag, Bounds;
};
flat out mat4 clipToLocal;
flat out mat4 localToClip;

void main() {
    localToClip=ProjMat*Model;
    clipToLocal=inverse(localToClip);
    // Rasterize only the projected bounds. The fragment shader intersects actual
    // ellipsoids in target-local space, including in the orthographic GUI preview.
    vec3 extent=vec3(max(Bounds.x*2.5,Style.x),max(Style.x,Bounds.x*.85),
                     max(Bounds.x*2.5,Style.x));
    vec2 lo=vec2(1.), hi=vec2(-1.);
    bool crossesEye=false;
    for(int i=0;i<8;i++) {
        vec3 corner=vec3((i&1)==0 ? -1. : 1.,(i&2)==0 ? -1. : 1.,(i&4)==0 ? -1. : 1.);
        vec4 clip=localToClip*vec4(corner*extent*vec3(.72,.86,.48),1.);
        if(clip.w<=.0001) crossesEye=true;
        else {
            lo=min(lo,clip.xy/clip.w);
            hi=max(hi,clip.xy/clip.w);
        }
    }
    if(crossesEye) { lo=vec2(-1.); hi=vec2(1.); }
    gl_Position=vec4(mix(clamp(lo,-1.,1.),clamp(hi,-1.,1.),Position*.5+.5),0.,1.);
}
