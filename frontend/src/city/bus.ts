import * as T from 'three'
import {Kit,V,PI,texture} from './art'
import {actor} from './people'
import type {World} from '../game'
const rail='#d5a54c',frame='#1d2c31',seat='#39657a',paint='#1b6765'
export const seatEye=V(1.01,1.79,1.68)
export function coach(k:Kit){
  const b=k.group()
  const box=(x:number,y:number,z:number,w:number,h:number,d:number,c:string)=>k.box(x,y,z,w,h,d,c,b)
  // Head, gangway and full passenger cabin. The side door opens onto the river pavement.
  box(1.72,.27,4.64,2.56,.36,9.26,'#465153')
  box(1.72,2.98,4.64,2.56,.21,9.3,paint)
  box(1.72,1.57,9.23,2.55,2.9,.13,paint)
  for(let x of [.46,2.98]){
    const left=x<1
    const start=left?0:2.17,len=9.26-start
    box(x,.72,start+len/2,.095,1.37,len,paint)
    box(x,1.14,start+len/2,.11,.28,len,'#eddfc1')
    box(x,2.795,4.61,.113,.24,9.22,'#e0ddc4')
    for(const z of [2.19,3.9,5.63,7.43,9.19])box(x,2,z,.085,1.95,.079,frame)
    box(x,1.69,left?0:.36,.085,2.56,.079,frame)
    for(let z of [2.41,7.4]){
      k.cyl(x,.48,z,.911,.27,'#171a1c',b).rotation.z=PI/2
      k.cyl(x,.48,z,.5,.304,'#89908a',b).rotation.z=PI/2
    }
  }
  box(1.72,.63,.045,2.54,1.26,.121,paint)
  box(2.98,.81,.22,.1,.9,.38,paint)
  box(1.72,2.8,0,2.62,.46,.14,frame)
  k.label(1.72,2.817,-.087,2.23,.398,'07   江 湾 地 铁 站',PI,'#172423','#ffbd5a',b)
  for(let x of [.86,2.6]){
    box(x,.77,-.032,.45,.17,.04,'!#ffeecc')
    k.halo(x,.039,-3.51,2.74,8.01,'#ffd090',.26,b)
  }
  for(let z of [3.65,5.13,6.61,8.09]){
    for(let x of [.94,2.57]){
      box(x,.88,z,.72,.16,.56,seat)
      box(x,1.25,z+.284,.72,.75,.168,seat)
      k.cyl(x,.676,z,.13,.45,frame,b)
      box(x,1.65,z+.278,.65,.09,.102,rail)
    }
    k.cyl(2.14,1.56,z,.047,2.4,rail,b)
    box(1.75,2.846,z,.28,.04,1.06,'!#ffd894')
  }
  box(2.14,2.61,5.73,.052,.052,6.46,rail)
  box(1.35,2.61,5.73,.052,.052,6.46,rail)
  for(let i=0;i<7;i++){
    const z=2.9+i*.86
    box(1.35,2.46,z,.027,.26,.043,rail)
    k.shape(new T.TorusGeometry(.082,.017,6,16),rail,1.35,2.28,z,1,1,1,b)
  }
  const rider=actor(k,'周屿','#78837e',true,b)
  rider.position.set(.94,.46,3.63);rider.rotation.y=PI
  box(1.015,.86,1.82,.64,.18,.72,frame)
  box(1.015,1.24,2.16,.65,.866,.16,frame)
  // Dashboard
  box(1.36,.751,.349,1.71,.91,.74,'#293338')
  box(1.36,1.23,.426,1.78,.12,.829,'#354042')
  const panel=k.group(1.022,1.386,.67,b);panel.rotation.x=-.43
  k.box(0,0,0,.945,.317,.117,frame,panel)
  const dial=texture(384,384,c=>{
    c.fillStyle='#172121';c.fillRect(0,0,384,384)
    c.translate(192,192)
    for(let j=0;j<=32;j++){
      c.save();c.rotate(-2.16+j*.135)
      c.fillStyle=j%4?'#5ad6da':'#ffbc61';c.fillRect(-2,-161,j%4?3:6,j%4?12:22)
      c.restore()
    }
    c.fillStyle='#e8dbad';c.textAlign='center';c.font='32px Georgia';c.fillText('km/h',0,80)
    c.strokeStyle='#ed723e';c.lineWidth=7;c.beginPath();c.moveTo(0,0);c.lineTo(-118,77);c.stroke()
  })
  for(const x of [-.323,.323]){
    const m=k.shape(new T.CircleGeometry(.127,40),new T.MeshBasicMaterial({map:dial}),x,0,.067,1,1,1,panel)
    m.rotation.z=x<0?0:1
  }
  const clock=texture(416,184,()=>{})
  k.plane(0,.02,.066,.34,.15,new T.MeshBasicMaterial({map:clock}),panel)
  const clockFace=clock.image as HTMLCanvasElement
  let time=-1
  const wheel=k.group(1.02,1.12,1.092,b);wheel.rotation.x=-.85
  k.shape(new T.TorusGeometry(.353,.031,10,52),frame,0,0,0,1,1,1,wheel)
  for(let a of [0,PI,PI*1.5])k.rod(V(),V(Math.cos(a)*.33,Math.sin(a)*.33,0),.049,frame,wheel)
  k.oval(0,0,0,.29,.219,.116,'#354243',wheel)
  k.label(0,0,.064,.14,.041,'RIPPLE',0,'#1a2528','#e6dfcb',wheel)
  k.rod(V(.8,1.14,.8),V(.559,1.28,.78),.024,frame,b)
  box(.59,1.27,.77,.16,.051,.068,'#171b1d')
  const dash=k.group(1.795,1.292,.691,b)
  dash.rotation.x=-.67
  k.box(0,0,0,.46,.24,.065,frame,dash)
  for(let i=0;i<3;i++){
    k.box(-.16+.087*i,0,.05,.066,.108,.03,'#384a4c',dash)
    k.box(-.16+.087*i,.029,.068,.036,.007,.008,i===0?'!#add99b':'!#ffb159',dash)
  }
  k.box(.122,0,.059,.147,.167,.054,'#ba3929',dash)
  k.label(.122,0,.09,.13,.099,'车 门',0,'#a3321f','#f9dfbf',dash)
  const blade=k.group(1.95,1.28,.173,b)
  k.box(-.46,0,0,.96,.02,.037,'#161e1f',blade)
  k.box(-.932,.086,0,.869,.035,.033,'#151b1b',blade).rotation.z=-.17
  // Slide along the outside of the bus, clear of the windscreen and steps.
  const door=k.group(3.07,.26,0,b)
  for(const z of [.08,1.09,2.1])k.box(0,1.2,z,.058,2.4,.058,frame,door)
  for(const y of [.3,2.34])k.box(0,y,1.09,.056,y<1?.6:.12,2.08,frame,door)
  const glass=new T.MeshBasicMaterial({color:'#6aa5b9',transparent:true,opacity:.17,depthWrite:false})
  k.box(0,1.44,1.09,.019,1.68,2,glass,door)
  k.box(-.04,1.35,.14,.042,1.48,.04,rail,door)
  box(2.993,.248,1.62,.53,.21,1.22,frame)
  box(3.12,.362,1.66,.043,.023,1.19,rail)
  const target=new T.WebGLRenderTarget(360,156)
  const mirror=new T.PerspectiveCamera(28,360/156,.10,11)
  mirror.position.set(.76,2.236,.69)
  mirror.lookAt(.995,1.59,3.62)
  const housing=k.group(.696,2.15,.622,b)
  housing.rotation.y=.22;housing.rotation.x=.08
  k.box(0,0,0,.53,.234,.067,frame,housing)
  k.box(0,.231,0,.032,.27,.033,frame,housing)
  const face=k.plane(0,0,.034,.491,.198,new T.MeshBasicMaterial({map:target.texture}),housing)
  const cabin=new T.PointLight(0xffdc9c,4.9,5,1.55)
  cabin.position.set(1.45,2.42,2.6);b.add(cabin)
  let lastMirror=-1
  return {root:b,render(renderer:T.WebGLRenderer,scene:T.Scene,world:World,t:number,wipe:number,closing:number,seated:boolean){
    rider.visible=world.place==='cab'
    if(time!==world.time){
      time=world.time
      const c=clockFace.getContext('2d')!
      c.fillStyle='#0a1817';c.fillRect(0,0,416,184)
      c.textAlign='center';c.fillStyle='#bfdab6';c.font='68px monospace'
      c.fillText(world.place==='cab'?'21:'+String(time%60).padStart(2,'0'):'07',208,84)
      c.font='30px sans-serif';c.fillText('江 湾 站   ·   末 班',208,141)
      clock.needsUpdate=true
    }
    door.position.z=2.12*(1-closing)
    blade.rotation.z=-.04-1.84*wipe
    if(seated&&t-lastMirror>.24){
      lastMirror=t
      face.visible=false
      renderer.setRenderTarget(target)
      renderer.render(scene,mirror)
      renderer.setRenderTarget(null)
      face.visible=true
    }
  },dispose(){target.dispose()}}
}
