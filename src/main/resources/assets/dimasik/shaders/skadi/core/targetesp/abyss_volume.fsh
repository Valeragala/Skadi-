#version 330 core
layout(std140) uniform FieldUniforms {
    mat4 Model;
    vec4 A, B, Pulse, Style, Lag, Bounds;
};
flat in mat4 clipToLocal;
flat in mat4 localToClip;
uniform sampler2D SceneDepth;
uniform sampler2D Tex0;
out vec4 FragColor;

float hash(vec2 p) {
    vec3 q=fract(p.xyx*vec3(.1031,.1030,.0973));
    q+=dot(q,q.yzx+33.33);
    return fract((q.x+q.y)*q.z);
}
vec3 theme(float f) { return mix(A.rgb,B.rgb,.5+.5*sin(f)); }
vec3 origin, ray, surface, normal, spherePoint;
float nearest=1.e20, beadPhase=0., glowAlpha=0.;
vec3 glowColor=vec3(0.);
vec2 uv;
float sceneDistance=1.e20;
bool sceneIsTarget=false;

bool hidden(float distance) {
    if(distance<=sceneDistance+.001) return false;
    if(sceneIsTarget) return Style.w<.5;
    return Bounds.y>.5;
}

void sphere(vec3 center,vec3 radii,float phase) {
    // Analytical ray/ellipsoid intersection: real curved surfaces and mutual
    // occlusion, rather than a sphere painted onto a camera-facing rectangle.
    vec3 o=(origin-center)/radii, d=ray/radii;
    float a=dot(d,d), b=dot(o,d), c=dot(o,o)-1.;
    float discriminant=b*b-a*c;
    float closest=max(0.,-b/a);
    float miss=length(o+d*closest);
    if(miss<1.34 && !hidden(closest)) {
        float halo=exp(-max(miss-1.,0.)*15.)*.18*Style.z;
        glowColor+=theme(phase)*halo;
        glowAlpha+=halo;
    }
    if(discriminant<0.) return;
    float root=sqrt(discriminant);
    float t=(-b-root)/a;
    if(t<0.) t=(-b+root)/a;
    if(t<0. || t>=nearest || hidden(t)) return;
    nearest=t;
    surface=origin+ray*t;
    spherePoint=(surface-center)/radii;
    normal=normalize(spherePoint/radii);
    beadPhase=phase;
}

void main() {
    uv=gl_FragCoord.xy/vec2(textureSize(Tex0,0));
    vec2 ndc=uv*2.-1.;
    // Minecraft uses reversed depth. A midpoint avoids the infinite far plane;
    // two unprojected points also support an orthographic preview camera.
    vec4 nearPoint=clipToLocal*vec4(ndc,1.,1.);
    vec4 midPoint=clipToLocal*vec4(ndc,Bounds.w>.5 ? .5 : 0.,1.);
    origin=nearPoint.xyz/nearPoint.w;
    ray=normalize(midPoint.xyz/midPoint.w-origin);
    if(Bounds.z>.5) {
        float depth=texture(SceneDepth,uv).r;
        if(depth>0.) {
            vec4 local=clipToLocal*vec4(ndc,Bounds.w>.5 ? depth : depth*2.-1.,1.);
            if(abs(local.w)>.000001) {
                vec3 p=local.xyz/local.w;
                sceneDistance=dot(p-origin,ray);
                float radius=max(Bounds.x*.91,.12);
                sceneIsTarget=length(p.xz)<radius*1.28 && abs(p.y)<Style.x*.54 && p.y>-.499*Style.x;
            }
        }
    }
    vec3 extent=vec3(max(Bounds.x*2.5,Style.x),max(Style.x,Bounds.x*.85),max(Bounds.x*2.5,Style.x));
    float presence=.87+.13*Pulse.y;
    extent*=presence;
    float size=.52+.48*Style.y;
    for(int i=0;i<11;i++) {
        // Keep Abyss's original spawn clock, upward drift, size envelope and
        // three-way hit burst. Depth adds volume without restarting the motion.
        float k=float(i), seed=hash(vec2(k,31));
        float f=fract(B.w*(.12+.09*seed)+k*.382);
        float side=mod(k,2.)*2.-1.;
        float wave=sin(B.w*1.75+k*4.+f*4.);
        vec3 pos=vec3(side*(.225+.102*wave+.065*seed),1.3*f-.65,
                      .17*sin(k*2.4+B.w*.65+f*2.));
        float r=(.042+.048*seed)*size*smoothstep(0.,.13,min(f,1.-f));
        if(r<.001) continue;
        vec3 shape=vec3(1./(1.+.06*sin(4.*B.w+k)),1./(1.+.09*wave),1.);
        float phase=pos.y*7.+B.w;
        sphere(pos*extent,shape*extent*r*(1.-.82*Pulse.z),phase);
        if(Pulse.z>.01) {
            for(int j=0;j<3;j++) {
                float angle=k+float(j)*2.094;
                vec3 offset=vec3(cos(angle),sin(angle),.55*sin(angle+k))*Pulse.z*.105;
                sphere((pos+offset)*extent,extent*.021*Pulse.z,phase+float(j));
            }
        }
    }
    vec3 color=glowColor;
    float alpha=clamp(glowAlpha,0.,.55);
    if(nearest<1.e19) {
        vec3 n=normal, view=-ray;
        float facing=clamp(dot(n,view),0.,1.);
        float rim=pow(1.-facing,3.);
        vec3 key=normalize(vec3(-.45,.75,.65));
        float diffuse=max(dot(n,key),0.);
        float specular=pow(max(dot(n,normalize(key+view)),0.),65.);
        // A curved, rotating galaxy inside the dark glossy surface. The pattern
        // uses all three local coordinates, so turning the camera reveals it.
        vec3 q=spherePoint;
        float angle=B.w*.34;
        q.xz=mat2(cos(angle),sin(angle),-sin(angle),cos(angle))*q.xz;
        float swirl=atan(q.y,q.x+.000001)+length(q.xy)*5.+q.z*2.-B.w*1.8;
        float arm=pow(.5+.5*cos(2.*swirl),5.);
        float stars=step(.973,hash(floor(q.xy*17.)+floor(q.z*11.)*23.));
        vec3 tint=theme(beadPhase);
        vec3 galaxy=tint*(.10+arm*.65)*( .38+.62*diffuse)+stars*(.4+.6*diffuse);
        galaxy+=tint*rim*Style.z*1.3+vec3(1.,.94,1.)*specular*1.35;
        galaxy+=texture(Tex0,clamp(uv+n.xy*.008,vec2(0.),vec2(1.))).rgb*.055*rim;
        color=galaxy;
        alpha=1.;
    } else if(alpha>.001) {
        color/=max(glowAlpha,.001);
    }
    alpha*=A.w*Pulse.y;
    if(alpha<.003) discard;
    FragColor=vec4(mix(color,vec3(1.,.2,.17),Pulse.w*.38),alpha);
}
