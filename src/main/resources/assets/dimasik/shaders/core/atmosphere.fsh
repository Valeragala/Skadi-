#version 330 core
// Layered weather and distance fog. Depth is reversed; zero belongs to the sky.
in vec2 uv;
out vec4 fragColor;
uniform sampler2D uScene;
uniform sampler2D uDepth;
uniform sampler2D uTerrain;
layout(std140) uniform AtmosphereUniforms {
    mat4 uInverseViewProjection;
    vec4 CameraTime;
    vec4 ResolutionDistanceOutside;
    vec4 SkyTopMode;
    vec4 SkyHorizonDensity;
    vec4 FogCoolHeight;
    vec4 FogWarmRays;
    vec4 SunColorSoftness;
    vec4 SunDirectionAmount;
    vec4 SunScreenSpeed;
    vec4 HazeGradeVignette;
    vec4 FogTintDistance;
    vec4 WeatherControls;
    vec4 TerrainInfo;
    vec4 SeasonalControls;
};
#define uCamera CameraTime.xyz
#define uTime CameraTime.w
#define uResolution ResolutionDistanceOutside.xy
#define uDistance ResolutionDistanceOutside.z
#define uOutside ResolutionDistanceOutside.w
#define uSkyTop SkyTopMode.xyz
#define uMode int(SkyTopMode.w)
#define uSkyHorizon SkyHorizonDensity.xyz
#define uDensity SkyHorizonDensity.w
#define uFogCool FogCoolHeight.xyz
#define uScatterHeight FogCoolHeight.w
#define uFogWarm FogWarmRays.xyz
#define uRays FogWarmRays.w
#define uSunColor SunColorSoftness.xyz
#define uSoftness SunColorSoftness.w
#define uSunDirection SunDirectionAmount.xyz
#define uAmount SunDirectionAmount.w
#define uSunScreen SunScreenSpeed.xyz
#define uSpeed SunScreenSpeed.w
#define uHaze HazeGradeVignette.x
#define uGrade HazeGradeVignette.y
#define uVignette HazeGradeVignette.z
#define uAtmosphereEnabled HazeGradeVignette.w
#define uWind WeatherControls.x
#define uSnowSize WeatherControls.y
#define uFogStrength WeatherControls.z
#define uSurfaceCoverage WeatherControls.w
// 1 when the Optimization module asks for shorter ray marches.
#define uLight SeasonalControls.w

vec3 hash3(vec3 p) {
    p = vec3(dot(p, vec3(127.1,311.7,74.7)), dot(p,vec3(269.5,183.3,246.1)), dot(p,vec3(113.5,271.9,124.6)));
    return fract(sin(p) * 43758.5453);
}
vec3 unproject(float depth) {
    vec4 p = uInverseViewProjection * vec4(uv * 2.0 - 1.0, DIMASIK_DEPTH_TO_CLIP(depth), 1.0);
    return p.xyz / p.w;
}

float softNoise(vec2 p) {
    vec2 cell = floor(p), f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    return mix(mix(hash3(vec3(cell, 0.0)).x, hash3(vec3(cell + vec2(1,0), 0.0)).x, f.x),
               mix(hash3(vec3(cell + vec2(0,1), 0.0)).x, hash3(vec3(cell + vec2(1,1), 0.0)).x, f.x), f.y);
}

float customFogAmount(float distanceToSurface) {
    if (FogTintDistance.w <= 0.0 || uFogStrength <= 0.0) return 0.0;
    float start = min(4.0, FogTintDistance.w * .1);
    float distanceRatio = max(distanceToSurface - start, 0.0) / max(FogTintDistance.w - start, 1.0);
    return (1.0 - exp(-3.0 * distanceRatio * distanceRatio)) * uFogStrength;
}

// R: collision top; G: ground below leaves; B: canopy; A: timestamp, positive for snow cap support.
vec4 terrainColumn(vec2 worldXZ) {
    if (TerrainInfo.w <= 0.0 || any(lessThan(worldXZ, TerrainInfo.xy))
        || any(greaterThanEqual(worldXZ, TerrainInfo.xy + TerrainInfo.z))) return vec4(-100000.0,-100000.0,-100000.0,0.0);
    return texelFetch(uTerrain, ivec2(mod(floor(worldXZ), TerrainInfo.z)), 0);
}

float terrainVisibility(vec2 worldXZ, float timestamp) {
    if (timestamp == 0.0) return 0.0;
    return smoothstep(0.0, .5, SeasonalControls.x + 1.0 - abs(timestamp))
        * (1.0 - smoothstep(TerrainInfo.w * .75, TerrainInfo.w, length(worldXZ - uCamera.xz)));
}

vec4 terrainAt(vec2 worldXZ) {
    vec4 terrain = terrainColumn(worldXZ);
    terrain.a = terrainVisibility(worldXZ, terrain.a);
    return terrain;
}

vec3 positionAt(vec2 coord, float depth) {
    vec4 p = uInverseViewProjection * vec4(coord * 2.0 - 1.0, DIMASIK_DEPTH_TO_CLIP(depth), 1.0);
    return p.xyz / p.w;
}

vec3 surfaceNormal(vec3 position, float depth) {
    vec2 pixel = 1.0 / uResolution;
    vec2 l = uv - vec2(pixel.x,0), r = uv + vec2(pixel.x,0);
    vec2 d = uv - vec2(0,pixel.y), u = uv + vec2(0,pixel.y);
    float dl=texture(uDepth,l).r, dr=texture(uDepth,r).r, dd=texture(uDepth,d).r, du=texture(uDepth,u).r;
    float el=abs(2.0*dl-texture(uDepth,l-vec2(pixel.x,0)).r-depth);
    float er=abs(2.0*dr-texture(uDepth,r+vec2(pixel.x,0)).r-depth);
    float ed=abs(2.0*dd-texture(uDepth,d-vec2(0,pixel.y)).r-depth);
    float eu=abs(2.0*du-texture(uDepth,u+vec2(0,pixel.y)).r-depth);
    if ((dl<=0.0 && dr<=0.0) || (dd<=0.0 && du<=0.0)) return vec3(0);
    vec3 dx=dl>0.0 && (dr<=0.0 || el<er) ? position-positionAt(l,dl) : positionAt(r,dr)-position;
    vec3 dy=dd>0.0 && (du<=0.0 || ed<eu) ? position-positionAt(d,dd) : positionAt(u,du)-position;
    vec3 n=cross(dx,dy);
    n/=max(length(n),1e-8);
    return dot(n,-position)<0.0 ? -n : n;
}

float leafShape(vec2 q, float aa) {
    float outline = abs(q.x) / max(.12, 1.0 - q.y*q.y);
    return (1.0-smoothstep(.58-aa,.58+aa,outline)) * (1.0-smoothstep(.90-aa,1.0+aa,abs(q.y)));
}

vec3 leafColor(float seed) {
    return mix(vec3(.38,.15,.035), mix(vec3(.69,.29,.045),vec3(.83,.53,.10),seed), .7);
}

vec3 fallenLeaves(vec3 color, vec3 position, float depth) {
    vec3 world = uCamera + position;
    vec4 terrain = terrainAt(world.xz);
    if (terrain.a <= 0.0 || uSurfaceCoverage <= 0.0) return color;
    float heightMask = 1.0-smoothstep(.08,.24,abs(world.y-terrain.g));
    if (heightMask <= 0.0) return color;
    float top = smoothstep(.78,.98,surfaceNormal(position,depth).y) * heightMask * terrain.a;
    if (top <= 0.0) return color;
    float canopy = terrain.b > terrain.g + 1.0 ? 1.0 : 0.0;
    // Scatter litter beyond the crown edge, but never under a roof or in an unloaded chunk.
    for (int i=0;i<4;i++) {
        vec2 offset=vec2(i==0?2:i==1?-2:0,i==2?2:i==3?-2:0);
        vec4 neighbor=terrainAt(world.xz+offset);
        canopy=max(canopy,step(terrain.g+1.0,neighbor.b)*neighbor.a*.65);
    }
    if (canopy<=0.0) return color;
    vec2 cell=floor(world.xz*3.5), local=fract(world.xz*3.5)-.5;
    vec3 seed=hash3(vec3(cell,3.1));
    float angle=seed.x*6.283185;
    local-=(seed.xy-.5)*.32;
    local=mat2(cos(angle),-sin(angle),sin(angle),cos(angle))*local*4.0/mix(.72,1.15,seed.z);
    float aa=clamp(length(position)*.012,.035,.45);
    float clusters=mix(.45,1.0,softNoise(world.xz*.48));
    float leaf=leafShape(local,aa)*step(seed.z,uSurfaceCoverage*clusters);
    float vein=1.0-smoothstep(.015,.045,abs(local.x));
    vec3 tint=leafColor(seed.y)*(.85+.15*vein);
    float farBlend=smoothstep(14.0,28.0,length(position));
    leaf=mix(leaf,.13*uSurfaceCoverage*clusters,farBlend);
    return mix(color,tint,leaf*top*canopy*.88);
}

// Intersect a shallow solid above the cached block top. Walk columns in depth
// order so a cap can cover a block's silhouette and is still occluded by nearer terrain.
vec4 snowCover(vec3 ray, float sceneDistance, float angularPixel, out float opacity) {
    opacity = 0.0;
    if (uSurfaceCoverage <= 0.0 || TerrainInfo.w <= 0.0) return vec4(0.0);
    vec2 origin = uCamera.xz;
    vec2 cell = floor(origin);
    vec2 direction = mix(vec2(-1.0), vec2(1.0), greaterThanEqual(ray.xz, vec2(0.0)));
    vec2 inverseRay = direction / max(abs(ray.xz), vec2(.000001));
    vec2 next = (cell - origin + max(direction, vec2(0.0))) * inverseRay;
    float inverseY = (ray.y < 0.0 ? -1.0 : 1.0) / max(abs(ray.y), .000001);
    float limit = min(sceneDistance, TerrainInfo.w);
    float maxThickness = .05 + .19 * uSurfaceCoverage;
    float entry = 0.0;
    vec2 sideNormal = vec2(0.0);
    for (int i = 0; i < 70; i++) {
        if (entry >= limit) break;
        float exit = min(min(next.x, next.y), limit);
        float entryY = uCamera.y + entry * ray.y;
        float exitY = uCamera.y + exit * ray.y;
        vec4 terrain = terrainColumn(cell);
        float base = terrain.r;
        if (terrain.a > 0.0 && base > -9999.0
            && max(entryY, exitY) > base && min(entryY, exitY) < base + maxThickness) {
            vec2 center = cell + .5;
            float snowNoise = softNoise(center * .27);
            float presence = smoothstep(.68 - .85 * uSurfaceCoverage, .89 - .84 * uSurfaceCoverage, snowNoise);
            float fade = terrainVisibility(center, terrain.a);
            float thickness = maxThickness * presence * mix(.84, 1.0, snowNoise) * fade;
            if (thickness > .008) {
                float top = base + thickness;
                float topDistance = (top - uCamera.y) * inverseY;
                bool topFace = ray.y < 0.0 && topDistance >= entry;
                // The support masks the underside. Only draw the upper face or an exposed side.
                float hitDistance = topFace ? topDistance : entry;
                if (hitDistance > .04 && hitDistance < exit
                    && (topFace || (entryY > base && entryY < top))) {
                    vec3 point = uCamera + ray * hitDistance;
                    float grain = hash3(vec3(floor(point.xz * 14.0), 6.2)).x - .5;
                    grain *= 1.0 - smoothstep(.04, .12, hitDistance * angularPixel);
                    vec3 white = vec3(.89, .93, .97) + grain * .042;
                    float sideLight = dot(sideNormal, vec2(-.055, .035));
                    float edgeShade = smoothstep(0.0, .075, top - point.y);
                    vec3 edge = mix(white, vec3(.65, .74, .82) + sideLight, edgeShade);
                    opacity = fade * smoothstep(0.0, .045, thickness);
                    return vec4(topFace ? white : edge, hitDistance);
                }
            }
        }
        if (next.x < next.y) {
            entry = next.x;
            next.x += abs(inverseRay.x);
            cell.x += direction.x;
            sideNormal = vec2(-direction.x, 0.0);
        } else {
            entry = next.y;
            next.y += abs(inverseRay.y);
            cell.y += direction.y;
            sideNormal = vec2(0.0, -direction.y);
        }
    }
    return vec4(0.0);
}

// Traverse horizontal source cells, with two leaves per cell. Each leaf starts at a real
// cached crown, drifts inside its cell, descends to the ground and fades before recycling.
vec4 autumnLeaves(vec3 ray, float sceneDistance, float angularPixel) {
    if (SeasonalControls.y<.5 || uAmount<=0.0 || TerrainInfo.w<=0.0) return vec4(0);
    const float cellSize=2.5;
    vec2 origin=uCamera.xz/cellSize;
    vec2 cell=floor(origin), direction=sign(ray.xz);
    vec2 safeRay=mix(vec2(-1.0),vec2(1.0),greaterThanEqual(ray.xz,vec2(0)))*max(abs(ray.xz),vec2(1e-6));
    vec2 delta=abs(1.0/safeRay), next=(cell-origin+step(vec2(0),ray.xz))/safeRay;
    vec3 right=normalize(uInverseViewProjection[0].xyz), up=normalize(uInverseViewProjection[1].xyz);
    vec3 forward=-normalize(cross(right,up));
    float facing=max(dot(ray,forward),.1), entry=0.0;
    vec4 result=vec4(0);
    float limit=min(sceneDistance,TerrainInfo.w)/cellSize;
    for(int i=0;i<40;i++) {
        if(entry>limit) break;
        for(int j=0;j<2;j++) {
            vec3 seed=hash3(vec3(cell,float(j)+7.3));
            if(seed.z>uAmount*.9) continue;
            vec2 anchor=(cell+.25+seed.xy*.5)*cellSize;
            vec4 terrain=terrainAt(anchor);
            if(terrain.a<=0.0 || terrain.b<terrain.g+1.0 || terrain.g< -9999.0) continue;
            float phase=fract(uTime*(.065+seed.x*.025)+seed.y);
            float flutter=uTime*(.8+seed.y*.6)+seed.z*6.283185;
            vec3 center=vec3(anchor.x,mix(terrain.b-.2,terrain.g+.08,phase),anchor.y);
            center.xz+=vec2(sin(flutter),cos(flutter*.73))*(.08+.32*uWind);
            float t=dot(center-uCamera,forward)/facing;
            if(t<=0.0 || t>=sceneDistance) continue;
            float radius=mix(.10,.19,seed.x), pixel=max(t*angularPixel,.0001);
            vec3 offset=uCamera+ray*t-center;
            if(dot(offset,offset)>radius*radius*4.0) continue;
            vec2 q=vec2(dot(offset,right),dot(offset,up))/radius;
            float angle=flutter*.6;
            q=mat2(cos(angle),-sin(angle),sin(angle),cos(angle))*q;
            q.x/=max(.35,abs(cos(flutter*.7)));
            float shape=leafShape(q,clamp(pixel/radius,.03,.6));
            float alpha=shape*smoothstep(0.0,.08,phase)*(1.0-smoothstep(.85,1.0,phase))*terrain.a;
            alpha*=smoothstep(.6,2.0,t)*smoothstep(0.0,.25,sceneDistance-t)*(1.0-customFogAmount(t))*.85;
            float vein=1.0-smoothstep(.02,.07,abs(q.x));
            vec3 tint=leafColor(seed.y)*(.85+.2*vein);
            result.rgb+=tint*alpha*(1.0-result.a);
            result.a+=alpha*(1.0-result.a);
        }
        if(next.x<next.y){entry=next.x;next.x+=delta.x;cell.x+=direction.x;}
        else{entry=next.y;next.y+=delta.y;cell.y+=direction.y;}
    }
    return result;
}

struct SnowHit {
    float front;
    float coverage;
    vec3 normal;
};

// Intersect a solid ellipsoid in flake space. The filter widens its silhouette by
// a fraction of a pixel and reduces coverage to keep distant flakes from sparkling.
void intersectSnow(vec3 offset, vec3 ray, vec3 axes, float pixel, float depthLimit,
                   inout SnowHit hit) {
    vec3 filteredAxes = axes + min(pixel * .55, .12);
    vec3 origin = offset / filteredAxes;
    vec3 direction = ray / filteredAxes;
    float directionLength = length(direction);
    direction /= directionLength;
    float along = -dot(origin, direction);
    vec3 closest = origin + direction * along;
    float miss = dot(closest, closest);
    if (miss >= 1.0) return;
    float halfChord = sqrt(1.0 - miss);
    float front = (along - halfChord) / directionLength;
    if (front >= depthLimit) return;

    float softness = clamp(1.20 * pixel * length(closest / filteredAxes), .02, .95);
    float edge = smoothstep(0.0, softness, 1.0 - sqrt(miss));
    float area = (axes.x * axes.y * axes.z * length(ray / axes))
        / (filteredAxes.x * filteredAxes.y * filteredAxes.z * directionLength);
    float coverage = edge * area * smoothstep(0.0, pixel + .015, depthLimit - front);
    hit.coverage = max(hit.coverage, coverage);
    if (front < hit.front) {
        hit.front = front;
        hit.normal = normalize((closest - direction * halfChord) / filteredAxes);
    }
}

// A single world-space grid keeps nearby and distant flakes in depth order. Each
// crystal rotates independently, and its entire filtered shape stays in its cell.
vec4 snowfall(vec3 ray, float sceneDistance, float angularPixel) {
    const float cellSize = 1.55;
    float farDistance = min(TerrainInfo.w, 38.0) * (uLight > .5 ? .75 : 1.0);
    if (farDistance <= 0.0 || sceneDistance <= .45) return vec4(0.0);
    float time = uTime;
    vec3 drift = vec3(uWind * (.55 * time + .75 * sin(time * .23)), -.90 * time,
                      uWind * (.20 * time + .55 * sin(time * .17)));
    vec3 origin = (uCamera - drift) / cellSize;
    vec3 cell = floor(origin);
    vec3 stepDirection = mix(vec3(-1.0), vec3(1.0), greaterThanEqual(ray, vec3(0.0)));
    vec3 safeRay = max(abs(ray), vec3(1e-6)) * stepDirection;
    vec3 delta = abs(1.0 / safeRay);
    vec3 next = (cell - origin + max(stepDirection, vec3(0.0))) / safeRay;
    vec3 skyLight = normalize(vec3(-.35, .85, .40));
    float limit = min(sceneDistance, farDistance) / cellSize;
    float sizeScale = mix(.68, 1.65, uSnowSize);
    float flutter = mix(.025, .075, uWind);
    float entry = 0.0;
    vec4 result = vec4(0.0);
    for (int i = 0; i < 46; i++) {
        if (entry > limit || result.a > .995) break;
        vec3 seed = hash3(cell + vec3(4.31, 17.62, 9.42));
        if (seed.z < uAmount * .90) {
            float phase = seed.y * 6.2831853;
            vec3 center = vec3(.29) + seed * .42;
            center.x += sin(time * (1.05 + seed.x * .65) + phase) * flutter;
            center.y += sin(time * .87 + phase) * .046;
            center.z += cos(time * (1.16 + seed.x * .45) + phase) * flutter;
            vec3 offset = (origin - cell - center) * cellSize;
            float centerDistance = -dot(offset, ray);
            float pixel = max(centerDistance * angularPixel, .0001);
            float radius = mix(.027, .090, seed.x * seed.x) * sizeScale;
            radius = min(radius, pixel * max(12.0, uResolution.y * .024));
            float bound = radius + min(pixel * .55, .12);
            vec3 lateral = offset + ray * centerDistance;
            if (centerDistance > .30 && centerDistance - bound < min(sceneDistance, farDistance)
                && dot(lateral, lateral) < bound * bound) {
                vec3 world = uCamera - offset;
                vec4 terrain = terrainAt(world.xz);
                float exposure = terrain.a * smoothstep(0.0, .30, world.y - terrain.r);
                if (exposure > 0.0) {
                    float yaw = phase + time * mix(.6, 1.5, seed.x);
                    float tilt = phase * 1.7 + time * mix(.55, 1.22, seed.y);
                    vec3 across = vec3(cos(yaw), 0.0, sin(yaw));
                    vec3 normal = vec3(sin(yaw) * cos(tilt), sin(tilt), -cos(yaw) * cos(tilt));
                    mat3 toFlake = transpose(mat3(across, cross(normal, across), normal));
                    vec3 localOffset = toFlake * lateral;
                    vec3 localRay = toFlake * ray;
                    vec3 localLight = toFlake * skyLight;
                    float depthLimit = sceneDistance - centerDistance;
                    SnowHit hit = SnowHit(depthLimit, 0.0, vec3(0.0));
                    // Small flakes are rounded. Larger ones resolve into six tapered arms
                    // surrounding a thicker core as their projected size increases.
                    float detail = smoothstep(2.0, 5.5, radius / pixel) * smoothstep(.22, .52, seed.y);
                    vec3 core = radius * mix(vec3(.82, .68, .43), vec3(.52, .48, .28), detail);
                    intersectSnow(localOffset, localRay, core, pixel, depthLimit, hit);
                    if (detail > .01) {
                        const mat2 branch = mat2(.5, .8660254, -.8660254, .5);
                        mat2 fromBranch = mat2(1.0);
                        vec3 arm = radius * vec3(mix(.45, 1.0, detail), mix(.34, .23, detail), .19);
                        for (int armIndex = 0; armIndex < 3; armIndex++) {
                            SnowHit armHit = SnowHit(hit.front, hit.coverage, vec3(0.0));
                            intersectSnow(localOffset, localRay, arm, pixel, depthLimit, armHit);
                            hit.coverage = armHit.coverage;
                            if (armHit.front < hit.front) {
                                hit.front = armHit.front;
                                hit.normal = vec3(fromBranch * armHit.normal.xy, armHit.normal.z);
                            }
                            localOffset.xy = branch * localOffset.xy;
                            localRay.xy = branch * localRay.xy;
                            fromBranch *= transpose(branch);
                        }
                    }
                    if (hit.coverage > 0.0) {
                        float distance = centerDistance + hit.front;
                        float visibility = smoothstep(.45, 1.35, distance)
                            * (1.0 - smoothstep(farDistance * .60, farDistance, distance));
                        float haze = 1.0 - exp(-distance * mix(.014, .039, uHaze));
                        float light = .35 + .65 * max(dot(hit.normal, localLight), 0.0);
                        vec3 tint = mix(vec3(.58, .69, .79), vec3(.98, .99, 1.0), light);
                        tint = mix(tint, uFogCool, haze * .72);
                        float alpha = hit.coverage * visibility * exposure * uOutside * .94
                            * (1.0 - haze * .56) * (1.0 - customFogAmount(distance));
                        result.rgb += tint * alpha * (1.0 - result.a);
                        result.a += alpha * (1.0 - result.a);
                    }
                }
            }
        }
        if (next.x < next.y && next.x < next.z) { entry = next.x; next.x += delta.x; cell.x += stepDirection.x; }
        else if (next.y < next.z) { entry = next.y; next.y += delta.y; cell.y += stepDirection.y; }
        else { entry = next.z; next.z += delta.z; cell.z += stepDirection.z; }
    }
    return result;
}

// Two world-anchored layers travel downward at different speeds. The bounded flutter
// stays inside each cell, so crossing cell boundaries cannot pop flakes in or out.
vec4 particleLayer(vec3 ray, float sceneDistance, float angularPixel, int layer) {
    bool snow = uMode == 2;
    float size = snow ? (layer == 0 ? 1.35 : 2.4) : 3.2;
    float time = uTime * (layer == 0 ? 1.0 : .68);
    float fall = snow ? -1.05 : (uMode == 3 ? .35 : -.10);
    vec3 drift = vec3(uWind * (.42 * time + .65 * sin(time * .17)), fall * time,
                      uWind * (.16 * time + .40 * sin(time * .13)));
    vec3 origin = (uCamera - drift) / size + vec3(float(layer) * 19.37);
    vec3 cell = floor(origin);
    vec3 stepDirection = mix(vec3(-1.0), vec3(1.0), greaterThanEqual(ray, vec3(0.0)));
    vec3 safeRay = max(abs(ray), vec3(1e-6)) * stepDirection;
    vec3 delta = abs(1.0 / safeRay);
    vec3 next = (cell - origin + step(vec3(0.0), ray)) / safeRay;
    vec4 result = vec4(0.0);
    float entry = 0.0;
    float farDistance = min(layer == 0 ? 26.0 : 52.0, snow ? TerrainInfo.w : 52.0) * (uLight > .5 ? .72 : 1.0);
    if (farDistance<=0.0) return vec4(0);
    float limit = min(sceneDistance, farDistance) / size;
    vec3 cameraRight = normalize(uInverseViewProjection[0].xyz);
    vec3 cameraUp = normalize(uInverseViewProjection[1].xyz);
    vec3 cameraForward = -normalize(cross(cameraRight, cameraUp));
    float rayFacing = max(dot(ray, cameraForward), .1);
    for (int i = 0; i < 40; i++) {
        if (entry > limit) break;
        vec3 random = hash3(cell);
        if (random.z < uAmount * (snow ? .82 : .45)) {
            vec3 center = cell + .18 + random * .64;
            float phase = random.y * 6.283185;
            center.x += sin(time * .9 + phase) * .10 * (0.25 + uWind);
            center.z += cos(time * .7 + phase) * .08 * (0.25 + uWind);
            // Intersect a camera-facing flake, not a sphere stretched along the viewing ray.
            float t = dot(center - origin, cameraForward) / rayFacing;
            float distance = t * size;
            if (distance > 0.0 && distance < sceneDistance) {
                float radius = (snow ? mix(.018, .060, random.x * random.x) * mix(.65, 1.55, uSnowSize)
                                     : mix(.016, .035, random.x)) / size;
                float pixel = max(t * angularPixel, .00001);
                // Bound near-camera size and conserve coverage for subpixel flakes.
                // Enlarging the AA footprint must never turn distant flakes into bright stars.
                radius = min(radius, pixel * mix(2.0, 4.5, uSnowSize) * max(uResolution.y / 900.0, .7));
                float filteredRadius = sqrt(radius * radius + pixel * pixel * .36);
                vec3 offset = origin + ray * t - center;
                if (dot(offset, offset) < filteredRadius * filteredRadius * 6.0) {
                    vec2 q = vec2(dot(offset, cameraRight), dot(offset, cameraUp)) / filteredRadius;
                    float angle = phase + sin(time * .65 + phase) * .45;
                    q = mat2(cos(angle), -sin(angle), sin(angle), cos(angle)) * q;
                    q.x *= mix(.8, 1.35, random.y);
                    float shape = exp(-1.8 * dot(q, q));
                    float coverage = radius * radius / (filteredRadius * filteredRadius);
                    float visibility = smoothstep(layer == 0 ? 1.2 : 12.0, layer == 0 ? 3.2 : 18.0, distance)
                        * (1.0 - smoothstep(farDistance * .70, farDistance, distance))
                        * smoothstep(0.0, .45, sceneDistance - distance);
                    visibility *= exp(-distance * (snow ? mix(.012, .035, uHaze) : .018));
                    visibility *= 1.0 - customFogAmount(distance);
                    float alpha = shape * coverage * visibility * uOutside * (snow ? .72 : .48);
                    if (snow) {
                        vec3 worldParticle=uCamera+(center-origin)*size;
                        vec4 terrain=terrainAt(worldParticle.xz);
                        alpha*=terrain.a*smoothstep(-.1,.3,worldParticle.y-terrain.r);
                    }
                    vec3 tint = snow ? mix(vec3(.69,.76,.82), vec3(.90,.93,.96), random.x)
                        : (uMode == 3 ? mix(vec3(.53,.35,.26), vec3(1.0,.62,.26), random.x * random.x)
                                     : vec3(.72,.63,.46));
                    result.rgb += tint * alpha * (1.0 - result.a);
                    result.a += alpha * (1.0 - result.a);
                }
            }
        }
        if (next.x < next.y && next.x < next.z) { entry = next.x; next.x += delta.x; cell.x += stepDirection.x; }
        else if (next.y < next.z) { entry = next.y; next.y += delta.y; cell.y += stepDirection.y; }
        else { entry = next.z; next.z += delta.z; cell.z += stepDirection.z; }
    }
    return result;
}

void main() {
    vec4 original = texture(uScene, uv);
    float depth = texture(uDepth, uv).r;
    bool sky = depth <= 0.0;
    vec3 position = unproject(max(depth, .000001));
    vec3 ray = normalize(position);
    float angularPixel = max(length(dFdx(ray)), length(dFdy(ray)));
    float distanceToSurface = sky ? uDistance : length(position);
    if (sky) position = ray * uDistance;
    float sunFacing = max(dot(ray, uSunDirection), 0.0);
    float horizon = pow(1.0 - clamp(ray.y, 0.0, 1.0), 3.0);
    vec3 skyColor = mix(uSkyTop, uSkyHorizon, horizon);
    float sunDisk = smoothstep(.9996, .99988, sunFacing);
    skyColor += uSunColor * (sunDisk * .65 + pow(sunFacing, 22.0) * .2) * step(.01, uRays);
    vec3 color = original.rgb;
    if (uAtmosphereEnabled > .5) {
    if (!sky && uMode == 1) color = fallenLeaves(color, position, depth);
    vec4 snow = vec4(0.0);
    float snowOpacity = 0.0;
    if (uMode == 2) {
        snow = snowCover(ray, distanceToSurface, angularPixel, snowOpacity);
        // A quiet overcast ceiling instead of a clear blue sky full of luminous dots.
        float clouds = softNoise(ray.xz / max(ray.y + .25, .2) * 2.0 + vec2(uTime * .004, 0.0));
        skyColor = mix(uSkyTop, uSkyHorizon, pow(1.0 - max(ray.y, 0.0), 1.4));
        skyColor += (clouds - .5) * .045;
    }
    if (sky) color = mix(original.rgb, skyColor, uMode == 0 ? .88 : .83);
    if (snow.a > 0.0) {
        color = mix(color, snow.rgb, snowOpacity);
        if (snowOpacity > .5) {
            distanceToSurface = snow.a;
            position = ray * snow.a;
            sky = false;
        }
    }

    float worldHeight = uCamera.y + position.y;
    float heightFalloff = max(.18, exp(-max((worldHeight + uCamera.y) * .5 - uScatterHeight + 18.0, 0.0) / 48.0));
    float extinction = uMode == 0 ? uDensity * .012 * heightFalloff
        : (uMode == 2 ? .033 : .012) * pow(uHaze, 1.15);
    // Weather follows the viewer into mountains, and its thickness is measured in blocks.
    float fog = 1.0 - exp(-max(distanceToSurface - 3.0, 0.0) * extinction);
    fog *= sky ? .12 : mix(.08, .94, uOutside);
    vec3 fogColor = mix(uFogCool, uFogWarm, pow(sunFacing, 3.0));
    // Depth-aware softness prevents blurred silhouettes bleeding into nearby geometry.
    if (!sky && depth > 0.0 && uSoftness > 0.0 && fog > .015) {
        vec3 blurred = color;
        float weights = 1.0;
        for (int i = 0; i < 4; i++) {
            vec2 offset = vec2(i == 0 ? 1 : i == 1 ? -1 : 0, i == 2 ? 1 : i == 3 ? -1 : 0);
            vec2 sampleUv = uv + offset * (1.0 + uSoftness * 2.0) / uResolution;
            float weight = exp(-abs(texture(uDepth, sampleUv).r - depth) * 4000.0);
            blurred += texture(uScene, sampleUv).rgb * weight;
            weights += weight;
        }
        color = mix(color, blurred / weights, fog * uSoftness * .65);
    }
    color = mix(color, fogColor, clamp(fog, 0.0, .9));

    // Screen-space light shafts, occluded by the world depth texture.
    if (uRays > .001 && uSunScreen.z > 0.0 && uOutside > .01) {
        vec2 sampleUv = uv;
        int raySteps = uLight > .5 ? 12 : 20;
        vec2 stepUv = (uSunScreen.xy - uv) / float(raySteps);
        float illumination = 0.0, attenuation = 1.0, fade = pow(.94, 20.0 / float(raySteps));
        for (int i = 0; i < raySteps; i++) {
            sampleUv += stepUv;
            if (all(greaterThanEqual(sampleUv,vec2(0.0))) && all(lessThanEqual(sampleUv,vec2(1.0))))
                illumination += (texture(uDepth, sampleUv).r <= 0.0 ? 1.0 : 0.0) * attenuation;
            attenuation *= fade;
        }
        float glow = pow(sunFacing, 12.0);
        color += uSunColor * illumination / float(raySteps) * glow * uRays * uSunScreen.z * .32 * uOutside;
    }
    if (uMode != 0) {
        vec3 tint = uMode == 1 ? vec3(1.06,1.01,.92) : uMode == 2 ? vec3(.94,.98,1.03) : vec3(1.08,.92,.82);
        vec3 graded = color * tint;
        if (uMode == 2) graded = mix(graded, vec3(dot(graded, vec3(.2126,.7152,.0722))), .16);
        color = mix(color, graded, uGrade);
        vec2 q = uv * 2.0 - 1.0;
        float edge = smoothstep(.35,1.45,dot(q,q));
        color *= 1.0 - edge * uVignette * .16;
        if (uMode == 2) {
            float frost = pow(edge, 3.0) * uVignette * .035;
            color = mix(color, vec3(.79,.9,1.0), frost);
        }
        if (uMode == 1) color += vec3(.14,.09,.035) * edge * uVignette * pow(sunFacing,3.0);
    }
    }
    // Apply after the other atmosphere operations, including when those are switched off.
    float customFog = customFogAmount(sky ? max(uDistance, FogTintDistance.w) : distanceToSurface);
    if (sky) customFog *= pow(1.0 - clamp(ray.y, 0.0, 1.0), 4.0) * .8;
    color = mix(color, FogTintDistance.rgb, customFog);
    if (uAtmosphereEnabled > .5 && uMode != 0 && uAmount > 0.0 && uOutside > .01) {
        float particleDepth = sky ? 1000.0 : distanceToSurface;
        vec4 particles;
        if (uMode == 1) {
            particles = autumnLeaves(ray, particleDepth, angularPixel);
        } else if (uMode == 2 && SeasonalControls.z > .5) {
            particles = snowfall(ray, particleDepth, angularPixel);
        } else {
            if (uMode == 2) {
                vec4 farParticles = particleLayer(ray, particleDepth, angularPixel, 1);
                color = color * (1.0 - farParticles.a) + farParticles.rgb;
            }
            particles = particleLayer(ray, particleDepth, angularPixel, 0);
        }
        color = color * (1.0 - particles.a) + particles.rgb;
    }
    fragColor = vec4(clamp(color, 0.0, 1.0), original.a);
}
