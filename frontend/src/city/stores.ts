import * as T from 'three'
import {Kit,PI,V} from './art'
export const addresses:Record<string,number>={room:17,print:8,flower:-1,studio:-10,metro:-19}
const signs:Record<string,[string,string,string]>={
  room:['江 畔 里　·　05','#655344','#d3c0a5'],
  print:['白 姨　图 文','#166466','#bdd1c8'],
  flower:['小 满　花 店','#35634e','#e2c3a9'],
  studio:['时 光　照 相 馆','#763f30','#c3a086'],
  metro:['江 湾 站　 METRO','#205076','#b8c5c6']
}
const wood='#955c39',dark='#392f28',oak='#ae8156',metal='#445456',paper='#f4ead1'
const yaw=PI/2
export function picture(k:Kit,x:number,y:number,z:number,w:number,h:number,file:string,tile?:number){
  const image=new T.TextureLoader().load('/frames/'+file+'.png')
  image.colorSpace=T.SRGBColorSpace
  if(tile!==undefined){
    image.repeat.set(.494,.494);image.offset.set(.003+(tile%2)*.5,.003+(tile<2?.5:0))
  }
  const m=new T.MeshBasicMaterial({map:image})
  const frame=k.plane(x,y,z,w,h,m)
  frame.rotation.y=yaw
  return frame
}
function counter(k:Kit,x:number,z:number,d:number,c=wood,h=.89){
  k.box(x,h-.05,z,.94,.1,d,c)
  for(const p of [-1,1])k.box(x,h/2,z+p*(d/2-.1),.81,h,.13,dark)
  k.halo(x,.041,z,2,d+1);k.wall(x,z,.95,d)
}
export function sunflower(k:Kit,x:number,y:number,z:number,scale=1,parent?:T.Object3D){
  const g=k.group(x,y,z,parent)
  g.scale.setScalar(scale)
  k.cyl(0,.21,0,.019,.47,'#708449',g)
  for(let i=0;i<9;i++){
    const a=2*PI*i/9
    k.oval(.097*Math.cos(a),.47+.097*Math.sin(a),0,.072,.145,.045,i%2?'#ffbd21':'#f7a929',g).rotation.z=a-PI/2
  }
  k.oval(0,.47,.023,.164,.16,.061,'#694520',g)
  k.oval(.045,.22,0,.14,.054,.07,'#728844',g).rotation.z=.7
  return g
}
function blooms(k:Kit,x:number,y:number,z:number,c:string){
  k.cyl(x,y+.17,z,.43,.37,metal)
  k.cyl(x,y+.375,z,.48,.045,'#b3b5a8')
  for(let j=0;j<8;j++){
    const xx=x+k.random()*.46-.23,zz=z+k.random()*.46-.23
    const lift=.56+.33*k.random()
    k.rod(V(x,y+.34,z),V(xx,y+lift,zz),.024,'#506040')
    k.oval(xx,y+lift,zz,.19,.2,.19,c)
    k.oval(xx,y+lift-.11,zz,.17,.16,.24,'#486737')
  }
}
function shop(k:Kit,id:string,z:number,night:boolean){
  const [name,banner,wall]=signs[id]
  const glow=night?'!#ffd389':'!#f9e9b4'
  k.box(-12.85,1.96,z,.28,4.1,9,wall)
  k.wall(-12.88,z,.4,9)
  k.box(-9.5,.01,z,6.9,.04,8.78,id==='metro'?'#9bafad':'#967559')
  for(let i=-9;i<10;i++) k.box(-9.5,.033,z+i*.44,6.9,.005,.016,'#624630')
  for(const s of [-1,1]){
    k.box(-9.6,2,z+s*4.41,6.9,4,.15,wall);k.wall(-9.6,z+s*4.41,6.94,.15)
    k.box(-6.21,1.82,z+s*3.32,.37,3.59,2.16,banner)
    k.wall(-6.21,z+s*3.32,.37,2.2)
    k.box(-5.98,1.72,z+s*3.32,.13,2.48,1.76,dark)
    k.box(-5.89,1.72,z+s*3.32,.09,2.22,1.56,s===1?'#9eaf9d':glow)
    for(const yy of [1.23,2.27])k.box(-5.8,yy,z+s*3.32,.08,.07,1.54,dark)
    k.box(-5.8,1.72,z+s*3.32,.08,2.16,.06,dark)
    k.box(-6.06,1.76,z+s*2.23,.33,3.59,.16,dark)
    k.box(-9.5,1.05,z+s*4.31,6.39,.08,.12,wood)
  }
  k.box(-9.59,3.83,z,7.11,.26,9,wall)
  k.box(-5.96,3.36,z,.32,.87,7.9,banner)
  k.label(-5.79,3.37,z,4,.77,name,yaw,banner)
  for(let j=0;j<21;j++){
    k.box(-5.74,2.81,z+3.65-j*.365,1.39,.095,.365,(j%2===0 && id!=='metro')?wall:banner).rotation.z=-.22
    k.box(-5.09,2.55,z+3.65-j*.365,.07,.25,.365,(j%2===0 && id!=='metro')?wall:banner)
  }
  k.cyl(-9,3.48,z,.03,.68,metal)
  k.cyl(-9,3.19,z,.78,.15,banner)
  k.oval(-9,3.08,z,.53,.22,.53,glow)
  k.halo(-9,.042,z,6.5,6.5,'#ffbd72',night?.31:.14)
  k.box(-9.82,7.06,z,7.13,6.42,8.96,wall)
  for(let y of [5.34,8.6])for(let dz of [-2.88,0,2.88]){
    k.box(-6.24,y,z+dz,.13,2.14,1.99,banner)
    k.box(-6.16,y,z+dz,.08,1.96,1.78,night && k.random()>.63?'!#ecc288':'#466673')
    k.box(-6.07,y,z+dz,.1,2,.10,banner)
    k.box(-6.08,y+.31,z+dz,.1,.08,1.9,banner)
    k.box(-5.98,y-1.08,z+dz,.7,.12,2.23,dark)
    if(dz!==0)k.box(-5.97,y-.865,z+dz,.42,.3,.85,'#6a7241')
  }
  k.box(-9.65,10.3,z,7.75,.21,9,metal)
}
export function buildStores(k:Kit,night:boolean,marks:string[]){
  for(const [id,z] of Object.entries(addresses))shop(k,id,z,night)
  for(const z of [-32,26]){
    k.box(-10,5.3,z,7,10.6,9,'#6a7772');k.wall(-10,z,7.1,9)
    for(let y=1;y<10;y+=2.65)for(let j=-3;j<=3;j+=2)
      k.box(-6.43,y,z+j,.16,1.4,1.3,night&&k.random()>.6?'!#ebcba0':'#30464b')
  }
  // The driver's room
  counter(k,-11.58,17,3.38,oak)
  k.box(-12.57,1.82,17,.12,1.9,3.94,dark)
  picture(k,-12.49,1.82,17,3.72,1.73,night?'stop':'album',night?undefined:3)
  for(const dz of [-1.29,.4,1.24]) k.box(-12.47,1.82,17+dz,.09,1.82,.056,wood)
  k.box(-11.55,1.13,16.0,.16,.46,.62,paper)
  k.label(-11.457,1.16,16,.55,.37,'星期一|MON',yaw,paper,'#a1422f')
  k.cyl(-11.6,1.16,18.04,.48,.18,metal).rotation.z=yaw
  const clock=k.label(-11.496,1.16,18.04,.366,.34,'07:30',yaw,paper,dark)
  clock.rotation.y=yaw
  const snap=picture(k,-11.4,.97,17.04,.48,.34,'meeting');snap.rotation.order='YXZ';snap.rotation.x=-1.32
  k.box(-11.42,.92,17.04,.42,.04,.54,paper)
  k.box(-9.1,.29,20.17,3.1,.55,1.53,dark);k.box(-9.1,.61,20.17,3,.33,1.54,paper)
  k.box(-8.7,.78,20.17,2.24,.22,1.59,'#79928d');k.oval(-10.18,.84,20.17,.65,.2,1.22,'#f5e5c3')
  k.wall(-9.1,20.17,3.2,1.62)
  k.point('room','calendar','翻开台历',-11.46,1.2,16)
  k.point('room','radio','听天气',-11.4,1.2,18.07)
  k.point('room','photo','翻到背面',-11.22,1,17.04)
  // Storefront, trolley and loose wheel
  const moved=marks.includes('rack')
  const x=moved?-9.4:-5.54,z=-3.97
  k.box(x,.53,z,.72,.72,1.7,'#578995');k.wall(x,z,.75,1.7)
  for(const s of [-1,1]){
    k.cyl(x,.15,z+s*.62,.26,.21,black).rotation.z=yaw
    k.box(x,.79,z+s*.72,.8,.1,.14,oak)
    blooms(k,x,.89,z+s*.38,s===1?'#e6a0a0':'#e8c682')
  }
  for(const dx of [-8,-10,-12])for(const dz of [2.25,-4.63]) blooms(k,dx,.05,dz,dx===-8?'#e5c2bf':'#f3d99e')
  k.cyl(-5.48,.39,1.92,.64,.75,'#54696a');k.wall(-5.48,1.92,.64,.64)
  for(let i=0;i<5;i++)sunflower(k,-5.44+.27*Math.sin(i*4),.59+.18*k.random(),1.94+Math.cos(i*4)*.26,1.2).rotation.y=yaw+i*.26-.42
  k.label(-5.75,1.82,2.34,1.05,.85,'小 满 花 店|21:30 打烊',yaw,'#e7dcbc','#324437')
  k.box(-12.53,1.67,-1,.22,3.26,4.2,'#7b928d')
  for(let y=.1;y<3.3;y+=.19)k.box(-12.37,y,-1,.08,.045,4.2,'#556c69')
  k.point('flower','sign','看营业牌',-5.69,1.85,2.28)
  k.point('flower','invite','替小满捎话',-5.47,1.25,1.94)
  k.point('flower','wheel','检查脚轮',x+.31,.23,z+.59)
  k.point('flower','repair','修脚轮',x+.37,.68,z+.57)
  k.point('flower','rack','收花架',x+.22,1.21,z)
  // Film studio
  for(const [i,dz] of [2.44,0,-2.44].entries()){
    k.box(-12.59,1.83,-10+dz,.17,1.56,2.22,dark)
    picture(k,-12.48,1.83,-10+dz,2.03,1.38,i===1?'street':'album',i===1?3:i===0?1:3)
  }
  k.label(-5.71,1.68,-6.73,1.16,.91,'歇业启事|最后一天',yaw,paper,'#793825')
  k.point('studio','notice','歇业启事',-5.65,1.62,-6.73)
  for(let j=0;j<3;j++)k.rod(V(-8.12,1.16,-8.85),V(-8.12+.5*Math.cos(j*2.094),.05,-8.85+.5*Math.sin(j*2.094)),.055,metal)
  k.wall(-8.12,-8.85,.94,.94)
  k.box(-8.12,1.37,-8.85,.34,.47,.59,dark)
  k.box(-8.12,1.59,-8.85,.37,.09,.61,'#95948a')
  k.cyl(-7.88,1.38,-8.85,.32,.23,metal).rotation.z=yaw
  k.cyl(-7.74,1.38,-8.85,.24,.06,'#111e24').rotation.z=yaw
  k.point('studio','roll','看看相机',-7.77,1.38,-8.85)
  k.point('studio','portrait','替小满约时间',-9,1.36,-11.24)
  // Print shop
  counter(k,-9,8,5)
  k.box(-9,1.23,8.34,.76,.67,1.34,'#c7cec2')
  k.box(-9,1.6,8.34,.77,.14,1.38,metal)
  k.box(-8.601,1.25,8.34,.03,.17,1.11,dark)
  k.box(-8.4,1.16,8.34,.45,.04,.93,paper)
  k.box(-9,1.05,6.37,.62,.34,1.02,'#cb632e')
  k.box(-9.31,1.44,6.37,.05,.53,1.02,'#bb582b')
  for(let i=0;i<4;i++){
    k.box(-9.25,1.43,6.04+i*.19,.07,.33,.04,'#c5c4bc')
    k.cyl(-9.23,1.6,6.04+i*.19,.11,.055,metal).rotation.z=yaw
  }
  k.label(-8.48,1.12,9.68,.96,.53,'老街手印|桥 边 乐 谱',yaw,'#e7dbbc','#775437')
  k.point('print','tool','借扳手',-8.67,1.23,6.41)
  k.point('print','poster','看传单',-8.45,1.2,9.71)
  k.point('print','late','交手稿',-8.5,1.5,8.32)
  // Metro concourse
  for(let j=0;j<4;j++){
    const gz=-21.5+j*1.46
    k.box(-10.89,.64,gz,1.69,1.21,.38,'#738b96')
    k.box(-10.16,1.25,gz,.28,.04,.28,'!#8fdfaf')
    k.wall(-10.89,gz,1.7,.42)
  }
  k.label(-10.8,2.29,-19,3.85,.85,'2 号线　末班 21:56',yaw,'#182f41')
  k.label(-6.01,1.71,-22.42,1.62,.66,'沿江侧门　→',yaw)
  k.point('metro','train','末班时刻',-10.76,2.23,-19,6)
  k.point('metro','passage','问叶宁近路',-6.12,1.62,-20.7)
  k.point('metro','map','街区图',-7.12,1.41,-17.66)
}
const black='#201f1e'
