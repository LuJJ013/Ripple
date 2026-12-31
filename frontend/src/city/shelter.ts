import * as T from 'three'
import {Kit,PI,V,texture,random,type Wall} from './art'

// Y-up metres. The exported bench is centred on (0,0,0) and faces +X.
const x=7.16,z=-3.9
const signX=6.04,signZ=-6.54,signYaw=-.58
export const timetable=V(signX-.05,1.68,signZ+.068)
export type Shelter={root:T.Group;colliders:Wall[]}

export function platform(k:Kit,night:boolean){
  k.point('street','bench','坐一会儿',x-.12,.78,z,5.3)
  k.point('street','board','看站牌',timetable.x,timetable.y,timetable.z,7)
  k.point('street','crossing','观察路口',3.55,.045,-3.45,5.6)
  k.halo(x,.031,z,1.72,4.24,'#100c0a',.85)
  for(const side of [-1,1]){
    k.halo(x,.034,z+side*1.11,1.14,.52,'#100c0a',.77)
    k.halo(x+.16,.033,z+side*1.86,1.4,1.3,'#100c0a',.77)
  }
  k.halo(signX,.033,signZ,.58,.58)
  if(!night)return
  const tube=new T.PointLight(0xffd19a,10,6,1.75)
  tube.position.set(x-.44,2.21,z)
  const fill=new T.PointLight(0xffdcac,2.35,3.6,1.65)
  fill.position.set(signX-.6,2.38,signZ+1.04)
  const bounce=new T.PointLight(0xffd4a2,3.8,4.1,1.65)
  bounce.position.set(x-1.05,1.86,z+2.19)
  k.root.add(tube,fill,bounce)
  k.halo(x-.42,.024,z,4.85,6.5,'#ffb769',.16)
  for(const dz of [-.54,0,.54]){
    const glow=k.halo(x-.07,2.4,z+dz,1.3,1.3,'#ffb64e',.24)
    glow.rotation.set(0,-PI/2,0)
    glow.material.side=T.DoubleSide
  }
}

// Keep a separate draw tree so the fallback can be retired without touching
// the instanced buildings or their textures, even if dusk arrived mid-load.
export function simpleShelter():Shelter{
  const k=new Kit()
  for(const dz of [-2.1,2.1])for(const px of [7.88,6.01]){
    k.box(px,1.5,z+dz,.13,3,.12,'#235454')
    k.wall(px,z+dz,.18,.19)
  }
  const glass=new T.MeshBasicMaterial({color:'#73b5b4',transparent:true,opacity:.13,depthWrite:false})
  k.box(7.9,1.4,z,.04,2.7,4.25,glass);k.wall(7.9,z,.1,4.3)
  k.box(6.92,3,z,2.57,.21,4.96,'#23605d')
  k.box(6.72,2.87,z,.2,.06,3.68,'!#ffe8a6')
  k.label(5.614,2.88,z,4.64,.54,'沿江路     ·     07',-PI/2)
  k.box(signX,1.14,signZ,.1,2.28,.1,'#253339')
  k.label(timetable.x,timetable.y,timetable.z,.84,1.18,'07 路|沿江路|江湾站|21:40',signYaw,'#f1ebcf','#29433d')
  k.wall(signX,signZ,.72,.42)
  for(let i=0;i<4;i++){
    k.box(x-.23+i*.16,.52,z,.147,.083,2.94,'#b5733d')
    k.box(x+.32,.76+i*.125,z,.09,.11,2.94,'#ae6838')
  }
  for(const s of [-1,1])k.box(x,.28,z+s*1.23,.56,.5,.14,'#9b7748')
  k.wall(x,z,.72,3)
  k.batch()
  return k
}

function woodGrain(){
  const r=random(707)
  const map=texture(1024,256,c=>{
    c.fillStyle='#ead2bd';c.fillRect(0,0,1024,256)
    for(let i=0;i<1250;i++){
      const y=r()*256,s=r()*1024
      c.lineWidth=.25+r()*1.4
      c.strokeStyle=r()<.65?'#4a241320':'#fff6d941'
      c.beginPath()
      c.moveTo(s-420,y)
      c.bezierCurveTo(s-132,y+3,s+150,y-4,s+460,y+r()*5-2.5)
      c.stroke()
    }
  })
  map.wrapS=map.wrapT=T.RepeatWrapping
  return map
}

function finishModel(model:T.Group):Shelter{
  const root=new T.Group(),sign=new T.Group()
  const grain=woodGrain()
  // The text and posts are individual meshes. Turn the entire timetable
  // towards arriving players, without mirroring type or rotating the bench.
  model.updateMatrixWorld(true)
  const parts:T.Mesh[]=[]
  model.traverse(m=>{if(m instanceof T.Mesh)parts.push(m)})
  for(const mesh of parts){
    const mat=mesh.material as T.MeshStandardMaterial
    const box=new T.Box3().setFromObject(mesh)
    if(box.max.z< -2.7)sign.attach(mesh)
    if(mat.name.startsWith('柚木')){
      const g=mesh.geometry,p=g.getAttribute('position')
      const uv=new Float32Array(p.count*2)
      for(let i=0;i<p.count;i++){
        uv[i*2]=p.getZ(i)*.35+.5
        uv[i*2+1]=(p.getX(i)+p.getY(i))*1.54
      }
      g.setAttribute('uv',new T.BufferAttribute(uv,2))
      mat.map=grain
      mat.roughness=.42
    }
    if(mat.name==='琥珀色烤漆')mat.roughness=.44
    if(mat.name==='雨棚灯管')mat.emissiveIntensity=2.6
    if(mat.name==='站牌字')mat.emissiveIntensity=.42
    mesh.castShadow=true;mesh.receiveShadow=true
  }
  if(!sign.children.length||!parts.some(m=>m.material instanceof T.MeshStandardMaterial&&m.material.map===grain)){
    throw Error('Unexpected Yanjiang shelter layout')
  }
  model.rotation.y=PI
  model.position.set(x,.006,z)
  sign.rotation.y=signYaw
  sign.position.copy(V(signX,0,signZ).sub(V(.385,0,-2.98).applyAxisAngle(V(0,1,0),signYaw)))
  root.add(model,sign)
  const colliders:Wall[]=[
    [x-.37,z-1.43,x+.45,z+1.43], // seat, back and iron feet
    [signX-.31,signZ-.23,signX+.31,signZ+.23],
    [x-.21,z-2.05,x+.25,z-1.63], // single bucket
    [x-.5,z+1.58,x+.86,z+2.51]   // pots and sunflowers
  ]
  for(const dz of [-1.83,1.83])colliders.push([x+.27,z+dz-.15,x+.57,z+dz+.15])
  return {root,colliders}
}

// Cache only immutable bytes across Mondays. Each mounted renderer owns its
// geometry and maps, and keeps that one instance through light/prop changes.
let source:Promise<ArrayBuffer>|undefined
export async function loadShelter(){
  source??=fetch('/models/yanjiang-07.glb').then(response=>{
    if(!response.ok)throw Error('Shelter HTTP '+response.status)
    return response.arrayBuffer()
  })
  try{
    const [bytes,{GLTFLoader}]=await Promise.all([source,import('three/examples/jsm/loaders/GLTFLoader.js')])
    const {scene}=await new GLTFLoader().parseAsync(bytes,'')
    return finishModel(scene)
  }catch(error){
    source=undefined
    throw error
  }
}
