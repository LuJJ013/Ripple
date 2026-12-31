<script setup lang="ts">
import {computed,onMounted,onUnmounted,ref,watch} from 'vue'
import {ArrowRight,BusFront,ChevronUp,CircleHelp,Clock3,Footprints,Map as MapIcon,RotateCcw,ScanEye} from '@lucide/vue'
import {clock,places,captions,type World,type Action} from './game'
import {effect} from './sound'
import DistrictMap from './DistrictMap.vue'
import DialogPanel from './DialogPanel.vue'
import Rain from './Rain.vue'
import Still from './Still.vue'
import {renderCity,type City,type Target} from './city/world'
import {facePlace,stop} from './city/walk'

const props=defineProps<{world:World;paused:boolean;busy:boolean;round:number}>()
const emit=defineEmits<{step:[steps:string[]];journal:[];exit:[]}>()
const canvas=ref<HTMLCanvasElement>()
const w=computed(()=>props.world)
const cab=computed(()=>w.value.place==='cab')
const seat=ref(cab.value)
const pins=ref<Target[]>([])
const note=ref('')
const active=ref<Action>()
const panel=ref<'map'|'help'|'tools'|'driver'|'people'|'photo'|''>('')
const marks=ref(false)
const intro=ref(true)
const fallback=ref(false)
const closing=ref(false)
const sweep=ref(0)
const stick=ref({x:0,y:0})
const touches=new Map<number,{x:number;y:number;joystick:boolean}>()
const blocked=computed(()=>props.paused||!!panel.value||props.busy||closing.value)
const available=(id:string)=>w.value.options.find(o=>o.id===id)
const objects=computed(()=>w.value.options.filter(o=>!o.id.startsWith('go-')&&!o.id.startsWith('skip-')&&o.id!=='shift'))
const labels=[['mirror','看后视镜'],['wiper','拨雨刮'],['meter','看时间'],['door','车门开关'],['see','看站台']]
const hint=computed(()=>cab.value?(seat.value?(props.round===1?'今晚是我最后一次开这条线。先拨一下雨刮吧。':'又是这场雨。还要多等一会儿吗？'):'沿街走走，或回到驾驶座发车。'):captions[w.value.place])
const nearby=computed(()=>w.value.people.filter(p=>p.name!=='').length)
let city:City|undefined,warp='',timer=0,arrival='',endTimer=0
function say(line:string,delay=6200){
  intro.value=false;note.value=line
  clearTimeout(timer)
  if(delay>0)timer=window.setTimeout(()=>note.value='',delay)
}
function openPage(id:typeof panel.value){
  active.value=undefined
  panel.value=id
  if(id)city?.keys.clear()
}
function stand(){
  say(seat.value?'向右转，穿过前门就能下车。拖动画面转头，WASD 或左下摇杆走动。':'坐稳了，仪表上的时钟还在走吗？')
  if(seat.value)city?.view({x:1.74,z:1.48,yaw:-Math.PI/2,pitch:-.16,seated:false})
  else city?.view(stop(true))
}
function send(ids:string[]){
  if(props.busy||closing.value)return
  active.value=undefined;panel.value=''
  emit('step',ids)
}
function mapTo(id:string){
  openPage('')
  if(id.startsWith('skip-'))return send([id])
  if(id==='shift'){warp='cab';return send(['shift'])}
  if(id===w.value.place){city?.view(facePlace(id));return}
  warp=id;send(['go-'+id])
}
function focus(id:string){
  openPage('')
  if(!fallback.value)city?.point(id)
  select(id)
}
function select(id:string){
  if(blocked.value)return
  active.value=undefined;intro.value=false
  if(id==='sit'){if(cab.value)city?.view(stop(true));else mapTo('shift');return}
  if(id==='read'){say('07 路末班车，21:40 从沿江路开往江湾地铁站。');return}
  if(id==='wiper'){
    sweep.value++;city?.wipe();effect('wipe')
    say(w.value.atStop?'黄毛衣的姑娘已经到了，怀里还抱着花。':'雨刷掠过去。路灯下，有个抱着花的姑娘在跑。再看看后视镜？')
    return
  }
  effect('paper')
  if(id==='see'){say(w.value.atStop?'她收起伞，站在了前门。现在发车，她也能上车。':'她还在赶路。动一下仪表盘上的时钟，可以晚点关门。');return}
  if(id==='mirror'){
    if(available('tell')){active.value=available('tell');say('后座的年轻人一直在看时间。要把河边小门的事告诉他吗？',0)}
    else say(w.value.marks.includes('tell')?'他已经记下近路，朝镜子里点了点头。':'后座的周屿把手机举了起来。21:56，末班地铁。他小声问，从这儿过去来得及吗？')
    return
  }
  if(id==='door'||id==='meter'){panel.value='driver';note.value='';return}
  const a=available(id)
  if(!a)return
  if(a.until===w.value.time){send([id]);return}
  active.value=a
  const text:Record<string,string>={
    rack:'等小满收店前，帮她把蓝花架搬进去。今晚应该能省下几分钟。',
    repair:'拿出借来的扳手，试着把松动的轮子拧紧。',portrait:'小满托我问的那张照片，会用掉相机里最后一格。',invite:'小满有句话想托我带给秦伯。',
    tool:'借一把扳手，也许能修好花架。',late:'留下手稿，请白姨晚些关灯。',song:'带上手稿，帮阿澈送到白姨的打印店。'
  }
  say(text[id]||a.label+'，大约用 '+(a.until-w.value.time)+' 分钟。',0)
}
function waitMinute(){
  effect('clock')
  send(w.value.time===1299?['wait','wait']:['wait'])
}
function depart(){
  if(blocked.value&&!panel.value)return
  if(closing.value||props.busy)return
  panel.value='';closing.value=true;effect('door')
  city?.setPaused(false);city?.depart()
  endTimer=window.setTimeout(()=>{closing.value=false;send(['depart'])},matchMedia('(prefers-reduced-motion: reduce)').matches?60:1180)
}
function onKey(e:KeyboardEvent){
  if(e.key==='Escape'&&active.value){active.value=undefined;note.value='';return}
  if(blocked.value)return
  if(['KeyW','KeyA','KeyS','KeyD','ArrowUp','ArrowDown','ArrowLeft','ArrowRight'].includes(e.code)){
    e.preventDefault();city?.keys.add(e.code)
    if(!seat.value)intro.value=false
  }
  if(e.repeat)return
  if(e.code==='KeyE'&&city?.primary())select(city.primary()!.id)
  if(e.code==='KeyM'&&!cab.value)openPage('map')
  if(e.code==='KeyF'&&cab.value)stand()
  if(e.code==='KeyH')openPage('help')
  if(e.code==='KeyR')reset()
}
function reset(){
  city?.view(cab.value?stop(true):facePlace(w.value.place))
  say('回到了'+places[w.value.place]+'。',2200)
}
function keyUp(e:KeyboardEvent){city?.keys.delete(e.code)}
function start(e:PointerEvent,joystick=false){
  if(blocked.value||!city)return
  const el=e.currentTarget as HTMLElement
  el.setPointerCapture(e.pointerId)
  const r=el.getBoundingClientRect()
  touches.set(e.pointerId,{x:joystick?r.left+r.width/2:e.clientX,y:joystick?r.top+r.height/2:e.clientY,joystick})
  if(joystick)move(e)
}
function move(e:PointerEvent){
  const p=touches.get(e.pointerId)
  if(!p||!city||blocked.value)return
  const dx=e.clientX-p.x,dy=e.clientY-p.y
  if(p.joystick){
    const r=Math.max(34,Math.hypot(dx,dy))
    city.stick.f=-dy/r;city.stick.r=dx/r
    stick.value={x:dx/r*30,y:dy/r*30};intro.value=false
  }else{
    city.look(dx,dy);p.x=e.clientX;p.y=e.clientY
  }
}
function end(e:PointerEvent){
  if(touches.get(e.pointerId)?.joystick&&city){
    city.stick.f=city.stick.r=0;stick.value={x:0,y:0}
  }
  touches.delete(e.pointerId)
}
function release(){
  city?.keys.clear()
  if(city){city.stick.f=0;city.stick.r=0}
  touches.clear();stick.value={x:0,y:0}
}
watch(blocked,v=>{if(v)release();city?.setPaused(v&&!closing.value)})
watch(w,(next,prev)=>{
  const jump=warp
  city?.update(next,jump?facePlace(jump):undefined)
  warp='';arrival='';intro.value=false
  if(next.place!==prev.place) say(cab.value?hint.value:captions[next.place],4800)
  else if(next.clues.length>prev.clues.length)say(next.clues.at(-1)!.text)
  else if(cab.value)say(next.atStop?'车门外响起一声轻轻的「等一下」。她到了。':'还有人在往这边跑。',4000)
  else say('时间慢慢走到了 '+clock(next.time)+'。')
})
watch(()=>props.busy,b=>{if(!b){warp='';arrival=''}})
onMounted(()=>{
  try{
    city=renderCity(canvas.value!,w.value,{
      pins:v=>pins.value=v,
      moved:p=>seat.value=p.seated,
      arrive:id=>{
        if(blocked.value||arrival)return
        arrival=id;send(['go-'+id])
      }
    })
  }catch(error){console.error(error);fallback.value=true}
  window.addEventListener('keydown',onKey);window.addEventListener('keyup',keyUp)
  window.addEventListener('blur',release)
})
onUnmounted(()=>{
  city?.release()
  window.removeEventListener('keydown',onKey);window.removeEventListener('keyup',keyUp)
  window.removeEventListener('blur',release)
  clearTimeout(timer);clearTimeout(endTimer)
})
</script>

<template>
<div class="world" :class="{leaving:closing}">
  <canvas ref="canvas" class="viewport" aria-label="沿江路三维街区" @pointerdown="start($event)"
    @pointermove="move" @lostpointercapture="end" @pointerup="end" @pointercancel="end"/>
  <Still v-if="fallback" :scene="w.place"/>
  <Rain v-if="seat" cab :sweep="sweep"/>
  <div class="shade"></div>
  <div class="where"><button @click="cab?openPage('driver'):openPage('map')" class="row">
    <Clock3/> {{clock(w.time)}} <span>星期一　/　{{places[w.place]}}</span></button>
  </div>
  <div v-if="!blocked&&!fallback" class="targets">
    <button v-for="p in pins" :key="p.id" class="pin" :class="{lead:p.primary||(!sweep&&p.id==='wiper')||marks,low:p.y<36,right:p.x>78,left:p.x<22}"
      :style="{left:p.x+'%',top:p.y+'%'}" :aria-label="p.title" :data-hit="p.id" @click="select(p.id)">
      <i></i><span>{{p.title}}</span>
    </button>
  </div>
  <div v-if="!closing" class="area-controls">
    <div v-if="note||intro||fallback" class="subtitle" :class="{hasAction:active}" role="status">
      <p v-if="fallback">当前浏览器未启用 WebGL 2，可以从「附近物件」和地图继续体验。</p>
      <p>{{note||hint}}</p>
      <div v-if="active" class="row">
        <button class="cta" @click="send([active.id])">{{active.label}} {{active.until>w.time?' · '+clock(active.until):''}} <ArrowRight/></button>
        <button @click="active=undefined;note=''">算了</button>
      </div>
    </div>
    <div v-if="!seat&&!fallback" class="stick" aria-label="拖动摇杆行走" @pointerdown="start($event,true)"
      @pointermove="move" @lostpointercapture="end" @pointerup="end" @pointercancel="end">
      <ChevronUp/><span :style="{transform:'translate('+stick.x+'px,'+stick.y+'px)'}"></span>
    </div>
    <div class="row commands">
      <button v-if="cab&&!fallback" @click="stand"><Footprints/>{{seat?'离座':'回驾驶座'}}</button>
      <button v-if="!cab" @click="openPage('map')"><MapIcon/>地图</button>
      <button v-if="!cab" @click="mapTo('shift')"><BusFront/>去接班</button>
      <button v-if="seat||!cab" @click="openPage('tools')"><ScanEye/>附近物件</button>
      <button v-if="seat" @click="openPage('driver')"><Clock3/>发车</button>
    </div>
    <div class="row hints">
      <button class="circle" aria-label="操作说明" @click="openPage('help')"><CircleHelp/></button>
      <button class="circle" aria-label="回到视角起点" @click="reset"><RotateCcw/></button>
    </div>
  </div>
  <DistrictMap v-if="panel==='map'" :world="world" @close="openPage('')" @go="mapTo"/>
  <DialogPanel v-if="panel==='help'" title="第一次来到沿江路" @close="openPage('')">
    <p>拖动画面转头，点发光的圆点碰一碰物件。用 WASD 或左下角摇杆行走，方向键也能转头。</p>
    <p>坐在车里时点「离座」，沿前门下车。点「回驾驶座」随时回来。思考时不计时。</p>
    <p>按 E 触碰附近的物件，F 离座或坐下，M 看白天的地图，R 回到当前地点。</p>
    <button class="cta" @click="openPage('')">知道了 <ArrowRight/></button>
  </DialogPanel>
  <DialogPanel v-if="panel==='driver'" title="沿江路末班车" @close="openPage('')">
    <div class="departure">{{clock(w.time)}}</div>
    <p>表定 21:40 开往江湾地铁站，车程十二分钟。</p>
    <p>{{w.atStop?'抱花的姑娘赶到了，正在前门等你。':sweep?'路灯下那个人还在往这边跑。':'雨水顺着挡风玻璃往下淌。'}}</p>
    <div class="actions">
      <button class="cta" @click="depart">{{w.time<=1300?'按时发车':'现在发车'}} <ArrowRight/></button>
      <button v-if="available('wait')" class="line" @click="waitMinute">等到 {{clock(Math.max(1300,w.time)+1)}}</button>
      <small v-else>到最晚发车时间了。</small>
    </div>
  </DialogPanel>
  <DialogPanel v-if="panel==='tools'" title="附近物件" @close="openPage('')">
    <div class="options">
      <template v-if="cab"><button v-for="[id,name] in labels" :key="id" @click="focus(id)">{{name}}<ArrowRight/></button></template>
      <template v-else>
        <button v-for="a in objects" :key="a.id" @click="focus(a.id)">{{a.label}}<ArrowRight/></button>
        <button v-if="nearby" @click="openPage('people')">看看身边的人 <ArrowRight/></button>
        <button v-if="round>1" @click="openPage('');emit('journal')">翻看相册 <ArrowRight/></button>
        <button @click="openPage('map')">去别的地方 <MapIcon/></button>
      </template>
    </div>
  </DialogPanel>
  <DialogPanel v-if="panel==='people'" :title="places[w.place]+' · 此刻'" @close="openPage('')">
    <p v-for="p in w.people" :key="p.name"><b>{{p.name}}</b>　{{p.sight}}</p>
  </DialogPanel>
</div>
</template>
