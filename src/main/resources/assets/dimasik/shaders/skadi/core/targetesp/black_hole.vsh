#version 330 core
layout(location=0) in vec2 Position;
layout(std140) uniform Projection { mat4 ProjMat; };
layout(std140) uniform HoleUniforms {
    mat4 Model;
    vec4 A, B, Look, Body, Disk, Form, Burst, Flags;
};
flat out mat4 clipToLocal;
flat out mat4 localToClip;
flat out vec3 viewer;

void main() {
    localToClip=ProjMat*Model;
    clipToLocal=inverse(localToClip);
    // Direction from the hole to the camera, perspective or orthographic alike.
    vec4 middle=localToClip[3];
    vec4 near=clipToLocal*vec4(middle.w>.0001 ? middle.xy/middle.w : vec2(0.),1.,1.);
    viewer=normalize(near.xyz/near.w+vec3(0.,.00001,0.));
    // Rasterize only the screen rectangle around the hole's sphere of influence;
    // the fragment shader traces real rays through it.
    float reach=9.*Body.x;
    vec2 lo=vec2(1.), hi=vec2(-1.);
    bool crossesEye=false;
    for(int i=0;i<8;i++) {
        vec3 corner=vec3((i&1)==0 ? -1. : 1.,(i&2)==0 ? -1. : 1.,(i&4)==0 ? -1. : 1.);
        vec4 clip=localToClip*vec4(corner*reach,1.);
        if(clip.w<=.0001) crossesEye=true;
        else {
            lo=min(lo,clip.xy/clip.w);
            hi=max(hi,clip.xy/clip.w);
        }
    }
    if(crossesEye) { lo=vec2(-1.); hi=vec2(1.); }
    gl_Position=vec4(mix(clamp(lo,-1.,1.),clamp(hi,-1.,1.),Position*.5+.5),0.,1.);
}
