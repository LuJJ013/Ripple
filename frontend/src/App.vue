<script setup lang="ts">
import {computed,defineAsyncComponent,onMounted,ref,watch,onUnmounted} from 'vue'
import {ArrowRight,ArrowLeft,BookOpen,Images,Menu,RotateCcw,Volume2,VolumeX,ChevronsLeftRight} from '@lucide/vue'
import {blank,clock,play,restore,record,warm,type Save,type World} from './game'
import {effect,muted,toggle,weather} from './sound'
import Still from './Still.vue'
import Rain from './Rain.vue'
import Journal from './Journal.vue'
import DialogPanel from './DialogPanel.vue'
const WorldView=defineAsyncComponent(()=>import('./WorldView.vue'))
const book=ref<Save>(blank())
const world=ref<World>()
const mode=ref<'title'|'world'|'film'|'midnight'|'rewind'|'tuesday'>('title')
const modal=ref<'journal'|'compare'|'menu'|'keep'|''>('')
const busy=ref(false),error=ref(''),volatile=ref(false),found=ref(false)
let bad=false
try{
  const saved=restore()
  if(saved){book.value=saved;found.value=true}
}catch{bad=true;volatile.value=true}
const current=computed(()=>world.value?.reel)
const shot=computed(()=>current.value?.frames[book.value.frame])
const ending=computed(()=>book.value.rolls[book.value.ending??-1])
const chosen=ref(0)
const rounds=computed(()=>book.value.rolls.length)
const raining=computed(()=>mode.value==='title'||mode.value==='midnight'||mode.value==='rewind'||
    mode.value==='world'&&(world.value?.time??0)>=1130 ||mode.value==='film'&&['meeting','alone','waiting','stop'].includes(shot.value?.image??''))
watch(raining,n=>weather(n),{immediate:true})
function persist(save:Save){
  if(!volatile.value){
    try{record(save)}
    catch(e){
      if(e instanceof DOMException){volatile.value=true}
      else throw e
    }
  }
  book.value=save;found.value=true
}
function report(e:unknown){
  error.value=e instanceof TypeError||e instanceof DOMException?'连接本机服务失败，上一幕还在。请确认服务已启动后重试。':
    e instanceof Error?e.message:'没有完成这一步，请重试。'
}
function show(){
  const b=book.value
  if(b.ending!==null)mode.value='tuesday'
  else if(!world.value?.reel)mode.value='world'
  else if(b.frame>=world.value.reel.frames.length)mode.value='midnight'
  else mode.value='film'
}
async function run(steps:string[],resuming=false){
  if(busy.value)return
  modal.value='';busy.value=true;error.value=''
  try{
    const data=await play(steps)
    if(!resuming){
      const rolls=data.reel?[...book.value.rolls,{steps,reel:data.reel}]:book.value.rolls
      persist({...book.value,steps,rolls,frame:0,ending:null})
    }
    world.value=data
    show()
    if(data.reel)warm(...data.reel.frames.map(f=>f.image),'desk')
  }catch(e){report(e)}
  finally{busy.value=false}
}
function start(){
  effect('paper')
  if(found.value)return run(book.value.steps,true)
  return run(['shift'])
}
function step(moves:string[]){
  return run([...book.value.steps,...moves])
}
function next(offset=1){
  if(!current.value||busy.value)return
  try{
    persist({...book.value,frame:Math.max(0,Math.min(current.value.frames.length,book.value.frame+offset))})
    show();effect(shot.value?.image==='meeting'?'snap':'paper')
  }catch(e){report(e)}
}
let rewindTimer=0
function rewind(){
  if(busy.value)return
  effect('flip')
  const origin=mode.value
  mode.value='rewind'
  rewindTimer=window.setTimeout(async()=>{
    await run([])
    if(!world.value||mode.value==='rewind')mode.value=origin
  },matchMedia('(prefers-reduced-motion: reduce)').matches?50:1450)
}
function keep(index:number){
  chosen.value=index;modal.value='keep'
}
function turn(){
  try{
    persist({...book.value,ending:chosen.value})
    modal.value='';effect('flip');show()
  }catch(e){modal.value='';report(e)}
}
function shortcut(e:KeyboardEvent){
  if(busy.value||modal.value||mode.value==='rewind'||e.repeat)return
  if(e.key==='Escape'&&mode.value!=='title'&&!document.querySelector('dialog[open]'))modal.value='menu'
  if(mode.value==='film'&&e.key==='ArrowRight')next()
  if(mode.value==='film'&&e.key==='ArrowLeft')next(-1)
}
onMounted(()=>{
  window.addEventListener('keydown',shortcut)
  warm('stop','cab','room')
  void import('./WorldView.vue')
})
onUnmounted(()=>{window.removeEventListener('keydown',shortcut);clearTimeout(rewindTimer)})
</script>

<template>
<main :data-phase="mode" :aria-busy="busy">
  <section v-if="mode==='title'" class="hero">
    <Still scene="stop"/>
    <Rain/>
    <div class="wash"></div>
    <div class="title-copy">
      <div class="mast"><span class="ripple-mark"><i></i></span> R I P P L E</div>
      <h1>涟漪</h1>
      <p class="chapter"><span>第一章</span>最后一班车</p>
      <p class="teaser">如果今天能再过一次，<br>你会为谁多等一分钟？</p>
      <button class="start" :disabled="busy" @click="start">
        {{busy?'正在抵达…':found?'继续故事':'走进这座城市'}}<ArrowRight/>
      </button>
      <button v-if="rounds" class="line" @click="modal='journal'"><Images/>翻开相册</button>
    </div>
    <span class="caption">沿江路　·　星期一　21:39</span>
  </section>
  <WorldView v-if="mode==='world'&&world" :world="world" :round="rounds+1" :paused="!!modal" :busy="busy"
    @step="step" @journal="modal='journal'"/>
  <section v-else-if="mode==='film'&&shot" class="movie" :key="book.frame">
    <Still :scene="shot.image"/>
    <Rain v-if="raining"/>
    <div class="wash"></div>
    <div class="words" aria-live="polite">
      <small>{{clock(shot.at)}}　·　{{shot.where}}</small>
      <h1>{{shot.title}}</h1>
      <p>{{shot.line}}</p>
      <div class="actions">
        <button class="cta" @click="next()">{{book.frame===current!.frames.length-1?'回到家中':'下一幕'}}<ArrowRight/></button>
        <button v-if="book.frame" class="line" @click="next(-1)"><ArrowLeft/>上一幕</button>
        <span class="dots"><i v-for="(_,i) in current!.frames" :key="i" :class="{on:i===book.frame}"></i></span>
      </div>
    </div>
  </section>
  <section v-else-if="mode==='midnight'&&current" class="movie darkroom">
    <Still scene="desk"/>
    <div class="wash"></div>
    <div class="words">
      <small>00:00　·　第 {{rounds}} 个星期一</small>
      <h1>{{rounds===1?'闹钟又响了。':'钟又走到了原点。'}}</h1>
      <p v-if="rounds===1">日历没有翻页。窗外，昨天那场雨正一滴一滴回到天上。桌上多了一张相纸。</p>
      <p v-else>相册里又多了一个星期一。试着叠起两张相纸，看看同一个地方发生了什么。</p>
      <div class="actions">
        <button v-if="rounds>1" class="cta" @click="modal='compare'"><ChevronsLeftRight/>重叠时间线</button>
        <button :class="rounds>1?'line':'cta'" @click="rewind">回到早上 07:30<RotateCcw/></button>
        <button class="line" @click="keep(rounds-1)">翻到星期二 <ArrowRight/></button>
      </div>
    </div>
    <button class="paper keepsake" aria-label="翻开星期一的相册" @click="modal='journal'">
      <span class="print"><Still :scene="current.print"/></span>
      <span>{{current.caption}}</span>
    </button>
  </section>
  <section v-else-if="mode==='rewind'" class="movie rewind">
    <Still scene="stop"/><Rain reverse/><div class="wash"></div>
    <div class="reprise">星期一　·　07:30</div>
  </section>
  <section v-else-if="mode==='tuesday'&&ending" class="movie">
    <Still scene="tuesday"/><div class="wash"></div>
    <div class="words">
      <small>星期二　·　07:30　　第一章 完</small>
      <h1>明天，真的来了。</h1>
      <p>{{ending.reel.tomorrow}}</p>
      <p class="coda">你没有见过所有的可能。但这是你选择留下的明天。</p>
      <div class="actions">
        <button class="cta" @click="modal='journal'">翻看其他星期一<Images/></button>
        <button class="line" @click="rewind">再过一次 <RotateCcw/></button>
      </div>
    </div>
  </section>
  <div v-if="mode!=='rewind'" class="topbar row">
    <button v-if="mode!=='title'&&(rounds||world?.clues.length)" class="circle" aria-label="相册与线索" @click="modal='journal'"><BookOpen/></button>
    <button class="circle" :aria-label="muted?'打开声音':'关闭声音'" @click="toggle"><VolumeX v-if="muted"/><Volume2 v-else/></button>
    <button v-if="mode!=='title'" class="circle" aria-label="暂停与菜单" @click="modal='menu'"><Menu/></button>
  </div>
  <Journal v-if="modal==='journal'||modal==='compare'" :films="book.rolls" :clues="world?.clues??[]" :live="mode==='world'||(!book.steps.includes('depart')&&found)"
    :compare="modal==='compare'" @close="modal=''" @keep="keep" @rewind="run($event)"/>
  <DialogPanel v-if="modal==='menu'" title="涟漪　/　最后一班车" @close="modal=''">
    <p>{{volatile?'本次进度只能在当前页面使用。':'已经自动保存在这个浏览器。'}}{{rounds?'已走过 '+rounds+' 个星期一。':''}}</p>
    <div class="options">
      <button @click="modal=''">回到现场 <ArrowRight/></button>
      <button v-if="rounds" @click="modal='journal'">星期一的相册 <Images/></button>
      <button @click="modal='';mode='title'">回到封面 <ArrowLeft/></button>
    </div>
  </DialogPanel>
  <DialogPanel v-if="modal==='keep'" title="让时间走到星期二？" @close="modal=''">
    <p>你会从第 {{chosen+1}} 个星期一「{{book.rolls[chosen].reel.caption}}」醒来。其他照片都留在相册里。{{!book.steps.includes('depart')?'当前还没发车的这一天会结束。':''}}</p>
    <div class="actions"><button class="cta" @click="turn">翻过台历 <ArrowRight/></button><button class="line" @click="modal=''">先不翻</button></div>
  </DialogPanel>
  <div v-if="error" class="toast" role="alert">{{error}} <button @click="error=''">知道了</button></div>
  <div v-else-if="volatile" class="warning" role="status">{{bad?'旧进度无法读取，已保留原数据。':''}}本次体验仅在本页有效。</div>
</main>
</template>
