<script setup lang="ts">
import {onMounted,onUnmounted,ref} from 'vue'
import {ArrowLeft,ArrowUpRight,Check,Undo2} from '@lucide/vue'
import {empty} from './archive'
import {defaultDesign,designs,preferredDesign,setDesign,type Design} from './choiceDesign'
import {chosen,message,replay,type Moment,type Path} from './path'
import {fork,type Alternative} from './branches'
import Crossroads from './Crossroads.vue'
import MonthScene from './MonthScene.vue'
import StoryBackdrop from './StoryBackdrop.vue'
import {photoFor} from './scenery'
import './game.css'

const props=defineProps<{design:Design}>()
const current=ref(props.design)
const saved=ref(preferredDesign())
const origin={...empty(),wish:'我想重新学钢琴'}
const path:Path={id:'sample',name:'最初的路',version:4,scenario:'MUSIC',start:'2026-12',years:5,seed:42,
  through:2,answers:{2:'PLAN'},automatic:false,awaiting:false,changes:{},hours:{},
  conditions:{weeklyHours:4,allowContacts:false,allowCosts:false},life:{a:'MUSIC',b:'MUSIC'}}
const events=ref<Moment[]>([])
const result=ref<{path:Path;events:Moment[]}>()
const error=ref('')
const busy=ref(false)
const controller=new AbortController()
async function load(choice?:Alternative){
  if(busy.value) return
  busy.value=true
  error.value=''
  try{
    const next=choice ? fork({origin,date:path.start,text:origin.wish,journey:path},choice) : {path,target:2}
    const run=await replay(origin,next.path,choice?next.target+1:next.target,false,controller.signal)
    if(choice) result.value={path:run.path,events:run.data.events}
    else events.value=run.data.events
  }catch(e){if(!controller.signal.aborted) error.value=message(e)}
  finally{busy.value=false}
}
onMounted(()=>load())
onUnmounted(()=>controller.abort())
function change(value:Design){
  current.value=value
  result.value=undefined
  history.replaceState(null,'','?choices='+value)
  window.scrollTo({top:0})
}
function apply(){
  const next=saved.value===current.value || current.value===defaultDesign ? undefined : current.value
  try{setDesign(next);saved.value=next;error.value=''}
  catch{error.value='浏览器不允许保存样式偏好。仍可在这里体验三种样式。'}
}
</script>

<template>
  <main class="playingPage audition">
    <header>
      <a class="logo" href="/" aria-label="回到 WhatIf"><img src="/fork.svg" alt="">WhatIf</a>
      <nav aria-label="选择界面预览">
        <button v-for="(name,k) in designs" :key="k" :aria-pressed="current===k" :disabled="busy"
          @click="change(k)"><b>{{k.toUpperCase()}}</b>{{name}}</button>
      </nav>
      <button class="apply" :disabled="!events.length || (!saved && current===defaultDesign)"
        :aria-pressed="(saved ?? defaultDesign)===current" @click="apply">
        <template v-if="current===defaultDesign && !saved"><Check/>游戏默认</template>
        <template v-else-if="saved===current"><Check/>已采用 · 还原</template>
        <template v-else-if="current===defaultDesign">恢复默认<Undo2/></template>
        <template v-else>用在游戏中<ArrowUpRight/></template>
      </button>
    </header>
    <section class="game revisit">
      <p v-if="error" role="alert" class="error">{{error}} <button v-if="!events.length" @click="load()">重新连接</button></p>
      <div v-if="result" class="outcome">
        <StoryBackdrop :photos="[photoFor(result.path,result.events[1],origin)]"/>
        <MonthScene mode="entry" :path="result.path" :origin="origin" :events="result.events" :month="2"/>
        <div>
          <small>第 2 个月 · {{origin.wish}}</small>
          <h1>{{chosen(result.events[1])}}</h1>
          <small>一个月后</small>
          <p>{{result.events[2].text}}</p>
          <button class="again" @click="change(current)"><Undo2/>再选一次</button>
        </div>
      </div>
      <Crossroads v-else-if="events.length" :design="current" :path="path" :origin="origin" :events="events"
        :busy="busy" :full="false" :focus="origin.wish" @fork="load"/>
      <p v-else-if="busy" role="status">正在打开这段回忆…</p>
    </section>
    <footer><a href="/"><ArrowLeft/>回到游戏</a><a href="/?scene=piano">走到琴边 · 互动试玩 <ArrowUpRight/></a>预览不写入故事存档</footer>
  </main>
</template>

<style scoped>
.audition{justify-content:space-between}
.audition header{display:grid;grid-template-columns:1fr auto 1fr;align-items:center;width:100%;gap:12px;padding:28px 0}
.audition a{color:inherit;width:fit-content;display:inline-flex;align-items:center;gap:8px;text-decoration:none}
nav{display:flex;align-items:center;gap:20px}
nav button,.apply{font-size:14px;color:#e6e3db;gap:7px;padding-block:10px}
nav button{border-bottom:2px solid transparent}
nav button[aria-pressed=true]{color:#fff;border-color:var(--gold)}
nav b{font-size:12px;color:var(--gold)}
.apply{justify-self:end}
.apply:hover,.audition a:hover,nav button:hover{color:var(--gold)}
.audition footer{width:100%;display:flex;justify-content:space-between;flex-wrap:wrap;font-size:13px}
.audition .outcome{display:grid;grid-template-columns:1fr 1fr;align-items:center;gap:52px;padding:40px 0}
.outcome .scene-entry{aspect-ratio:1.4}
.outcome h1{font:600 30px/1.4 "Microsoft YaHei",sans-serif;margin:14px 0}
.outcome p{font-size:17px}
.again{color:var(--gold);margin-top:26px}
@media(max-width:750px){
 .audition header{grid-template-columns:1fr auto;padding:15px 0 8px}
 nav{grid-area:2 / 1 / 3 / 3;justify-content:space-evenly}
 .audition .logo{font-size:24px}
 .audition .logo img{width:26px}
 .audition footer{font-size:11px;letter-spacing:0}
 .audition .outcome{grid-template-columns:1fr;gap:16px;padding:15px 0}
}
</style>
