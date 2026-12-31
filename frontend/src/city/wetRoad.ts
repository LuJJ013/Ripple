import * as T from 'three'
import {Reflector} from 'three/examples/jsm/objects/Reflector.js'

// One shared reflection for both pavements and the road. Only the player's
// camera sees this layer, so the rear-view mirror never starts a second pass.
export const wetLayer=1
export function wetRoad(){
  const shader={
    uniforms:{color:{value:null},tDiffuse:{value:null},textureMatrix:{value:null}},
    vertexShader:`
      varying vec4 projected;
      varying vec3 ground;
      uniform mat4 textureMatrix;
      void main(){
        projected=textureMatrix*vec4(position,1.);
        ground=(modelMatrix*vec4(position,1.)).xyz;
        gl_Position=projectionMatrix*viewMatrix*vec4(ground,1.);
      }`,
    fragmentShader:`
      varying vec4 projected;
      varying vec3 ground;
      uniform sampler2D tDiffuse;
      float hash(vec2 p){
        vec3 q=fract(p.xyx*vec3(.1031,.1030,.0973));
        q+=dot(q,q.yzx+33.33);
        return fract((q.x+q.y)*q.z);
      }
      float noise(vec2 p){
        vec2 cell=floor(p),f=fract(p);
        f=f*f*(3.-2.*f);
        return mix(mix(hash(cell),hash(cell+vec2(1,0)),f.x),
                   mix(hash(cell+vec2(0,1)),hash(cell+vec2(1)),f.x),f.y);
      }
      void main(){
        vec2 p=ground.xz;
        vec3 view=cameraPosition-ground;
        float distanceToEye=length(view);
        float fresnel=1.-clamp(view.y/distanceToEye,0.,1.);
        float mask=smoothstep(.28,.75,noise(p*1.2)*.63+noise(p*4.3)*.37);
        float ripple=noise(p*vec2(15.,46.))-.5;
        float fine=noise(p*vec2(90.,145.))-.5;
        vec2 warp=vec2(noise(p*vec2(4.,15.))-.5,ripple*2.+fine);
        vec2 uv=projected.xy/projected.w+warp*mix(.026,.009,mask);
        vec2 dy=vec2(.0007,.004+.009*(1.-mask));
        vec3 reflected=texture2D(tDiffuse,uv).rgb*.36;
        reflected+=(texture2D(tDiffuse,uv+dy).rgb+texture2D(tDiffuse,uv-dy).rgb)*.22;
        reflected+=(texture2D(tDiffuse,uv+dy*2.).rgb+texture2D(tDiffuse,uv-dy*2.).rgb)*.10;
        float wet=(.13+.41*mask+.3*fresnel+.11*fine)*(1.-smoothstep(17.,29.,distanceToEye));
        gl_FragColor=vec4(reflected*vec3(.94,1.08,1.22),wet);
        #include <colorspace_fragment>
      }`
  }
  const surface=new Reflector(new T.PlaneGeometry(17.5,64),{
    textureWidth:640,textureHeight:384,multisample:0,shader
  })
  surface.rotation.x=-Math.PI/2
  surface.position.set(3,.018,0)
  surface.layers.set(wetLayer)
  surface.renderOrder=-1
  Object.assign(surface.material,{transparent:true,depthWrite:false})
  return surface
}
