#version 330 core
layout(std140) uniform FieldUniforms {
    mat4 Model;
    vec4 A, B, Pulse, Style, Lag, Bounds;
};
in vec2 point;
flat in vec2 drift;
in vec2 uvScale;
flat in mat4 clipToLocal;
uniform sampler2D SceneDepth;
uniform sampler2D Tex0;
out vec4 FragColor;
#define time B.w
#define hit Pulse.z
#define power Style.z
float aa, size;
vec2 uv;
vec3 light;
float coverage;
vec2 dir(float a) { return vec2(cos(a),sin(a)); }
mat2 rot(float a) { vec2 v=dir(a); return mat2(v,vec2(-v.y,v.x)); }
float hash(vec2 p) {
    vec3 q=fract(p.xyx*vec3(.1031,.1030,.0973));
    q+=dot(q,q.yzx+33.33);
    return fract((q.x+q.y)*q.z);
}
float noise2(vec2 p) {
    vec2 i=floor(p), f=fract(p);
    f=f*f*(3.-2.*f);
    return mix(mix(hash(i),hash(i+vec2(1,0)),f.x),
               mix(hash(i+vec2(0,1)),hash(i+1.),f.x),f.y);
}
float cloud(vec2 p) {
    return .57*noise2(p)+.29*noise2(rot(.73)*p*2.1)+.14*noise2(p*4.5);
}
float mask(float d) { return 1.-smoothstep(-aa,aa,d); }
float halo(float d,float r) { return exp(-abs(d)/max(aa,r)); }
float merge(float a,float b,float k) {
    float h=max(k-abs(a-b),0.);
    return min(a,b)-h*h*.25/k;
}
float segment(vec2 p,vec2 a,vec2 b) {
    vec2 v=b-a;
    return length(p-a-v*clamp(dot(p-a,v)/max(dot(v,v),.00001),0.,1.));
}
vec3 theme(float f) { return mix(A.rgb,B.rgb,.5+.5*sin(f)); }
vec3 film(float x) { return .56+.44*cos(x+vec3(0,2.1,4.2)); }
vec3 scene(vec2 delta) { return texture(Tex0,uv+uvScale*delta).rgb; }
void layer(vec3 c,float a) {
    a=clamp(a,0.,1.);
    light=mix(light,c,a);
    coverage+=a*(1.-coverage);
}
void neon(float d,float width,vec3 c) {
    layer(c*1.4,halo(d,width)*.64*power);
    layer(c+vec3(.62),mask(abs(d)-.0018));
}
void drops(vec2 p,bool bubble) {
    float field=2.;
    vec2 local=vec2(0.);
    float radius=.05;
    for(int i=0;i<11;i++) {
        float k=float(i), seed=hash(vec2(k,31));
        float f=fract(time*(.12+.09*seed)+k*.382);
        if(bubble) f=fract(.105*time+k*.618+seed*.12);
        float side=mod(k,2.)*2.-1.;
        float wave=sin(time*1.75+k*4.+f*4.);
        vec2 pos=vec2(side*(.225+.102*wave+.065*seed),1.3*f-.65);
        if(bubble) pos.x=side*(.265+.115*cos(k*2.+time*1.12)+.045*sin(f*7.));
        float r=(.042+.048*seed)*size*smoothstep(0.,.13,min(f,1.-f));
        if(r<.001) continue;
        vec2 q=p-pos;
        q.x*=1.+.06*sin(4.*time+k);
        q.y*=1.+.09*wave;
        if(bubble && hit>.02) {
            float ring=length(q)-r*(2.-hit);
            layer(film(k+time),hit*halo(ring,.006)*power);
            r*=1.-smoothstep(.02,.5,hit);
            if(r<.003) continue;
        }
        float d=length(q)-r;
        if(!bubble && hit>.01) {
            r*=1.-.82*hit;
            d=length(q)-r;
            vec2 origin=q;
            for(int j=0;j<3;j++) {
                vec2 fragment=origin-dir(k+float(j)*2.094)*hit*.105;
                float part=length(fragment)-.021*hit;
                if(part<d) { d=part; q=fragment; r=.021*hit; }
            }
        }
        if(d<field) { local=q; radius=max(r,.008); }
        field=merge(field,d,.032);
    }
    if(field>.09) return;
    vec2 n=local/radius;
    float edge=halo(field,.009);
    float shine=halo(length(n-vec2(-.35,.51)),.17);
    vec3 tint=theme(p.y*7.+time);
    layer(tint,halo(field,.026)*.46*power);
    if(bubble) {
        vec3 iridescence=film(8.*length(n)+n.y*3.+time*1.3);
        vec3 lens=scene(-local*.42+.013*n*edge);
        layer(mix(lens,iridescence,.11+.62*edge)+shine*2.+edge*power*.37,mask(field));
    } else {
        float swirl=atan(n.y,n.x+.000001)+length(n)*5.-time*1.8;
        float arm=pow(.5+.5*cos(2.*swirl),5.);
        float star=step(.958,hash(floor(n*12.+time*.4)));
        vec3 galaxy=tint*(.07+arm*.52)+star*.8+shine;
        layer(galaxy+scene(local*.6)*.09+edge*(tint+.32)*power,mask(field));
    }
}
void venom(vec2 p) {
    float d=1.;
    vec2 last=vec2(0.);
    for(int i=0;i<=12;i++) {
        float a=float(i)*.523599;
        float pull=.5+.5*sin(time*2.6+3.*a);
        vec2 pos=dir(a+time*.45)*vec2(.208,.47)+drift*pull;
        pos+=dir(a+time*.45)*(.13*pow(pull,5.)+.04*hit);
        if(i>0) d=merge(d,segment(p,last,pos)-.009*size,.035);
        d=merge(d,length(p-pos)-(.038+.03*pull)*size,.045);
        last=pos;
    }
    if(d>.08) return;
    float vein=halo(noise2(p*33.+time)-.5,.06);
    vec3 c=theme(time+6.*p.y);
    layer(c,halo(d,.022)*.52*power);
    layer(c*(.12+.36*halo(d+.015,.008)+vein*(.22+hit*1.6))
        +(c+.45)*halo(d,.005)*power,mask(d));
}
// Depth belongs to the visible scene, not to a particular entity. Restrict
// samples to the interpolated target volume, including room for moving limbs.
float targetAt(vec2 coord) {
    if(Bounds.z<.5 || any(lessThan(coord,vec2(0))) || any(greaterThan(coord,vec2(1)))) return 0.;
    // Unproject the sampled texel center even for displaced and quantized UVs.
    vec2 resolution=vec2(textureSize(SceneDepth,0));
    coord=(floor(coord*resolution)+.5)/resolution;
    float depth=texture(SceneDepth,coord).r;
    if(depth<=0.) return 0.;
    float z=Bounds.w>.5 ? depth : depth*2.-1.;
    vec4 local=clipToLocal*vec4(coord*2.-1.,z,1.);
    if(abs(local.w)<.000001) return 0.;
    vec3 pos=local.xyz/local.w;
    float radius=max(Bounds.x*.91,.12);
    float lateral=1.-smoothstep(radius,radius*1.28,length(pos.xz));
    float height=1.-smoothstep(Style.x*.505,Style.x*.54,abs(pos.y));
    // A supporting block at foot level is inside the horizontal search radius.
    float aboveFloor=smoothstep(-.499*Style.x,-.491*Style.x,pos.y);
    return lateral*height*aboveFloor;
}
void mirage(vec2 p) {
    for(int i=3;i>0;i--) {
        float k=float(i);
        vec2 off=drift*.68+vec2(.046*sin(time*1.5+k*.48),.012*cos(time+k));
        off*=k*size*(1.+.28*hit);
        off.x+=.011*sin(p.y*40.+time*6.+k);
        float echo=targetAt(uv-uvScale*off);
        float scan=.72+.28*sin(236.*p.y+time*7.);
        vec3 tint=theme(k*2.+time);
        layer(scene(-off)*.74+tint*.55,echo*scan*(.74-.11*k));
        layer(tint,echo*power*.16);
    }
}
void rift(vec2 p) {
    for(int i=0;i<3;i++) {
        float k=float(i);
        vec2 q=rot(-.26+.17*k)*(p-vec2(i==1?-.31:.29,k*.37-.39));
        q.x+=.05*(noise2(vec2(q.y*19.,k+time*.57))-.5);
        float d=abs(q.x)-(.041+.024*hit)*size*(1.-pow(abs(q.y)/.255,2.));
        vec3 c=theme(q.y*11.+time+k);
        float dust=cloud(q*vec2(25.,8.)-time*.73);
        float stars=step(.975,hash(floor(q*125.)));
        layer(c*pow(dust,3.)*2.5+stars+vec3(.028,.009,.08),mask(d));
        neon(d,.022,c);
    }
}
void ink(vec2 p) {
    vec2 q=vec2(abs(p.x)-.265,p.y);
    vec2 flow=vec2(q.x*6.,q.y*4.-time*.53);
    vec2 warp=vec2(cloud(flow),cloud(flow+4.5));
    float dye=cloud(flow*1.4+warp*4.+vec2(p.x*2.6,time*.19));
    float a=length(q/vec2(.197*size,.55))+(dye-.5)*1.7-hit*.14;
    vec3 c=theme(8.*dye+time);
    layer(c*(.2+.83*dye)+.24*power*halo(a-.72,.08),1.-smoothstep(.36,1.09,a));
    layer(c,halo(a-1.,.045)*.6*power);
}
void butterflies(vec2 p) {
    for(int i=0;i<7;i++) {
        float k=float(i), a=k*.8976+time*.68;
        vec2 pos=dir(a)*vec2(.335,.53)*(1.+.25*hit);
        pos.y+=.054*sin(time*2.7+k);
        vec2 q=rot(.54*sin(a*3.)+.36)*(p-pos);
        q.x=abs(q.x)/(.36+.64*abs(sin(time*6.+k)));
        q/=size;
        if(length(q)>.16) continue;
        vec2 upper=rot(-.73)*(q-vec2(.053,.033));
        vec2 lower=rot(.58)*(q-vec2(.042,-.036));
        float d=min(length(upper*vec2(.63,1.))-.036,length(lower*vec2(.76,1.))-.028);
        float veins=halo(sin(atan(q.y,q.x+.000001)*12.+length(q)*31.),.17);
        vec3 c=mix(theme(k),film(q.x*37.+q.y*22.+time+k),.66);
        layer(c,halo(d,.017)*.48*power);
        layer(c*(.73+.65*veins)+.54*halo(d,.004),mask(d)*.88);
        layer(c+.54,mask(max(q.x-.004,abs(q.y)-.036)));
    }
}
void fracture(vec2 p) {
    vec2 grid=p*6./size;
    float first=9.,second=9.;
    vec2 cell=vec2(0.);
    for(int y=-1;y<=1;y++) for(int x=-1;x<=1;x++) {
        vec2 id=floor(grid)+vec2(x,y);
        vec2 v=id+.5+.36*dir(hash(id)*6.28+time*.35)-grid;
        float d=dot(v,v);
        if(d<first) { second=first; first=d; cell=id; }
        else second=min(second,d);
    }
    float r=length(p*vec2(1.56,1.));
    float band=smoothstep(.21,.4,r)*(1.-smoothstep(.44+.09*hit,.69,r));
    float crack=(second-first)*.08;
    vec2 offset=dir(hash(cell)*6.28)*(.024+.048*hit);
    layer(scene(offset)+theme(cell.x)*.12,.66*band);
    layer(theme(cell.y+time)+.55,band*power*halo(crack,.004));
}
void corruption(vec2 p) {
    float cell=.033*size;
    vec2 id=floor(p/cell);
    float seed=hash(id);
    float phase=fract(seed+time*.48);
    vec2 off=vec2(sign(p.x)*(.34+.13*hit),.18)*phase*phase;
    vec2 q=(id+.5)*cell-off;
    float source=targetAt(uv+uvScale*(q-p));
    // Keep the particles visible when the depth buffer does not contain the
    // target, for example when another renderer uses a separate depth pass.
    float cloudMask=1.-smoothstep(.28,.52,length(q*vec2(1.6,1.)));
    source=max(source,cloudMask*.65);
    float block=max(abs(p.x-(id.x+.5)*cell),abs(p.y-(id.y+.5)*cell));
    float pixels=mask(block-cell*(.51-.27*phase));
    vec3 c=theme(seed*9.+time);
    layer(scene(q-p)*.64+c*(.42+power*phase),pixels*source*(1.-phase*phase));
}
void flares(vec2 p) {
    vec2 q=p*vec2(1.74,1.);
    float a=atan(q.y,q.x+.000001);
    float r=length(q);
    float fire=noise2(q*12.-time*1.7);
    float base=.455+.044*(fire-.5);
    float ridge=r-base;
    vec3 hot=mix(theme(a*2.+time),vec3(1.,.33,.045),.58);
    layer(hot,halo(ridge,.049*size)*power);
    for(int i=0;i<7;i++) {
        float k=float(i);
        float age=fract(time*.4+k*.38);
        float extent=(.10+.13*sin(age*3.14159)+.09*hit)*size;
        vec2 foot=dir(k*.8976+time*.29)*.43;
        float d=length(q-foot)-extent+.072*(fire-.5);
        float intensity=smoothstep(-.032,.053,ridge)*sin(age*3.14159);
        layer(hot,halo(d,.025)*intensity*power);
        layer(vec3(1.,.91,.56),halo(d,.006)*intensity);
    }
    layer(vec3(1.,.87,.59),halo(ridge,.007));
}
void main() {
    aa=max(.00065,fwidth(point.x)*.75);
    uv=gl_FragCoord.xy/vec2(textureSize(SceneDepth,0));
    if(Bounds.z<.5) uv=gl_FragCoord.xy/vec2(textureSize(Tex0,0));
    light=vec3(0.);
    coverage=0.;
    size=.52+.48*Style.y;
    vec2 p=point/(.87+.13*Pulse.y);
    int mode=int(Pulse.x+.5);
    float target=targetAt(uv);
    if(Bounds.z>.5 && Bounds.y>.5 && texture(SceneDepth,uv).r>gl_FragCoord.z
            && (Style.w<.5 || target<.05)) discard;
    if(mode<=1) drops(p,mode==1);
    else if(mode==2) venom(p);
    else if(mode==3) mirage(p);
    else if(mode==4) rift(p);
    else if(mode==5) ink(p);
    else if(mode==6) butterflies(p);
    else if(mode==7) fracture(p);
    else if(mode==8) corruption(p);
    else flares(p);
    if(Style.w<.5) coverage*=1.-target;
    coverage*=1.-smoothstep(.765,.875,max(abs(point.x),abs(point.y)));
    if(coverage<.003) discard;
    vec3 color=light/max(coverage,.003);
    FragColor=vec4(mix(color,vec3(1.,.2,.17),Pulse.w*.38),coverage*A.w*Pulse.y);
}
