import * as T from 'three'
import {Kit,PI,texture,V,random} from './art'
import {platform} from './shelter'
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
  for(const z of [-14,-3.45,12])for(let i=0;i<12;i++) k.box(-3.56+i*.65,.006,z,.36,.01,2.45,night?'#8c9794':'#d4d3ba')
  for(const side of [-1,1]){
    k.box(side*9,-.11,0,9,.22,110,night?'#4f6069':'#a49f8b')
    for(let i=-26;i<=26;i++){
      k.box(side*4.47,.02,i*2,.32,.06,1.975,night?'#7d8d98':'#c4c1ad')
      for(const dz of [0,1])k.box(side*8.16,.002,i*2+dz,7.15,.006,.016,night?'#223441':'#706d60')
      if(Math.abs(i)%5!==3)k.box(side*5.1,.009,i*2,.17,.012,1.96,night?'#c49047':'#e2ba65')
    }
    for(let x=5.32;x<12;x+=.8)k.box(side*x,.002,0,.013,.008,98,night?'#223441':'#75786e')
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
  riverbank(k,night)
  for(let z=-34;z<31;z+=9){
    if(z!==2 && z!==-7) tree(k,9.94,z)
    if(z!==-7&&z!==2)tree(k,-4.98,z)
    const lampZ=z===2?4.7:z===-7?-10.8:z-.5
    lamp(k,z===-7?4.46:4.79,lampZ,night)
    if(night){
      k.halo(3.55,.028,lampZ,5,8,'#ffa559',.17)
      if(z===-7){
        const lantern=new T.PointLight(0xffce8d,26,8,1.95)
        lantern.position.set(3.22,4.74,lampZ)
        k.root.add(lantern)
      }
    }
  }
  platform(k,night)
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
function riverbank(k:Kit,night:boolean){
  const r=random(120),stone='#77838a',roof='#263945',wood='#6a4133'
  k.box(11.96,-.56,0,.49,1.14,103,stone)
  for(let i=-19;i<=19;i++){
    k.box(11.76,.49,i*2.62,.21,1.04,.21,stone)
    k.box(11.76,1,i*2.62,.27,.1,.27,'#abb3af')
  }
  for(const y of [.24,.76])k.box(11.76,y,0,.135,y<.5?.1:.22,101,'#53636b')
  k.wall(11.76,0,.27,101)
  // Lower houses by the quay, taller silhouettes several streets behind.
  k.box(36,-.15,0,7,1.94,114,'#586369')
  for(let j=-9;j<=9;j++){
    const z=j*5.72,x=35.5+r()*1.9,floors=2+Math.floor(r()*2)
    const high=9+r()*12
    k.box(49+r()*5,high/2,z,8,high,6.2,'#435667')
    if(j===-5)continue
    k.box(x+2.5,.76+floors*1.35,z,5,floors*2.7,5.69,j%3?'#b2a48c':'#976b53')
    for(let i=0;i<floors;i++){
      const y=2.1+i*2.7
      for(const dz of [-1.8,0,1.8]){
        const lit=night&&r()<(i?.32:.68)
        k.box(x-.05,y,z+dz,.13,1.78,1.45,wood)
        k.box(x-.13,y,z+dz,.07,1.53,1.22,lit?lights[Math.floor(r()*4)]:'#264052')
        k.box(x-.18,y,z+dz,.06,1.58,.064,wood)
        k.box(x-.18,y+.29,z+dz,.06,.07,1.26,wood)
      }
      k.box(x-.36,y+1.18,z,1.1,.14,5.8,roof).rotation.z=.23
      k.box(x-.88,y+1.02,z,.1,.13,5.82,wood)
      for(const s of [-1,1])k.box(x-.69,y-.16,z+s*2.62,.15,2.48,.15,wood)
    }
    for(const s of [-1,1])k.box(x+2.5+s*1.57,1.27+floors*2.7,z,3.38,.19,5.88,roof).rotation.z=-s*.34
    k.cyl(33,2.05,z,.09,2.56,black)
    k.oval(33,3.47,z,.32,.47,.32,night?'!#ffe0ad':'#ebe6d5')
    if(night){
      const glow=k.halo(32.89,3.44,z,3.8,3.8,'#ffac5c',.53)
      glow.rotation.set(0,-PI/2,0)
      for(let n=0;n<38;n++){
        k.box(15+r()*17,-.84,z+(r()-.5)*1.6,.075,.005,.2+r()*.71,r()>.62?'!#c69056':'!#76594a')
      }
    }
  }
  // Four low stone arches frame the lights rather than blocking the skyline.
  const arch=new T.Shape()
  arch.moveTo(0,-1)
  for(let j=0;j<4;j++){
    arch.lineTo(j*5.25+.34,-1)
    arch.absellipse(j*5.25+2.625,-.65,2.285,1.98,PI,0,true,0)
    arch.lineTo((j+1)*5.25-.34,-1)
  }
  arch.lineTo(21,-1);arch.lineTo(21,1.92);arch.lineTo(0,1.92);arch.closePath()
  k.shape(new T.ExtrudeGeometry(arch,{depth:3,bevelEnabled:false}),stone,11.8,0,-30,1,1,1)
  k.box(22.3,1.97,-28.5,21.35,.18,3.2,'#c2b8a3')
  k.box(22.3,2.66,-27,21.35,.08,.08,black)
  for(let j=0;j<=28;j++){
    const x=11.8+j*.75
    k.box(x,2.35,-27,.07,.84,.07,black)
    if(j%2===0&&night)k.oval(x,1.96,-26.86,.14,.14,.14,'!#ffe3ab')
    if(j%7===0){
      k.cyl(x,2.89,-27,.09,1.86,black)
      k.oval(x,3.88,-27,.28,.45,.28,night?'!#ffe0ad':'#d8cfb8')
      if(night)k.halo(x,3.91,-26.94,3.18,3.18,'#ffb368',.52).rotation.x=0
    }
  }
}
function lamp(k:Kit,x:number,z:number,night:boolean){
  k.cyl(x,2.42,z,.125,4.84,black);k.cyl(x,.52,z,.24,1.04,black)
  k.rod(V(x,4.8,z),V(x-1.15,5,z),.11,black)
  k.box(x-1.24,5,z,.72,.17,.42,black)
  k.box(x-1.24,4.88,z,.63,.07,.3,'!#ffe2ae')
  k.wall(x,z,.22,.22)
  if(night){
    const a=k.halo(x-1.24,4.92,z,3,3,'#ffa24d',.38)
    a.rotation.x=0;a.material.side=T.DoubleSide
  }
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
