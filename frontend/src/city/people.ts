import * as T from 'three'
import {Kit,V,PI} from './art'
import {sunflower,addresses} from './stores'

export function actor(k:Kit,name:string,shirt:string,sit=false,parent?:T.Object3D){
  const g=k.group(0,0,0,parent)
  const florist=name==='林小满',clerk=name==='白姨',older=name==='秦伯',lady=florist||clerk||name==='叶宁'
  const skin=older?'#c8936c':'#dfa981'
  const hair=older?'#908b79':'#302624',pants=florist?'#f1e0bc':older?'#695347':'#34404a'
  const hip=sit?.55:.9
  const shoulder=hip+.47
  const head=hip+.725
  k.oval(0,hip+.264,0,.48,.66,.316,shirt,g)
  k.cyl(0,hip+.13,0,.41,.32,shirt,g).scale.z=.306
  if(clerk)k.box(0,hip+.21,.133,.33,.44,.04,'#375047',g)
  if(florist)k.shape(new T.CylinderGeometry(.18,.29,.62,16),pants,0,hip-.19,0,1,1,1,g)
  k.cyl(0,hip+.54,0,.125,.17,skin,g)
  k.oval(0,head,0,.296,.38,.29,skin,g)
  k.oval(0,head+.104,-.025,.33,.235,.332,hair,g)
  k.oval(0,head+.037,-.083,.337,.298,.215,hair,g)
  k.oval(-.064,head+.122,.092,.22,.084,.119,hair,g).rotation.z=.32
  k.oval(0,head-.026,.14,.029,.051,.028,skin,g)
  k.oval(0,head-.083,.132,.065,.012,.01,'#9b5c46',g)
  for(const s of [-1,1]){
    if(lady)k.oval(s*.139,head-.006,-.035,.08,.36,.235,hair,g)
    else k.oval(s*.143,head-.009,.001,.045,.086,.057,skin,g)
    k.oval(s*.059,head+.014,.131,.022,.025,.018,'#2c2725',g)
    k.oval(s*.056,head+.056,.126,.061,.012,.013,hair,g)
    const knee=V(.114*s,.482,sit?.39:.046*s)
    const foot=V(.127*s,.092,sit?.388:.07*s)
    k.rod(V(s*.104,hip,0),knee,.184,pants,g)
    k.oval(knee.x,knee.y,knee.z,.18,.188,.187,pants,g)
    k.rod(knee,foot,.137,pants,g)
    k.oval(foot.x,.081,foot.z+.051,.164,.144,.292,'#332b28',g)
    const elbow=V(s*.265,shoulder-.249,sit?.085:.022)
    const palm=sit?V(s*.083,hip+.336,.345):florist&&s===-1?V(-.15,hip+.14,.26):V(s*.267,hip-.047,.09)
    k.rod(V(s*.16,shoulder,0),elbow,.148,shirt,g)
    k.oval(elbow.x,elbow.y,elbow.z,.135,.145,.138,shirt,g)
    k.rod(elbow,palm,.112,shirt,g)
    k.oval(palm.x,palm.y,palm.z,.094,.137,.106,skin,g)
  }
  if(sit){
    k.box(0,hip+.42,.32,.14,.214,.025,'#161d22',g).rotation.x=.33
    k.box(0,hip+.42,.302,.129,.196,.014,'!#dbe7ea',g).rotation.x=.33
  }
  if(florist)sunflower(k,-.155,hip+.03,.265,.88,g)
  if(name==='阿澈'){
    k.oval(.065,hip+.15,.246,.45,.52,.17,'#b5753e',g)
    k.oval(.22,hip+.267,.25,.31,.34,.17,'#cc8851',g)
    k.oval(.16,hip+.221,.334,.129,.128,.024,'#38271f',g)
    k.box(.46,hip+.39,.273,.72,.071,.072,'#654c38',g).rotation.z=.5
  }
  if(older){
    k.box(0,hip+.24,.204,.222,.153,.087,'#232a2a',g)
    k.cyl(0,hip+.24,.27,.10,.092,'#505251',g).rotation.x=PI/2
    for(const s of [-1,1])k.rod(V(0,hip+.25,.223),V(.105*s,hip+.54,.07),.014,'#372924',g)
  }
  return g
}
const clothing:Record<string,string>={'林小满':'#dc992f','周屿':'#707875','秦伯':'#2c394e','白姨':'#966651','叶宁':'#346f9e','阿澈':'#eee4cc'}
export function residents(k:Kit,night:boolean,marks:string[]){
  const fixed=[
    ['林小满',-8.15,-.76],['秦伯',-9.25,-11.24],['白姨',-10.1,7.53],['叶宁',-6.33,-20.67],['阿澈',8.18,-19.92],['周屿',7.58,-15.05]
  ] as const
  const locals=fixed.map(([name,x,z])=>{
    const person=actor(k,name,clothing[name])
    person.position.set(x,.05,z)
    person.rotation.y=x<0?PI/2:-PI/2
    k.halo(x,.085,z,1.14,.82)
    return person
  })
  const walkers=[
    ['早餐摊主',600,'street','park'],['骑车的邮差',810,'street','studio'],['退休教师',920,'park','print'],
    ['穿帆布鞋的学生',1050,'metro','park'],['快递员',730,'flower','street'],['带小狗的人',950,'park','flower'],
    ['穿灰外套的奶奶',780,'flower','studio'],['修表匠',1090,'studio','street'],['背纸筒的女孩',860,'print','metro'],
    ['夜班护士',1140,'park','metro'],['卖报人',900,'metro','print'],['穿校服的男孩',990,'print','flower'],
    ['面包师',1010,'studio','park'],['保洁员',1170,'metro','street']
  ] as const
  const positions=walkers.map(([name,at,from,to],i)=>{
    const person=actor(k,name,['#a75d45','#9d9378','#435b64','#c4a988','#5a7e74','#716785'][i%6])
    person.scale.setScalar(.87+k.random()*.16)
    return {at,from,to,person}
  })
  return (time:number,t:number,atStop:boolean,cab:boolean)=>{
    const qin=locals[1],zhou=locals[5],man=locals[0]
    if(cab) {
      man.position.set(atStop?3.51:5.07,0,atStop?.61:-5.2-(1302-time)*2)
      man.rotation.y=atStop?-1.4:-.35
      qin.visible=zhou.visible=false
    }else {
      man.position.set(-8.15,.05,-.76);man.rotation.y=PI/2
      qin.visible=zhou.visible=true
      if(time>=1080)zhou.position.set(8.6,.08,-5)
      else zhou.position.set(7.58,.08,-15.05)
      if(time>=1100&&time<1120&&marks.includes("portrait"))qin.position.set(-6.3,0,-.46)
      else qin.position.set(-9.25,.05,-11.24)
    }
    locals.forEach((p,i)=>{p.rotation.z=Math.sin(t*1.7+i)*.012})
    const occupy:Record<string,number>={}
    positions.forEach(({at,from,to,person},i)=>{
      const site=time<at?from:to
      person.visible=!cab||site!=='street'
      const n=occupy[site]??0
      occupy[site]=n+1
      const here=site==='street'?1:site==='park'?-16:addresses[site]
      person.position.set(site==='street'?9.13:site==='park'?5.97:-7.48-(n%2)*2.7,.05,here+(n%2?1:-1)*(2.61+(Math.floor(n/2))*.86))
      person.rotation.y=(i%2?.41:3.8)+.12*Math.sin(t*.75+i)
    })
  }
}
