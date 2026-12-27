#version 330
in vec3 skyDirection;
flat in vec4 skySettings;
flat in float skyTime;
out vec4 fragColor;

// Original, bounded procedural sky. All noise is sampled in 3D, without a
// longitude seam, pole singularity, external textures or per-pixel ray marching.
float hash3(vec3 p) {
    p = fract(p * 0.1031);
    p += dot(p, p.yzx + 33.33);
    return fract((p.x + p.y) * p.z);
}
float noise3(vec3 p) {
    vec3 i = floor(p), f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    return mix(mix(mix(hash3(i), hash3(i+vec3(1,0,0)), f.x),
                   mix(hash3(i+vec3(0,1,0)), hash3(i+vec3(1,1,0)), f.x), f.y),
               mix(mix(hash3(i+vec3(0,0,1)), hash3(i+vec3(1,0,1)), f.x),
                   mix(hash3(i+vec3(0,1,1)), hash3(i+vec3(1,1,1)), f.x), f.y), f.z);
}
float fbm(vec3 p) {
    float n = 0.0, a = 0.5;
    for (int i=0; i<4; i++) { n += a * noise3(p); p = p * 2.03 + vec3(13.1,7.7,3.4); a *= 0.5; }
    return n;
}
vec3 stars(vec3 d, float time) {
    vec3 p = d * 165.0;
    vec3 cell = floor(p), f = fract(p) - 0.5;
    float seed = hash3(cell);
    float aa = max(length(fwidth(p)) * 0.4, 0.05);
    float point = 1.0 - smoothstep(0.07, 0.07 + aa, length(f));
    float bright = smoothstep(0.93, 0.997, seed);
    float twinkle = 0.82 + 0.18 * sin(time * 0.7 + seed * 173.0);
    return mix(vec3(0.63,0.77,1.0),vec3(1.0,0.89,0.73),seed) * point * bright * twinkle * 1.65;
}
vec3 sunset(vec3 d, float t) {
    float h = max(d.y, 0.0);
    vec3 col = mix(vec3(0.94,0.46,0.27),vec3(0.45,0.31,0.52),smoothstep(0.0,0.32,h));
    col = mix(col,vec3(0.12,0.20,0.40),smoothstep(0.25,1.0,h));
    vec3 sun = normalize(vec3(-0.65,0.105,-0.75));
    float angle = acos(clamp(dot(d,sun),-1.0,1.0));
    col += vec3(0.55,0.24,0.08) * exp(-angle*angle*6.0);
    col = mix(col,vec3(1.0,0.92,0.67),1.0-smoothstep(0.028,0.033,angle));
    // Thin high clouds with warm illuminated edges, darker violet undersides.
    vec3 p = d * vec3(4.5,15.0,4.5) + vec3(t*0.008,0,t*0.004);
    float n = fbm(p);
    float cover = smoothstep(0.43,0.68,n) * smoothstep(-0.025,0.10,d.y);
    float edges = smoothstep(0.43,0.54,n) * (1.0-smoothstep(0.54,0.65,n));
    vec3 cloud = mix(vec3(0.22,0.19,0.34),vec3(0.96,0.55,0.36),exp(-angle*angle*0.8));
    cloud += edges * vec3(0.30,0.18,0.14);
    col = mix(col,cloud,cover*0.84);
    return mix(vec3(0.43,0.26,0.31),col,smoothstep(-0.28,0.03,d.y));
}
vec3 cosmic(vec3 d, float t) {
    vec3 col = mix(vec3(0.045,0.055,0.11),vec3(0.007,0.012,0.033),smoothstep(0.0,0.9,d.y));
    vec3 axis = normalize(vec3(0.35,0.75,0.56));
    float bandDistance = dot(d,axis) * 3.6;
    float band = exp(-(bandDistance * bandDistance));
    float n = fbm(d*5.0+vec3(4.7,2.1,8.4));
    float detail = fbm(d*15.0+vec3(3.1,9.7,2.4));
    float clouds = smoothstep(0.27,0.75,n) * band;
    vec3 nebula = mix(vec3(0.12,0.19,0.42),vec3(0.46,0.13,0.37),smoothstep(0.3,0.65,detail));
    col += nebula * clouds * 1.6;
    col += vec3(0.26,0.34,0.42) * band * pow(detail,3.0) * 1.8;
    col *= 1.0 - smoothstep(0.48,0.7,detail) * band * 0.7;
    col += stars(d,t) * smoothstep(-0.1,0.15,d.y);
    return mix(vec3(0.035,0.043,0.075),col,smoothstep(-0.23,0.04,d.y));
}
vec3 aurora(vec3 d, float t) {
    vec3 col = mix(vec3(0.035,0.105,0.14),vec3(0.008,0.016,0.052),smoothstep(0.0,0.85,d.y));
    col += stars(d,t) * 0.85 * smoothstep(0.0,0.18,d.y);
    // Two broad flowing curtains: sine folds, finely striated pillars, green
    // lower edge transitioning into teal and violet at the translucent top.
    for (int i=0; i<2; i++) {
        float k = float(i), phase = t*0.045 + k*2.2;
        float fold = sin(d.x*4.6+d.z*2.9+phase)*0.10
                   + sin(d.z*8.0-d.x*3.0-phase*0.8)*0.035;
        float base = 0.17 + k*0.19 + fold;
        float y = d.y-base;
        float curtain = smoothstep(-0.025,0.02,y) * exp(-max(y,0.0)*(9.0-k*2.0));
        float strands = 0.52 + 0.28*noise3(vec3(d.x*85.0,d.z*85.0,phase))
                              + 0.20*sin(d.x*135.0+d.z*98.0+phase*1.2);
        float shape = smoothstep(-0.8,0.5,d.z+k*0.4);
        vec3 tint = mix(vec3(0.10,0.83,0.49),vec3(0.28,0.39,0.86),smoothstep(0.03,0.30,y));
        tint = mix(tint,vec3(0.47,0.20,0.57),smoothstep(0.22,0.44,y));
        col += tint * curtain * strands * shape * (0.85-k*0.2);
    }
    return mix(vec3(0.028,0.065,0.09),col,smoothstep(-0.22,0.05,d.y));
}
vec3 cottonCandy(vec3 d, float t) {
    float h = max(d.y, 0.0);
    vec3 col = mix(vec3(0.98,0.68,0.78),vec3(0.38,0.67,0.91),smoothstep(0.0,0.85,h));
    vec3 drift = vec3(t*0.008,0.0,t*0.004);
    vec3 p = d*vec3(4.0,10.5,4.0) + drift;
    float n = fbm(p);
    float cover = smoothstep(0.36,0.60,n)*smoothstep(-0.02,0.16,d.y);
    vec3 cloud = mix(vec3(0.73,0.48,0.76),vec3(1.0,0.88,0.92),smoothstep(0.38,0.70,fbm(p+vec3(-0.4,0.7,0.1))));
    col = mix(col,cloud,cover*0.93);
    return mix(vec3(0.70,0.49,0.64),col,smoothstep(-0.24,0.05,d.y));
}

vec3 stormfront(vec3 d, float t) {
    float h = max(d.y, 0.0);
    vec3 col = mix(vec3(0.56,0.61,0.70),vec3(0.19,0.28,0.43),smoothstep(0.0,0.78,h));
    vec3 p = d*vec3(4.5,9.5,4.5) + vec3(t*0.018,0.0,-t*0.009);
    float n = fbm(p);
    float rim = smoothstep(0.35,0.48,n)*(1.0-smoothstep(0.49,0.61,n));
    float opening = exp(-5.0*max(0.0,1.0-dot(d,normalize(vec3(-0.8,0.22,0.5)))));
    vec3 cloud = mix(vec3(0.09,0.14,0.23),vec3(0.42,0.49,0.59),rim*(0.62+0.38*opening));
    col += opening*vec3(0.18,0.13,0.11);
    col = mix(col,cloud,smoothstep(0.32,0.59,n)*smoothstep(-0.02,0.22,d.y));
    return mix(vec3(0.24,0.28,0.36),col,smoothstep(-0.23,0.04,d.y));
}

vec3 moonlit(vec3 d, float t) {
    vec3 moon = normalize(vec3(0.64,0.47,-0.65));
    vec3 shadow = normalize(moon+vec3(0.040,0.022,0.038));
    float distanceToMoon = length(d-moon);
    float disc = 1.0-smoothstep(0.077,0.081,distanceToMoon);
    float crescent = disc*smoothstep(0.071,0.077,length(d-shadow));
    vec3 col = mix(vec3(0.14,0.24,0.38),vec3(0.025,0.044,0.13),smoothstep(0.0,0.72,d.y));
    col += exp(-distanceToMoon*distanceToMoon*19.0)*vec3(0.15,0.22,0.38);
    col += stars(d,t)*(1.0-disc)*smoothstep(0.03,0.28,d.y)*0.82;
    col = mix(col,vec3(0.78,0.88,1.0),crescent);
    float haze = fbm(d*vec3(5.0,18.0,5.0)+vec3(t*0.007,2.4,1.7));
    col = mix(col,col*0.56+vec3(0.08,0.13,0.21),smoothstep(0.43,0.69,haze));
    return mix(vec3(0.075,0.12,0.23),col,smoothstep(-0.22,0.03,d.y));
}

vec3 ringedPlanet(vec3 d, float t) {
    vec3 col = mix(vec3(0.27,0.13,0.28),vec3(0.046,0.027,0.12),smoothstep(0.0,0.82,d.y));
    col += stars(d,t)*smoothstep(0.02,0.24,d.y)*0.8;
    vec3 center = normalize(vec3(-0.62,0.51,0.60));
    vec3 right = normalize(cross(vec3(0,1,0),center));
    vec3 up = cross(center,right);
    vec2 p = vec2(dot(d,right), dot(d,up));
    p = mat2(0.94,-0.342,0.342,0.94)*p;
    float radius = length(p);
    float ellipse = length(p/vec2(1.0,0.32));
    float facing = smoothstep(0.85,0.95,dot(d,center));
    float ring = smoothstep(0.17,0.18,ellipse)*(1.0-smoothstep(0.33,0.345,ellipse))*facing;
    float bands = 0.56+0.22*sin(ellipse*230.0)+0.12*sin(ellipse*87.0);
    vec3 ringColor = mix(vec3(0.55,0.38,0.68),vec3(1.0,0.76,0.59),smoothstep(0.18,0.34,ellipse));
    col = mix(col,ringColor,ring*bands);
    vec3 normal = vec3(p/0.145,sqrt(max(0.0,1.0-dot(p,p)/(0.145*0.145))));
    float light = clamp(dot(normal,normalize(vec3(-0.55,0.45,0.7))),0.0,1.0);
    float stripe = 0.5+0.5*sin(p.y*123.0+noise3(vec3(p*15.0,t*0.006))*2.0);
    vec3 planet = mix(vec3(0.30,0.17,0.41),vec3(0.91,0.55,0.53),light)*(0.82+0.18*stripe);
    col = mix(col,planet,(1.0-smoothstep(0.142,0.146,radius))*facing);
    col = mix(col,ringColor,ring*bands*smoothstep(0.0,0.006,-p.y));
    return mix(vec3(0.14,0.075,0.19),col,smoothstep(-0.24,0.04,d.y));
}

void main() {
    vec3 d = normalize(skyDirection);
    int theme = int(skySettings.r*255.0+0.5);
    vec3 col;
    switch (theme) {
        case 1: col = sunset(d,skyTime); break;
        case 2: col = cosmic(d,skyTime); break;
        case 3: col = aurora(d,skyTime); break;
        case 4: col = cottonCandy(d,skyTime); break;
        case 5: col = stormfront(d,skyTime); break;
        case 6: col = moonlit(d,skyTime); break;
        case 7: col = ringedPlanet(d,skyTime); break;
        default: discard;
    }
    // Follow rain brightness without changing server weather or world lighting.
    col = mix(col*0.45,col,0.35+0.65*skySettings.b);
    fragColor = vec4(clamp(col,0.0,1.0),skySettings.g);
}
