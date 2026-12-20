#version 330 core
// A Schwarzschild black hole around the target. Every pixel sends a ray that is bent
// by the hole's gravity, so the far side of the accretion disk arches over the shadow,
// the photon ring and the warped world behind it all come out of the same integration.
// Lengths are in horizon radii of the settled hole (Body.x blocks each).
layout(std140) uniform HoleUniforms {
    mat4 Model;
    vec4 A;      // first colour, opacity
    vec4 B;      // second colour, time
    vec4 Look;   // hit, red tint, glow, show through target
    vec4 Body;   // unit, target height, target width, horizon radius
    vec4 Disk;   // inner radius, outer radius, alpha, twist
    vec4 Form;   // sweep, erosion, tilt, lens strength
    vec4 Burst;  // flash, shock radius, shock power, jets
    vec4 Flags;  // infall, hidden by walls, scene depth present + 2 * preview, zero-to-one depth
};
flat in mat4 clipToLocal;
flat in mat4 localToClip;
flat in vec3 viewer;
uniform sampler2D SceneDepth;
uniform sampler2D Tex0;
out vec4 FragColor;

const float TAU=6.2831853;
const float REACH=9.;
const int STEPS=72;

vec3 light=vec3(0.);
float cover=0.;
vec3 axis, sideX, sideZ;
vec3 hot;

float hash(vec3 p) {
    p=fract(p*vec3(.1031,.1030,.0973));
    p+=dot(p,p.yxz+33.33);
    return fract((p.x+p.y)*p.z);
}
float noise3(vec3 p) {
    vec3 i=floor(p), f=fract(p);
    f=f*f*(3.-2.*f);
    return mix(mix(mix(hash(i),hash(i+vec3(1,0,0)),f.x),
                   mix(hash(i+vec3(0,1,0)),hash(i+vec3(1,1,0)),f.x),f.y),
               mix(mix(hash(i+vec3(0,0,1)),hash(i+vec3(1,0,1)),f.x),
                   mix(hash(i+vec3(0,1,1)),hash(i+vec3(1,1,1)),f.x),f.y),f.z);
}

bool bodyAt(vec3 p) {
    float radius=max(Body.z*.91,.12);
    return length(p.xz)<radius*1.28 && abs(p.y)<Body.y*.54 && p.y>-.499*Body.y;
}
// Whether the frame shows the target itself at this spot.
bool targetAt(vec2 at) {
    float depth=textureLod(SceneDepth,at,0.).r;
    if(depth<=0.) return false;
    vec4 local=clipToLocal*vec4(at*2.-1.,Flags.w>.5 ? depth : depth*2.-1.,1.);
    return abs(local.w)>.000001 && bodyAt(local.xyz/local.w);
}

// Front to back, premultiplied: opacity hides what is behind, light only adds.
void layer(vec3 c,float a) {
    light+=c*(1.-cover);
    cover+=a*(1.-cover);
}

// Long streaks along the orbit: fine in radius, stretched in angle.
float streaks(float r,float angle,float seed) {
    vec2 d=vec2(cos(angle),sin(angle));
    float n=.50*noise3(vec3(d*1.7,r*2.6+seed));
    n+=.30*noise3(vec3(d*3.9+7.,r*6.5-seed));
    n+=.20*noise3(vec3(d*8.5-3.,r*15.+seed*2.));
    return n;
}

void disk(vec3 q,vec3 dir,float fine) {
    float r=length(q);
    float inner=Disk.x, outer=Disk.y;
    if(r<inner*.8 || r>outer || Disk.z<.003) return;
    float angle=atan(dot(q,sideZ),dot(q,sideX));
    float span=max(outer-inner,.05);
    float u=clamp((r-inner)/span,0.,1.);
    float window=smoothstep(-.12,.10,(r-inner)/span)*(1.-smoothstep(.50,1.,u));

    // Inner orbits are faster. The shear is replayed in two overlapping cycles, otherwise
    // it would wind the pattern into ever thinner threads the longer the fight goes on.
    float rate=2.9/pow(max(r,1.),1.5);
    float cycle=B.w*.16;
    float p0=fract(cycle), p1=fract(cycle+.5);
    float spin=angle-B.w*.42+Disk.w*(1.35-.7*u);
    float n0=streaks(r,spin-(p0-.5)*6.25*rate,floor(cycle)*3.1);
    float n1=streaks(r,spin-(p1-.5)*6.25*rate,floor(cycle+.5)*3.1+17.);
    float grain=mix(n0,n1,abs(p0*2.-1.));
    grain=mix(.5,grain,fine);

    float arms=.5+.5*cos(2.*spin+4.2*log(max(r,.2))+2.2*grain);
    float ringlets=.80+.20*sin(r*8.5+grain*5.);
    float gas=smoothstep(.22,.80,grain)*ringlets*(.58+.62*arms);

    // A spiral front that winds the disk up from its outer edge.
    float front=1.;
    if(Form.x<.999) {
        float along=fract((angle+u*2.6)/TAU+.5);
        float edge=Form.x*1.25-along*.55-u*-.45-.45;
        front=smoothstep(-.06,.10,edge);
        gas+=front*(1.-smoothstep(.0,.22,edge))*1.6;
    }
    // Crumbling: holes open along the noise and their rims burn.
    if(Form.y>.001) {
        float crumb=mix(grain,noise3(vec3(q*1.9+5.)),.55)+u*-.16+.08;
        float left=crumb-Form.y*.98;
        front*=smoothstep(0.,.05,left);
        gas+=1.7*(1.-smoothstep(.0,.11,left))*smoothstep(0.,.04,Form.y);
    }

    // Three clumps of hotter gas ride the disk.
    float clumps=0.;
    for(int i=0;i<3;i++) {
        float k=float(i);
        float cr=inner+span*(.16+.17*k);
        float ca=B.w*(.42+.55/pow(max(cr,1.),.8))+k*2.3;
        float behind=fract((ca-angle-Disk.w*(1.35-.7*u))/TAU)*TAU;
        float da=min(behind,TAU-behind), dr=(r-cr)*(r-cr);
        clumps+=exp(-da*da*9.-dr*9.)+.75*(1.-exp(-behind*5.))*exp(-behind*2.2-dr*14.);
    }

    // Relativistic beaming: the side flying at the viewer is brighter and hotter.
    vec3 flow=normalize(cross(axis,q));
    float beta=clamp(.60/sqrt(max(r-.6,.7)),0.,.52);
    float shift=sqrt(1.-beta*beta)/(1.+beta*dot(flow,dir));
    float beam=pow(shift,2.6);
    float heat=pow(1.-u,1.6);
    float temper=clamp(heat*1.05*mix(1.,shift,.7)+clumps*.35,0.,1.);
    vec3 cold=mix(B.rgb,A.rgb,smoothstep(.0,.42,temper));
    vec3 c=mix(cold,hot,smoothstep(.40,.98,temper));
    float power=(.28+1.25*gas)*(.42+1.75*heat)+clumps*1.5;
    float a=window*front*Disk.z*clamp(.26+1.05*gas+clumps,0.,1.)*.94;
    layer(c*power*beam*a*(.55+.55*Look.z)*(1.+.9*Look.x),a);
}

// Smooth stand-in for erf, used to integrate the thin haze over a whole step at once.
float erfish(float x) { return x/sqrt(1.+x*x*.95); }

void haze(vec3 p,vec3 v,float h0,float h1,float step) {
    vec3 m=p+v*step*.5;
    float r=length(m);
    float flat_=length(m-axis*dot(m,axis));
    float w=.10+.045*flat_;
    float dh=h1-h0;
    float amount=abs(dh)<.001 ? exp(-h0*h0/(w*w)) : w*.9*(erfish(h1/w)-erfish(h0/w))/dh;
    float u=clamp((flat_-Disk.x)/max(Disk.y-Disk.x,.05),-.6,1.3);
    float body=smoothstep(-.45,.12,u)*(1.-smoothstep(.25,1.15,u));
    float glow=body*amount*step*Disk.z*min(Form.x*1.3,1.)*(1.-Form.y);
    light+=mix(A.rgb,mix(B.rgb,hot,.12),clamp(u,0.,1.))*glow*.20*Look.z*(1.-cover);

    // Thin jets along the axis, knots of plasma running out of both poles.
    // Integrated over the step like the haze: a jet is much thinner than a step is long.
    float power=Burst.w;
    if(power>.01) {
        vec3 side=p-axis*h0;
        vec3 move=v*step-axis*dh;
        float run=max(length(move),.0001);
        float mid=-dot(side,move)/(run*run);
        float up=abs(h0+dh*clamp(mid,0.,1.));
        float wide=.10+.055*up;
        float off=length(side+move*mid);
        float amount=exp(-off*off/(wide*wide))*wide*.9*(erfish((1.-mid)*run/wide)+erfish(mid*run/wide))*step/run;
        float knot=.72+.28*sin(up*2.3-B.w*9.);
        float beam=amount*smoothstep(.5,1.7,up)*(1.-smoothstep(2.6,8.2,up));
        light+=mix(A.rgb,hot,.45)*beam*knot*power*.85*Look.z*(1.-cover);
    }
    // The flash in the middle fills the space around it.
    if(Burst.x>.01) light+=mix(A.rgb,hot,.35)*Burst.x*step*.10/(.12+r*r)*exp(-r*.42)*(1.-cover);
}

// Closest approach between the ray and a short streak.
float streakDistance(vec3 o,vec3 d,vec3 a,vec3 b,out float along,out float at) {
    vec3 s=b-a, w=o-a;
    float bb=dot(d,s), cc=dot(s,s), dd=dot(d,w), ee=dot(s,w);
    float den=max(cc-bb*bb,.00001);
    along=clamp((ee-bb*dd)/den,0.,1.);
    at=max(0.,bb*along-dd);
    return length(o+d*at-(a+s*along));
}

void sparks(vec3 o,vec3 d,float b,float through,float limit) {
    float strength=abs(Flags.x);
    if(strength<.01) return;
    bool outward=Flags.x<0.;
    for(int i=0;i<18;i++) {
        float k=float(i);
        float s1=hash(vec3(k,3.7,1.)), s2=hash(vec3(k,9.1,5.)), s3=hash(vec3(k,1.3,8.));
        float age=fract(B.w*(.20+.16*s1)*(outward ? 2.2 : 1.)+s2);
        float fall=outward ? age : 1.-age;
        float r=mix(1.5,8.4,outward ? sqrt(fall) : pow(fall,.65));
        float r2=min(r+.32+.05*r,8.8);
        if(outward) r2=max(r-.5,1.2);
        float phi=s3*TAU+(outward ? -3. : 9.)*(1./sqrt(r))*2.2+B.w*.35;
        float phi2=s3*TAU+(outward ? -3. : 9.)*(1./sqrt(r2))*2.2+B.w*.35;
        float lift=(s1-.5)*(.22+.16*r)+(outward ? (s2-.25)*3.2*age*age : 0.);
        float lift2=(s1-.5)*(.22+.16*r2)+(outward ? (s2-.25)*3.2*age*age*.8 : 0.);
        vec3 head=(sideX*cos(phi)+sideZ*sin(phi))*r+axis*lift;
        vec3 tail=(sideX*cos(phi2)+sideZ*sin(phi2))*r2+axis*lift2;
        float along, at;
        float miss=streakDistance(o,d,head,tail,along,at);
        if(at>limit || (at>through && b<2.6*Body.w)) continue;
        float size=(.030+.040*s2)*(1.-.75*along);
        float shape=exp(-miss*miss/(size*size))+.16*exp(-miss/(size*3.2));
        float fade=smoothstep(0.,.12,age)*(1.-smoothstep(outward ? .55 : .90,1.,age))*(1.-along*.8);
        light+=mix(mix(B.rgb,A.rgb,s1),hot,.55*(1.-along))*shape*fade*strength*(.75+.45*Look.z)*(1.-cover);
    }
}

void main() {
    vec2 uv=gl_FragCoord.xy/vec2(textureSize(Tex0,0));
    vec2 ndc=uv*2.-1.;
    bool preview=Flags.z>1.5;
    bool hasDepth=mod(Flags.z,2.)>.5;
    // Minecraft uses reversed depth. A midpoint avoids the infinite far plane;
    // two unprojected points also support the orthographic preview camera.
    vec4 nearPoint=clipToLocal*vec4(ndc,1.,1.);
    vec4 midPoint=clipToLocal*vec4(ndc,Flags.w>.5 ? .5 : 0.,1.);
    vec3 eye=nearPoint.xyz/nearPoint.w;
    vec3 ray=normalize(midPoint.xyz/midPoint.w-eye);
    vec3 o=eye/Body.x;

    float through=-dot(o,ray);              // distance to the plane of the hole
    float b=length(o+ray*through);          // how far the straight ray would miss it
    float pixel=max(fwidth(b),.0005);
    if(b>REACH) discard;
    float halfChord=sqrt(REACH*REACH-b*b);
    if(through+halfChord<0.) discard;

    // What the world already has in this pixel.
    float limit=1.e9;
    bool onTarget=false;
    if(hasDepth) {
        float depth=texture(SceneDepth,uv).r;
        if(depth>0.) {
            vec4 local=clipToLocal*vec4(ndc,Flags.w>.5 ? depth : depth*2.-1.,1.);
            if(abs(local.w)>.000001) {
                vec3 p=local.xyz/local.w;
                onTarget=bodyAt(p);
                float distance=dot(p/Body.x-o,ray);
                if(onTarget ? Look.w<.5 : Flags.y>.5) limit=distance;
            }
        }
    }
    bool bodyInFront=onTarget && Look.w<.5;

    float start=max(0.,through-halfChord);
    if(start>limit) discard;

    hot=mix(mix(A.rgb,B.rgb,.15),vec3(1.,.97,.92),.80);
    // The disk leans a little towards the viewer, so it never closes into a bare line,
    // and slowly precesses, so no two moments look the same.
    float lean=.17+.04*sin(B.w*.37);
    float yaw=B.w*.16;
    axis=normalize(vec3(sin(lean)*cos(yaw),cos(lean),sin(lean)*sin(yaw))+viewer*(.24+Form.z));
    sideX=normalize(cross(axis,vec3(0.,.02,1.)));
    sideZ=cross(sideX,axis);

    float mass=Body.w*(1.+.10*Look.x);
    vec3 p=o+ray*start, v=ray;
    vec3 moment=cross(p,v);
    float bend=1.5*mass*dot(moment,moment);
    float h0=dot(p,axis);
    float closest=length(p), travelled=start;
    bool swallowed=false, stopped=false;
    // Streak detail finer than a pixel only shimmers; let it fade out with distance.
    float fine=1.-smoothstep(.10,.34,pixel);

    for(int i=0;i<STEPS;i++) {
        float r=length(p);
        if(r<mass*1.02) { swallowed=true; break; }
        if(cover>.985) break;
        float step=clamp(r*.13,.05,1.1);
        if(r>REACH && dot(p,v)>0.) break;
        vec3 next=p+v*step;
        float h1=dot(next,axis);
        travelled=dot(next-o,ray);
        if(travelled>limit) { stopped=true; }
        float part=h0*h1<0. ? h0/(h0-h1) : 2.;
        haze(p,v,h0,h1,step);
        if(part<=1.) {
            vec3 q=p+v*step*part;
            if(dot(q-o,ray)<=limit) disk(q-axis*dot(q,axis),v,fine);
        }
        if(stopped) break;
        float r2=dot(next,next);
        v+=-bend*next/(r2*r2*sqrt(r2))*step;
        p=next;
        h0=h1;
        closest=min(closest,sqrt(r2));
    }

    float opacity=A.w;
    float shadowEdge=2.598*mass;
    // Photon ring: light that circled the hole before it got away.
    if(mass>.02 && !stopped) {
        float d=abs(b-shadowEdge*1.015);
        float w=max(.030*mass,pixel*.8);
        float ring=exp(-d*d/(w*w))*1.15+.28*exp(-d/(.16*mass+pixel));
        float turn=.72+.28*dot(normalize(o+ray*through+.0001),sideX);
        light+=mix(A.rgb,hot,.72)*ring*turn*Look.z*min(mass,1.)*(1.-cover);
        light+=A.rgb*.22*Look.z*exp(-max(b-shadowEdge,0.)*.85)*min(mass,1.)*(swallowed ? .12 : 1.)*(1.-cover);
    }
    sparks(o,ray,b,through,limit);

    // Shock wave: a thin bright shell that also kicks the picture behind it.
    float shock=0., kick=0.;
    if(Burst.z>.005 && limit>through-Burst.y) {
        float x=(b-Burst.y)/(.16+.05*Burst.y);
        float rimFade=1.-smoothstep(7.2,8.9,b);
        shock=exp(-x*x*2.2)*Burst.z*rimFade;
        kick=-x*exp(-x*x)*Burst.z*.55*rimFade;
        light+=(mix(A.rgb,hot,.45)*shock*.85+B.rgb*Burst.z*.22*smoothstep(1.,0.,abs(x)*.28)*rimFade)*Look.z*(1.-cover*.6);
    }
    // The spark in the very middle, with a thin anamorphic cross.
    if(Burst.x>.005 && limit>through-.5) {
        vec3 m=o+ray*through;
        float vert=m.y, hor=sqrt(max(b*b-vert*vert,0.));
        float star=exp(-b*b*5.)*1.6+.30*exp(-b*1.5)
                  +.65*exp(-abs(vert)*13.-hor*.75)+.30*exp(-hor*15.-abs(vert)*1.3);
        light+=mix(A.rgb,hot,.6+.4*exp(-b*b*3.))*star*Burst.x*Look.z*1.4;
    }

    light*=opacity;
    // The horizon stays close to black even when the effect is made transparent.
    float solid=mix(opacity,1.,.72);
    cover*=solid;
    float aa=max(pixel*1.2,.02*mass);
    float hole=mass>.02 && !bodyInFront && !stopped ? 1.-smoothstep(shadowEdge-aa,shadowEdge+aa,b) : 0.;
    cover+=hole*solid*(1.-cover);

    // The world behind, seen along the bent ray.
    float edge=1.-smoothstep(REACH*.62,REACH*.985,b);
    vec3 scene=vec3(0.);
    float seen=0.;
    float strength=Form.w*edge;
    // The target stands next to the hole, not behind it, so its own body is never bent.
    // The menu preview has no world behind the dummy to bend.
    if((strength>.002 || abs(kick)>.002) && !onTarget && !preview && limit>through) {
        // Compare where the straight and the bent ray hit a wall some way behind the hole.
        float back=REACH*1.15;
        vec3 miss=o+ray*through;
        vec3 straight=miss+ray*back;
        vec3 bent=straight;
        if(!swallowed && mass>.02) {
            vec3 w=normalize(v);
            float ahead=dot(straight-p,ray)/max(dot(w,ray),.16);
            bent=p+w*clamp(ahead,0.,REACH*2.6);
        } else if(mass<=.02) {
            // No horizon yet: a soft pinch towards the point.
            bent=straight-miss*(1.5/(.6+b));
        }
        vec3 push=(bent-straight)*min(strength,1.);
        // Ease the bend off towards the target's outline: a ray that would end up on the
        // body stops short of it, otherwise the body is smeared into a ring around the hole.
        vec2 box=vec2(length(miss.xz)/(Body.z*.80),abs(miss.y)/(Body.y*.55))*Body.x;
        box*=box;
        float outline=sqrt(sqrt(dot(box,box)));
        float room=b*max(1.-1./max(outline,.001),0.);
        push*=room/(room+length(push)+.0001);
        vec3 look=straight+push+miss/max(b,.05)*kick;
        vec4 c0=localToClip*vec4(straight*Body.x,1.);
        vec4 c1=localToClip*vec4(look*Body.x,1.);
        vec2 bentUv=uv;
        if(c0.w>.0001 && c1.w>.0001) bentUv=uv+(c1.xy/c1.w-c0.xy/c0.w)*.5;
        bentUv=1.-abs(1.-mod(bentUv,2.));    // mirror at the screen border
        vec2 shift=bentUv-uv;
        float split=.018*strength+.10*abs(kick);
        if(hasDepth) {
            // Every sample has to miss the target by a pixel or two, or its edge leaves a thin ghost line.
            vec2 px=1.5/vec2(textureSize(Tex0,0));
            vec2 near=uv+shift*(1.-split), far=uv+shift*(1.+split);
            if(targetAt(bentUv) || targetAt(near+px) || targetAt(near-px) || targetAt(far+px) || targetAt(far-px)
                    || targetAt(bentUv+vec2(px.x,-px.y)) || targetAt(bentUv+vec2(-px.x,px.y))) {
                bentUv=uv;
                shift=vec2(0.);
            }
        }
        scene.r=textureLod(Tex0,uv+shift*(1.-split),0.).r;
        scene.g=textureLod(Tex0,bentUv,0.).g;
        scene.b=textureLod(Tex0,uv+shift*(1.+split),0.).b;
        // Light thins out next to the shadow, which also calms the infinitely squeezed image there.
        if(mass>.02) scene*=mix(1.,smoothstep(shadowEdge,shadowEdge*1.22,b),min(mass,1.));
        seen=1.;
    }

    // Soft shoulder instead of clipping, keeps the theme colour in the bright parts.
    light=1.-exp(-light*1.25);
    light=mix(light,vec3(dot(light,vec3(.4,.35,.25)))*vec3(1.5,.16,.13),Look.y*.45);
    vec3 color=light+scene*seen*(1.-cover);
    float alpha=cover+seen*(1.-cover);
    if(alpha<.003 && max(color.r,max(color.g,color.b))<.004) discard;
    FragColor=vec4(color,clamp(alpha,0.,1.));
}
