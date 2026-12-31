import * as T from 'three'
import {mergeGeometries} from 'three/examples/jsm/utils/BufferGeometryUtils.js'
import {Kit,V,PI,random,type Pin} from './art'
import {pavement} from './river'
import {loadShelter,simpleShelter,timetable,type Shelter} from './shelter'
import {wetLayer,wetRoad} from './wetRoad'
import {buildStores} from './stores'
import {residents} from './people'
import {coach,seatEye} from './bus'
import {blocked,facePlace,siteAt,walk,type Position} from './walk'
import type {World} from '../game'

export type Target={id:string;title:string;x:number;y:number;dist:number;primary:boolean}
type Callbacks={
  pins:(pins:Target[])=>void
  arrive:(site:string)=>void
  moved:(p:Position)=>void
}
const small=matchMedia('(prefers-reduced-motion: reduce)')
function foldCharacter(group:T.Group,material:T.Material){
  const parts:T.BufferGeometry[]=[]
  group.updateWorldMatrix(true,true)
  const inv=group.matrixWorld.clone().invert()
  group.traverse(node=>{
    if(!(node instanceof T.Mesh))return
    const geom=node.geometry.clone()
    geom.applyMatrix4(new T.Matrix4().multiplyMatrices(inv,node.matrixWorld))
    const colors=new Float32Array(geom.attributes.position.count*3)
    for(let i=0;i<colors.length;i+=3)node.material.color.toArray(colors,i)
    geom.setAttribute('color',new T.BufferAttribute(colors,3))
    parts.push(geom)
  })
  if(!parts.length)return
  const joined=mergeGeometries(parts)
  group.clear()
  group.add(new T.Mesh(joined,material))
  parts.forEach(part=>part.dispose())
}
function free(root:T.Object3D){
  const geo=new Set<T.BufferGeometry>(),mats=new Set<T.Material>()
  const maps=new Set<T.Texture>()
  root.traverse(o=>{
    if(o instanceof T.Mesh||o instanceof T.LineSegments){
      geo.add(o.geometry)
      const a=Array.isArray(o.material)?o.material:[o.material]
      a.forEach(m=>mats.add(m))
      if(o instanceof T.InstancedMesh)o.dispose()
    }
  })
  for(const mat of mats){
    const map=(mat as T.MeshBasicMaterial).map
    if(map&&!map.isRenderTargetTexture)maps.add(map)
    mat.dispose()
  }
  for(const map of maps)map.dispose()
  for(const item of geo)item.dispose()
}

function sky(scene:T.Scene,night:boolean,late:boolean){
  const top=night?0x031b30:late?0x6c8997:0x6999ae
  const edge=night?0x32627a:late?0xf6bc86:0xece7ce
  scene.fog=new T.FogExp2(night?0x204259:late?0xd8a47c:0xc5d2c9,night?.028:.015)
  const dome=new T.Mesh(new T.SphereGeometry(110,24,18),new T.ShaderMaterial({
    side:T.BackSide,depthWrite:false,
    uniforms:{zenith:{value:new T.Color(top)},horizon:{value:new T.Color(edge)}},
    vertexShader:'varying vec3 loc;void main(){loc=position; gl_Position=projectionMatrix*modelViewMatrix*vec4(position,1.0);}',
    fragmentShader:`varying vec3 loc;uniform vec3 zenith;uniform vec3 horizon;
    void main(){vec3 v=normalize(loc);float h=clamp(v.y*1.6,0.0,1.0);
      gl_FragColor=vec4(mix(horizon,zenith,smoothstep(0.,1.,h)),1.);
      #include <colorspace_fragment>
    }`
  }))
  scene.add(dome)
  const hemi=new T.HemisphereLight(night?0x91cff9:0xfff5e1,night?0x827380:0xffecdb,night?.65:1.68)
  const sun=new T.DirectionalLight(night?0x72c8ff:late?0xffcc8f:0xffebc5,night?.88:2.23)
  sun.position.set(23,late?12:27,-17);sun.castShadow=!night
  Object.assign(sun.shadow.camera,{left:-38,right:38,top:38,bottom:-38,far:112})
  sun.shadow.mapSize.set(1536,1536)
  sun.shadow.bias=-.00045;sun.shadow.normalBias=.035
  scene.add(hemi,sun)
  return sun
}
function storm(){
  const r=random(62),p=new Float32Array(1650*6)
  for(let i=0;i<p.length;i+=6){
    p[i]=r()*38-19;p[i+1]=r()*13;p[i+2]=r()*58-29
    p[i+3]=p[i]-.029;p[i+4]=p[i+1]+r()*.3+.07;p[i+5]=p[i+2]+.023
  }
  const geo=new T.BufferGeometry()
  const points=new T.BufferAttribute(p,3).setUsage(T.DynamicDrawUsage)
  geo.setAttribute('position',points)
  const lines=new T.LineSegments(geo,new T.LineBasicMaterial({color:0xd4e5ef,opacity:.29,transparent:true,depthWrite:false}))
  function fall(dt:number){
    for(let i=0;i<p.length;i+=6){
      const bottom=(p[i]<-5.75&&p[i+1]<4.12)||(p[i]>.35&&p[i]<3.1&&p[i+2]>-.45&&p[i+2]<9.29&&p[i+1]<3.16)||
        (p[i]>6.18&&p[i]<8.23&&p[i+2]<-1.56&&p[i+2]>-6.24&&p[i+1]<2.84)
      const dy=bottom||p[i+1]<0?12:-dt*6.2
      p[i+1]+=dy;p[i+4]+=dy
    }
    points.needsUpdate=true
  }
  fall(0)
  return {lines,fall}
}
function assemble(w:World,renderer:T.WebGLRenderer){
  const kit=new Kit(),scene=new T.Scene()
  const night=w.time>=1130,late=w.time>=990
  const sun=sky(scene,night,late)
  const river=pavement(kit,night)
  const wet=night&&renderer.extensions.has('EXT_color_buffer_float')?wetRoad():null
  if(wet)scene.add(wet)
  buildStores(kit,night,w.marks)
  const bus=coach(kit)
  const before=kit.root.children.length
  const people=residents(kit,night,w.marks)
  const bodies=new T.MeshLambertMaterial({vertexColors:true})
  for(const g of kit.root.children.slice(before))if(g instanceof T.Group)foldCharacter(g,bodies)
  const sprinkle=storm()
  if(night)scene.add(sprinkle.lines)
  scene.add(kit.root)
  kit.batch()
  if(!night){
    kit.root.traverse(m=>{
      if(m instanceof T.Mesh && !m.material.transparent){
        m.castShadow=true;m.receiveShadow=true
      }
    })
    renderer.shadowMap.needsUpdate=true
  }
  renderer.shadowMap.enabled=!night
  return {scene,bus,people,kit,river,night,sprinkle,clear(){
    wet?.getRenderTarget().dispose()
    free(scene);sun.shadow.dispose();bus.dispose();if(!night)free(sprinkle.lines)
  }}
}
function signature(w:World){return [w.time<990?'day':w.time<1130?'sunset':'night',w.marks.includes('rack'),w.marks.includes('portrait')].join('/')}
export function renderCity(canvas:HTMLCanvasElement,initial:World,events:Callbacks){
  const renderer=new T.WebGLRenderer({canvas,antialias:true,powerPreference:'high-performance',alpha:false})
  renderer.shadowMap.type=T.PCFShadowMap
  renderer.shadowMap.autoUpdate=false
  renderer.setPixelRatio(Math.min(devicePixelRatio,1.45))
  const camera=new T.PerspectiveCamera(66,1,.027,161)
  camera.layers.enable(wetLayer)
  camera.rotation.order='YXZ'
  let world=initial,city=assemble(world,renderer)
  let pose=facePlace(world.place)
  let shelter=simpleShelter(),incoming:Shelter|undefined,released=false
  let walls=city.kit.colliders
  function placeShelter(){
    // Reparent before disposing the previous city. Shadow maps are static.
    city.scene.add(shelter.root)
    walls=city.kit.colliders.concat(shelter.colliders)
    if(!city.night)renderer.shadowMap.needsUpdate=true
  }
  placeShelter()
  canvas.dataset.shelter='loading'
  loadShelter().then(model=>{
    if(released)free(model.root)
    else incoming=model
  }).catch(error=>{
    if(released)return
    canvas.dataset.shelter='fallback'
    console.warn('沿江路模型加载失败，保留简易站亭。',error)
  })
  let id=0,previous=0,changing=false,stable=0,viewHeight=1.65,wipeStart=-100,closing=-10
  let pitchAim=0,panAim=0,autoPan=false
  const keys=new Set<string>()
  const stick={f:0,r:0}
  const time=()=>performance.now()/1000
  const view=(p:Position)=>{
    pose={...p};autoPan=false
    if(p.seated&&camera.aspect<.93)pose.pitch=-.14
    viewHeight=p.seated?seatEye.y:1.63
    events.moved({...pose})
  }
  const look=(x:number,y:number)=>{
    autoPan=false
    pose.yaw-=x*.0044;pose.pitch=T.MathUtils.clamp(pose.pitch-y*.004,-1.19,1.04)
  }
  const size=()=>{
    const {clientWidth:w,clientHeight:h}=canvas
    if(!w||!h)return
    camera.aspect=w/h
    camera.fov=camera.aspect<.83?87:camera.aspect>2.06?64:70
    renderer.setSize(w,h,false);camera.updateProjectionMatrix()
  }
  size();view(pose)
  const observer=new ResizeObserver(size);observer.observe(canvas)
  const cabPins:Pin[]=[
    ['mirror','看后视镜',.69,2.15,.67],['wiper','拨雨刮',.6,1.28,.78],['meter','看时间',1.01,1.34,.78],
    ['door','车门开关',1.92,1.33,.77]
  ].map(([key,label,x,y,z])=>({key:String(key),label:String(label),pos:V(+x,+y,+z),site:'cab',reach:3}))
  const project=(point:T.Vector3)=>{
    const v=point.clone().project(camera)
    if(v.z>1||v.z<0||Math.abs(v.x)>.995||Math.abs(v.y)>.94)return
    return {x:50+50*v.x,y:50-50*v.y}
  }
  let pins:Target[]=[],pendingSite='',lastPins=0
  function updatePins(force=false){
    const seated=pose.seated
    const busZone=pose.z>-.5&&pose.z<3.25&&pose.x>=1.39&&pose.x<5.6
    const opts=world.options
    const pinSet:Pin[]=seated?[...cabPins]:city.kit.pins.filter(p=>p.site===world.place&&opts.some(a=>a.id===p.key))
    if(!seated&&busZone)pinSet.push({key:'sit',site:'cab',label:world.place==='cab'?'坐回驾驶座':'去接末班车',pos:V(2.22,1.34,1.45),reach:3.9})
    if(!seated&&world.place==='cab'){
      pinSet.push({key:'read',site:'street',label:'看站牌',pos:timetable,reach:4})
      pinSet.push({key:'see',site:'street',label:'看看她',pos:world.atStop?V(3.51,1.6,.61):V(5.07,1.58,-5.2-(1302-world.time)*2),reach:4.7})
    }
    if(seated&&time()-wipeStart<20)pinSet.push({key:'see',site:'cab',label:world.atStop?'到站了':'赶车的人',pos:world.atStop?V(3.51,1.62,.61):V(5.07,1.58,-5.2-(1302-world.time)*2),reach:21})
    const result:Target[]=[]
    for(const p of pinSet){
      const dist=camera.position.distanceTo(p.pos)
      if(dist>p.reach)continue
      const xy=project(p.pos)
      if(!xy)continue
      result.push({...xy,id:p.key,title:p.label,dist,primary:false})
    }
    result.sort((a,b)=>(Math.hypot(a.x-50,a.y-50)+a.dist*.75)-(Math.hypot(b.x-50,b.y-50)+b.dist*.75))
    if(seated&&wipeStart<0){
      const wiper=result.findIndex(p=>p.id==='wiper')
      if(wiper>0)result.unshift(result.splice(wiper,1)[0])
    }
    if(result.length)result[0].primary=true
    if(force||result.length!==pins.length||result.some((a,i)=>a.id!==pins[i].id||Math.abs(a.x-pins[i].x)+Math.abs(a.y-pins[i].y)>.18)){
      pins=result;events.pins(result)
    }
  }
  let paused=false,walked=0
  function frame(ms:number){
    id=requestAnimationFrame(frame)
    if(document.hidden||ms-previous<16||paused)return
    const dt=Math.min(.084,(ms-previous)*.001),t=ms*.001
    previous=ms
    if(changing)return
    // An arriving model must never strand a player inside a new column.
    if(incoming&&(pose.seated||!blocked(pose.x,pose.z,incoming.colliders))){
      shelter.root.removeFromParent()
      free(shelter.root)
      shelter=incoming;incoming=undefined
      placeShelter()
      canvas.dataset.shelter='glb'
    }
    if(!paused&&pendingSite)pendingSite=''
    const press=(s:string)=>Number(keys.has(s))
    const forward=press('KeyW')-press('KeyS')+stick.f
    const right=press('KeyD')-press('KeyA')+stick.r
    if(keys.size){
      look((press('ArrowRight')-press('ArrowLeft'))*dt*390,(press('ArrowDown')-press('ArrowUp'))*dt*292)
    }
    if(autoPan){
      pose.yaw+=Math.atan2(Math.sin(panAim-pose.yaw),Math.cos(panAim-pose.yaw))*Math.min(1,dt*10)
      pose.pitch+= (pitchAim-pose.pitch)*Math.min(1,dt*10)
    }
    if(!pose.seated&&(forward||right)){
      walk(pose,forward,right,dt,walls)
      walked+=dt*10
      const s=siteAt(pose.x,pose.z)
      if(s&&s!==world.place&&pendingSite!==s&&world.options.some(o=>o.id==='go-'+s)){
        pendingSite=s;events.arrive(s)
      }
      viewHeight+=(pose.x>.35&&pose.x<3.04&&pose.z>0&&pose.z<9.4?2.065-viewHeight:1.63-viewHeight)*dt*11
    }
    const depart=t-closing<1.65?Math.min(1,(t-closing)*2.9):0
    const dz=depart?Math.max(0,t-closing-.39)**2*3.25:0
    city.bus.root.position.z=-dz
    const bob=!pose.seated&&(forward||right)&&!small.matches?.021*Math.sin(walked):0
    camera.position.set(pose.x,viewHeight+bob,pose.z-dz)
    camera.rotation.set(pose.pitch,pose.yaw,0,'YXZ');camera.updateMatrixWorld()
    city.people(world.time,t,world.atStop,world.place==='cab')
    city.river.offset.y=t*.008
    if(city.night&&!small.matches)city.sprinkle.fall(dt)
    const wipe=t-wipeStart
    city.bus.render(renderer,city.scene,world,t,wipe<=1?Math.sin(wipe*PI):0,depart,pose.seated)
    if(ms-lastPins>44){updatePins();lastPins=ms}
    renderer.render(city.scene,camera)
    stable++
    if(stable===2)canvas.dataset.ready='true'
  }
  id=requestAnimationFrame(frame)
  return {
    keys,stick,look,view,pose:()=>({...pose}),primary:()=>pins[0],
    setPaused(value:boolean){paused=value;if(value){keys.clear();stick.f=stick.r=0}},
    update(next:World,dest?:Position){
      changing=true
      try{
        if(signature(world)!==signature(next)){
          const prev=city
          city=assemble(next,renderer);placeShelter();prev.clear()
        }
        world=next;pendingSite=''
        if(dest)view(dest)
        updatePins(true)
      }finally{changing=false}
    },
    point(key:string){
      const p=[...cabPins,...city.kit.pins].find(p=>p.key===key)
      if(!p)return
      const dir=p.pos.clone().sub(camera.position).normalize()
      panAim=Math.atan2(-dir.x,-dir.z);pitchAim=Math.asin(dir.y)
      if(small.matches){pose.pitch=pitchAim;pose.yaw=panAim}
      autoPan=true
    },
    wipe(){wipeStart=time()},
    depart(){closing=time()},
    release(){
      released=true
      cancelAnimationFrame(id);observer.disconnect()
      if(incoming)free(incoming.root)
      city.clear();renderer.dispose();renderer.forceContextLoss()
    }
  }
}
export type City=ReturnType<typeof renderCity>
