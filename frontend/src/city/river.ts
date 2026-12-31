import * as T from 'three'
import {Kit,PI,texture,V} from './art'
const black='#253339',brass='#9b7748'
const lights=['!#ffe4b4','!#e7c797','!#8f9e98','!#f7ae68']
export function pavement(k:Kit,night:boolean){
  const r=k.random
  const asphalt=texture(512,512,c=>{
    c.fillStyle=night?'#243138':'#716f6b';c.fillRect(0,0,512,512)
    for(let i=0;i<33000;i++){
      c.fillStyle=r()>.5?'#eee6cc25':'#03071928'
      c.fillRect(512*r(),512*r(),r()*3+1,r()*1.7+.45)
    }
    if(night)for(let i=0;i<700;i++){
      c.fillStyle='#8eafc010';c.fillRect(r()*512,r()*512,r()*48+1,.8)
    }
  })
  asphalt.wrapS=asphalt.wrapT=T.RepeatWrapping;asphalt.repeat.set(1,12)
  k.box(0,-.17,0,9,.3,114,new T.MeshLambertMaterial({map:asphalt}))
  for(const x of [-3.94,3.94]) k.box(x,.001,0,.09,.009,114,'#dad4b8')
  for(let z=-52;z<56;z+=4)k.box(0,.002,z,.10,.012,1.9,'#efce79')
  for(const z of [-14,12])for(let i=0;i<12;i++) k.box(-3.56+i*.65,.006,z,.36,.01,2.8,'#d4d3ba')
  for(const side of [-1,1]){
    k.box(side*9,-.11,0,9,.22,110,'#a49f8b')
    for(let i=-26;i<=26;i++){
      k.box(side*4.47,.02,i*2,.32,.06,1.975,'#c4c1ad')
      k.box(side*8,.002,i*2,7,.006,.018,'#706d60')
      if(Math.abs(i)%5!==3)k.box(side*5.1,.009,i*2,.22,.012,1.96,'#e2ba65')
    }
    for(let x=5;x<13;x+=1.1)k.box(side*x,.002,0,.013,.008,98,'#75786e')
  }
  k.box(-16,-.2,0,7,.38,105,'#6f7769')
  for(const z of [-38,32]){
    k.box(0,3,z,9,6,4,'#78847f')
    k.box(0,3,z-Math.sign(z)*2.01,6.6,5,.03,'#27343a')
    k.label(0,5.3,z-Math.sign(z)*2.06,3.8,.52,'沿江隧道',z>0?PI:0)
    for(let x=-4;x<5;x+=2)k.cyl(x,.38,z-Math.sign(z)*3,.19,.76,'#cf9551')
  }
  const water=texture(1024,512,c=>{
    c.fillStyle=night?'#142a36':'#65919b';c.fillRect(0,0,1024,512)
    for(let i=0;i<11000;i++){
      c.fillStyle=r()>.5?'#dde7de36':'#070d2733';c.fillRect(1024*r(),512*r(),r()*9+1,r()*2)
    }
  })
  water.wrapS=water.wrapT=T.RepeatWrapping;water.repeat.set(4,2)
  const surface=k.plane(37,-.86,0,129,48,new T.MeshBasicMaterial({map:water}))
  surface.rotation.order='YXZ';surface.rotation.y=PI/2;surface.rotation.x=-PI/2
  for(let i=-22;i<23;i++){
    const z=i*3.3
    const h=6+r()*19
    k.box(59+r()*4,h*.5-1,z,9,h,3.26,['#506272','#6c7672','#4d5755'][Math.abs(i%3)])
    for(let j=1;j<h-2;j+=2)if(r()>.42)k.box(54.3,j,z,.17,.76,1.3,night?lights[Math.floor(r()*4)]:'#a1b2b1')
    if(night&&r()<.65)for(let s=0;s<22;s++){
      k.box(14+r()*36,-.83,z+r()*.9,.05,.009,.3+r()*.95,r()>.62?'!#b39a70':'!#5d7881')
    }
    k.box(11.87,.67,z,.19,1.45,.19,'#657170')
  }
  for(const y of [.25,.68,1.28])k.box(11.87,y,0,.11,.11,101,'#566465')
  k.box(32,4.5,-30,53,1.5,7,'#a6a293')
  for(let x=9;x<=56;x+=10){
    k.box(x,2,-30,1.6,5,5,'#989485')
    k.cyl(x,6.85,-28,.08,4,black);k.oval(x,9,-28,.43,.45,.43,'!#ffe3ab')
  }
  for(let z=-34;z<31;z+=9){
    if(z!==2 && z!==-7) tree(k,9.94,z)
    if(z!==-7&&z!==2)tree(k,-4.98,z)
    lamp(k,4.79,z===2?4.7:z-.5,night)
    if(night){
      k.halo(2.8,.028,z-.26,5,8,'#ffa559',.23)
      for(let i=0;i<34;i++)k.box(3+r()*1.3,.026,z-3+r()*6,r()*.62,.01,.02+r()*.045,r()>.58?'!#7a5540':'!#4d4340')
    }
  }
  // The river walkway has its own sheltered bench, street sign and lights.
  for(let z of [-6,-1.8]){
    k.box(7.88,1.5,z,.13,3,.12,'#235454')
    k.wall(7.88,z,.18,.19)
    k.box(6.01,1.5,z,.09,3,.1,'#235454')
    k.wall(6.01,z,.13,.16)
  }
  const glass=new T.MeshBasicMaterial({color:'#73b5b4',transparent:true,opacity:.13,depthWrite:false})
  k.box(7.9,1.4,-3.9,.04,2.7,4.25,glass);k.wall(7.9,-3.9,.1,4.3)
  k.box(6.92,3,-3.9,2.57,.21,4.96,'#23605d')
  k.box(6.72,2.87,-3.9,.2,.06,3.68,'!#ffe8a6')
  k.label(5.614,2.88,-3.9,4.64,.54,'沿江路     ·     07',-PI/2)
  k.box(5.7,1.35,-6.14,.13,2.25,.19,black)
  k.label(5.58,1.65,-6.14,.9,1.26,'07 路|沿江路|江湾站|21:40',-PI/2,'#f1ebcf','#29433d')
  k.label(5.7,1.67,-5.99,.94,1.1,'07 路|沿江路|21:40',-.33)
  bench(k,7.16,-3.9)
  k.point('street','bench','坐一会儿',7.1,.76,-3.95)
  k.point('street','board','看站牌',5.6,1.62,-6,6.5)
  k.point('street','crossing','观察路口',4.55,.5,-2.25)
  if(night){
    const bulb=new T.PointLight(0xffc67e,16,8,1.6);bulb.position.set(6.56,2.59,-3.9);k.root.add(bulb)
    k.halo(6.59,.038,-3.9,5,7,'#ffb769',.45)
  }
  tree(k,9.58,-20);tree(k,10.52,-24)
  k.box(8, -.035,-19.8,5.5,.12,10,'#758956')
  k.box(7.4,.02,-19.4,3.9,.09,6.9,'#b2a890')
  bench(k,8.55,-19)
  k.point('park','listen','坐到树下',8,.97,-18.5)
  k.point('park','song','带上手稿',6.85,.47,-20.2)
  k.point('park','river','看对岸',10.66,1.18,-21.4,6)
  k.box(6.82,.14,-20.23,.65,.18,1.1,'#4c342a')
  k.box(6.82,.25,-20.23,.42,.03,.31,'#fff2d3')
  for(let i=0;i<6;i++) k.box(6.82,.267,-20.33+i*.035,.32,.002,.006,'#746d5a')
  k.wall(6.82,-20.23,.65,1.1)
  return water
}
function lamp(k:Kit,x:number,z:number,night:boolean){
  k.cyl(x,2.42,z,.125,4.84,black);k.cyl(x,.52,z,.24,1.04,black)
  k.rod(V(x,4.8,z),V(x-1.15,5,z),.11,black)
  k.box(x-1.24,5,z,.72,.17,.42,black)
  k.box(x-1.24,4.88,z,.63,.07,.3,'!#ffe2ae')
  k.wall(x,z,.22,.22)
  if(night){const a=k.halo(x-1.24,4.92,z,3,3,'#ffc282',.3);a.rotation.x=0;a.material.side=T.DoubleSide}
}
function tree(k:Kit,x:number,z:number){
  const r=k.random,h=4.1+r()*1.4
  k.halo(x,.046,z,4,3)
  k.cyl(x,h*.5,z,.43,h,'#67543f');k.wall(x,z,.5,.5)
  for(let j=0;j<5;j++){
    const a=j*2*PI/5,tx=x+Math.cos(a)*1.55,tz=z+Math.sin(a)*1.6
    k.rod(V(x,h*.58,z),V(tx,h+.38,tz),.14,'#635040')
    k.crown(tx,h+.75+r(),tz,3.6,2.6,3.7,['#527850','#7b8b4a','#425f43','#8b9c55','#617e4b'][j]).rotation.y=a
  }
  k.crown(x,h+2.3,z,4,3.85,4,'#607a43')
}
function bench(k:Kit,x:number,z:number){
  for(let i=0;i<4;i++){
    k.box(x-.23+i*.16,.52,z,.147,.083,2.94,'#b5733d')
    k.box(x+.32,.76+i*.125,z,.09,.11,2.94,'#ae6838')
  }
  for(const s of [-1,1])k.box(x,.28,z+s*1.23,.56,.5,.14,brass)
  k.wall(x,z,.72,3);k.halo(x,.079,z,1.8,4.6)
}
