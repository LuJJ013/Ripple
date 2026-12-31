export type Action={id:string;label:string;until:number;consequence:string}
export type Clue={id:string;place:string;at:number;text:string}
export type Person={name:string;location:string;sight:string}
export type Frame={at:number;where:string;image:string;title:string;line:string}
export type Track={at:number;person:string;line:string}
export type Reel={
  depart:number;arrival:number;platform:number;boarded:boolean;caught:boolean;encounter:boolean;printVisit:boolean
  shelter:string;print:string;caption:string;tomorrow:string;frames:Frame[];tracks:Track[]
}
export type World={time:number;place:string;options:Action[];clues:Clue[];people:Person[];marks:string[];atStop:boolean;reel:Reel|null}
export type Film={steps:string[];reel:Reel}
export type Save={version:1;steps:string[];rolls:Film[];frame:number;ending:number|null}
export const clock=(t:number)=>[Math.floor(t/60)%24,t%60].map(x=>String(x).padStart(2,'0')).join(':')
export const places:Record<string,string>={room:'我的房间',street:'沿江路车站',flower:'小满花店',studio:'老照相馆',
  print:'白姨打印店',metro:'江湾地铁站',park:'桥边公园',cab:'驾驶室',night:'我的房间'}
export const captions:Record<string,string>={
  room:'闹钟又响了。台历上的日期，怎么还是星期一？',street:'站在这里，能看见昨天那扇车门。',flower:'蓝色的花架在石板上拖出一道浅痕。',
  studio:'门边的招牌，明天就要摘下来了。',print:'屋里有油墨和热纸的气味。',metro:'风从地底涌上来。有人在问路。',
  park:'远处的桥洞传来几个断断续续的音。'
}
export const tile:Record<string,[string,number]>={
  room:['street',0],flower:['street',1],studio:['street',2],street:['street',3],
  print:['town',0],metro:['town',1],park:['town',2],shutter:['town',3],
  train:['night',0],miss:['night',1],seat:['night',2],visit:['night',3],
  portrait:['album',0],farewell:['album',1],desk:['album',2],tuesday:['album',3]
}
export const source=(photo:string)=>'/frames/'+(tile[photo]?.[0] ?? (photo==='waiting'?'stop':photo))+'.png'
export function warm(...photos:string[]){
  for(const url of new Set(photos.map(source))) {const img=new Image(); img.src=url}
}
export async function play(steps:string[]):Promise<World>{
  const res=await fetch('/api/chapter/last-bus',{method:'POST',headers:{'Content-Type':'application/json'},
    body:JSON.stringify({actions:steps}),signal:AbortSignal.timeout(12000)})
  if(!res.ok) throw Error(res.status===400?'这条路走不通，已保留之前的进度。':'暂时连不上街区。请稍后重试。')
  const w=await res.json() as World
  if(!Number.isInteger(w.time)||!w.place||!Array.isArray(w.options)||!!w.reel!==steps.includes('depart'))
    throw Error('当天的记录不完整，已保留上一幕。')
  return w
}
export const blank=():Save=>({version:1,steps:[],rolls:[],frame:0,ending:null})
const key='ripple:last-bus:1'
let previous:string|null=null
export function restore():Save|null{
  previous=localStorage.getItem(key)
  if(previous===null)return null
  const saved=JSON.parse(previous) as Save
  const steps=(x:unknown)=>Array.isArray(x)&&x.length<=240&&x.every(s=>typeof s==='string')
  if(saved?.version!==1||!steps(saved.steps)||!Array.isArray(saved.rolls)||
    !saved.rolls.every(x=>steps(x?.steps)&&x.steps.at(-1)==='depart'&&Array.isArray(x.reel?.frames)&&
      Array.isArray(x.reel?.tracks)&&typeof x.reel.caption==='string')||
    !Number.isInteger(saved.frame)||saved.frame<0||
    (saved.ending!==null&&(!Number.isInteger(saved.ending)||!saved.rolls[saved.ending]))) throw Error('无法读取进度')
  return saved
}
export function record(save:Save){
  if(previous!==localStorage.getItem(key)) throw Error('另一个窗口更新了故事。请刷新后继续。')
  const data=JSON.stringify(save)
  localStorage.setItem(key,data)
  previous=data
}
export function describe(id:string){
  const operations:Record<string,string>={
    calendar:'翻台历',photo:'看相纸',radio:'听天气',board:'读站牌',crossing:'看路口',bench:'坐长椅',
    sign:'看营业牌',wheel:'检查脚轮',rack:'收花架',repair:'修脚轮',invite:'接下口信',notice:'看启事',roll:'看相机',
    portrait:'约好拍照',tool:'借扳手',poster:'看传单',late:'交手稿',listen:'听吉他',song:'拿手稿',river:'望向对岸',
    train:'看地铁时刻',map:'读地图',passage:'探近路',tell:'告诉周屿近路',shift:'回到驾驶室',wait:'多等一分钟',depart:'发车'
  }
  return operations[id] || (id.startsWith('go-')?'到'+places[id.slice(3)]:'等到 '+clock(+id.slice(5)))
}
