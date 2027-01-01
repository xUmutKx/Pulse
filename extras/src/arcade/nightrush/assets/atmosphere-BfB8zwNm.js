const e=`uniform float uTime;
uniform float uWeatherTime;
uniform float uTheme;
uniform float uStudio;
uniform float uReflection;
uniform float uTunnel;
uniform mat3 uCityFrame;
uniform vec3 uCityShift;
uniform vec3 uGravity;
uniform float uBlackout;
uniform float uDanger;
uniform float uStorm;
uniform vec4 uMouth;
uniform vec4 uPlane;
uniform vec3 uSky;
uniform vec3 uHorizon;
uniform vec3 uFog;
uniform vec3 uPrimary;
uniform vec3 uSecondary;
uniform vec3 uSun;
uniform vec3 uSceneSun;
uniform highp sampler2DShadow uSunDepth;
uniform mat4 uSunVP;
uniform vec2 uSunTexel;
uniform sampler2D uNoise;
const float PI=3.141592653589793;
// Ambient light remaining on Aurora Pass during a power cut. Apply only to
// the unlit terms, never to the headlamps, emergency guidance or discharges.
const float passAmbient=.53;
float sat(float x) {return clamp(x,0.,1.);}
float sq(float x) {return x*x;}
float sunVisibility(vec3 world) {
  // Static shadows are valid only while the city and road share a frame.
  if(uSunTexel.x==0. || uGravity.y>-.81) return 1.;
  vec3 p=(uSunVP*vec4(world,1.)).xyz*.5+.5;
  vec2 edge=min(p.xy,1.-p.xy);
  float coverage=smoothstep(.0,.045,min(edge.x,edge.y))*smoothstep(.81,.999,-uGravity.y);
  if(coverage<=0.) return 1.;
  p.z-=.000071;
  // Each hardware comparison covers a two-by-two footprint. A second
  // diagonal pair softens the long penumbra at low solar elevations.
  vec2 d=uSunTexel*vec2(.53,.44);
  float visibility=texture(uSunDepth,p+vec3( d.x, d.y,0.))
                  +texture(uSunDepth,p+vec3(-d.x, d.y,0.))
                  +texture(uSunDepth,p+vec3( d.x,-d.y,0.))
                  +texture(uSunDepth,p+vec3(-d.x,-d.y,0.));
  return mix(1.,.25*visibility,coverage);
}
float hash21(vec2 q) {
  vec3 p=fract(vec3(q.xyx)*vec3(.1031,.103,.0973));
  p+=dot(p,p.yzx+33.33);
  return fract((p.x+p.y)*p.z);
}
// The ocean, sky and mist meet at the same horizon. Warm forward scattering
// is confined to the sunward horizon instead of tinting every street orange.
vec3 horizonLight(vec3 ray) {
  if(uDanger>.5) return mix(uFog,uHorizon,.59)+uStorm*vec3(.007,.012,.019);
  float facing=sat(dot(ray,uSun));
  float sun=sq(sq(facing));
  if(uTheme==1.) return vec3(.475,.369,.412)+vec3(.472,.196,.011)*sun+vec3(.135,.124,.041)*sq(sun);
  if(uTheme==3.) return vec3(.633,.634,.738)+vec3(.273,.112,.026)*sun;
  return mix(uFog,uHorizon,.48)+vec3(.054,.087,.134)*sq(sun);
}
vec3 fogged(vec3 rgb, vec3 world) {
  vec3 delta=world-cameraPosition;
  float d=length(delta);
  // Base fog begins at five metres. Street, bank and tunnel haze start farther out.
  if(d<=5.) return rgb;
  vec3 ray=delta/max(.001,d);
  vec3 city=world;
  if(uGravity.y> -1.) {
    ray=ray*uCityFrame;
    if(uTheme!=0.) city=(world-uCityShift)*uCityFrame;
  }
  float density=uTheme==0.?.00348:uTheme==1.?.00172:uTheme==2.?.00262:.00221;
  if(uTheme==4.) density=.00089*(1.-.61*smoothstep(169.,622.,city.y));
  if(uDanger>.5) density=.0076+.0074*uStorm;
  float lift=smoothstep(9.,153.,city.y);
  float depth=max(0.,d-5.)*mix(density*(1.-.19*lift),.00725,uStudio);
  float f=1.-exp(-pow(depth,1.24));
  vec3 haze=mix(uFog*.84,horizonLight(ray),.23+.77*smoothstep(42.,580.,d));
  // The lower edge of the mountain silhouettes picks up more sea haze
  // than their summits. Preserve a little contrast even across the bay.
  if(uTheme==1.) {
    float layer=smoothstep(.0,.092,ray.y);
    haze*=1.-.17*layer;
    f*=1.-(.08+.073*layer)*smoothstep(319.,1050.,d);
  }
  if(uTheme==0.) {
    float street=(1.-smoothstep(9.,44.,city.y))*smoothstep(18.,127.,d);
    haze+=vec3(.017,.038,.056)*street;
    f+=(1.-f)*street*.087;
  }
  haze=mix(haze,uSky,.57*lift*smoothstep(.06,.59,ray.y));
  // Beyond the warm horizon, the shaded cloud deck also darkens the mist
  // between the high roofs. Keep their silhouettes below sky brightness.
  if(uTheme==3.) haze*=1.-.34*smoothstep(.013,.162,ray.y)*(1.-smoothstep(.39,.9,dot(ray,uSun)))*smoothstep(280.,782.,d);
  if(uStudio>.5) {
    float key=pow(sat(dot(ray,normalize(vec3(.642,.082,-.758)))),36.);
    haze=mix(vec3(.164,.118,.36),vec3(.117,.51,.88),key);
    haze+=vec3(.31,.021,.16)*pow(sat(dot(ray,normalize(vec3(.84,.125,-.54)))),108.);
    haze+=vec3(.15,.18,.25)*pow(sat(dot(ray,uSun)),7.);
  }
  if(uTheme==3. && city.y<58.) {
    // Low banks pool around the lower streets. Erode the boundary with a
    // finer cloud layer so that only some towers disappear into the mist.
    vec2 p=city.xz*.0018+uWeatherTime*vec2(.00038,.00016);
    float bank=textureLod(uNoise,p,1.).r;
    float edges=textureLod(uNoise,p*4.13+.37,1.).r;
    float level=116.*(bank-.46)+45.*(edges-.49);
    float cover=smoothstep(-23.,30.,level-city.y)*smoothstep(9.,106.,d);
    float breaks=smoothstep(.24,.6,bank+.39*(edges-.5));
    vec3 mist=mix(vec3(.622,.632,.73),horizonLight(ray),.51);
    rgb=mix(rgb,mist,cover*(.21+.54*breaks));
  }
  // The haze in the bore ends at the lintel. A building beyond the
  // portal is already in daylight while the eye adapts inside the tunnel.
  float openAir=uMouth.w*smoothstep(-5.,9.,dot(uMouth.xy,world.xz)+uMouth.z);
  float inside=uTunnel*(1.-openAir);
  f=mix(f,.95*(1.-exp(-.016*max(0.,d-17.))),inside*.85);
  if(uDanger>.5) haze*=passAmbient;
  vec3 tunnelHaze=uDanger>.5?vec3(.013,.022,.042)*passAmbient:vec3(.081,.079,.094);
  return mix(rgb,mix(haze,tunnelHaze,inside*.88),f);
}
`;export{e as a};
