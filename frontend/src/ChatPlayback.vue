<script setup lang="ts">
import {computed,nextTick,onMounted,onUnmounted,ref,watch} from 'vue'
import {ArrowDown,ArrowRight,ChevronRight,Clock3,FastForward,History,MessageCircle,
  Pause,Play,RotateCcw,SlidersHorizontal,StepForward,X,Compass,Footprints} from '@lucide/vue'
import {chosen,type Moment,type Path,type Result} from './path'
import type {Origin} from './archive'
import MonthScene from './MonthScene.vue'
import FreeAction from './FreeAction.vue'
import './chat.css'

const props=defineProps<{data:Result;path:Path;origin:Origin;busy:boolean;playing:boolean;preview?:boolean;
  age?:string;focus?:string;error?:string}>()
const emit=defineEmits<{answer:[id:string];step:[through:number];play:[];pause:[];fork:[month:number];
  settings:[];timeline:[];leave:[];navigate:[tab:'fork'|'parallel'|'letters']}>()
const events=computed(()=>props.data.events)
const last=computed(()=>events.value.at(-1)!)
const reading=ref<number>()
const sceneMonth=computed(()=>reading.value ?? last.value.month)
const changes=computed(()=>{
  const previous=events.value[sceneMonth.value-2]?.after
  const now=events.value[sceneMonth.value-1].after
  return [
    {name:'精力',value:now.energy,limit:6,delta:now.energy-(previous?.energy??now.energy)},
    {name:'准备',value:now.preparation,limit:10,delta:now.preparation-(previous?.preparation??now.preparation)},
    {name:'投入',value:now.hoursSpent,limit:0,delta:now.hoursSpent-(previous?.hoursSpent??0)}
  ]
})
const pending=computed(()=>props.data.pending)
const done=computed(()=>last.value.month===props.data.horizon)
const yearEnd=computed(()=>12*(Math.floor(last.value.month/12)+1))
const months=ref<HTMLElement>()
const stream=ref<HTMLElement>()
const follow=ref(true)
const thinking=ref(false)
const inspect=ref<number>()
const waiting=computed(()=>pending.value ? '等你回复' : done.value ? '已抵达终点' :
  props.playing ? '正在推演' : '已暂停')
const date=(value:string)=>value.replace(/-(\d\d)$/,(_,n)=>' 年 '+Number(n)+' 月')
const turn=computed(()=>events.value.filter(e=>e.decision))
function describe(e:Moment){
  // 起点和本人的回复已经单独出现，避免重复朗读。
  if(e.action==='BEGIN' && props.focus) return e.text.replace(/^你写下「.*?」。/u,'')
  if(!e.selected) return e.text
  const prefix='你选择'+chosen(e)+'。'
  if(e.text.startsWith(prefix)) return e.text.slice(prefix.length) || e.reason
  return e.text.replace(/^你选择「.*?」，先/u,'你先')
}
function budget(id:string){
  const c=props.path.life
  if(!c || c.income==null || c.expenses==null || c.savings==null || !(c.extraA||c.extraB) || !['A','B'].includes(id)) return ''
  const net=c.income-c.expenses-((id==='A'?c.extraA:c.extraB)??0)
  return ' · 月结余 '+(net>0?'+':'')+net.toLocaleString('zh-CN')+' 元'
}
function bottom(){
  const el=stream.value
  follow.value=true
  reading.value=undefined
  if(!el) return
  const prompt=el.querySelector('.waiting-message .fork-title')
  el.scrollTop=el.scrollHeight
  if(prompt && !thinking.value){
    const offset=prompt.getBoundingClientRect().top-el.getBoundingClientRect().top
    if(offset<10) el.scrollTop+=offset-10
  }
}
function checkPosition(){
  const el=stream.value
  if(!el) return
  follow.value=el.scrollHeight-el.clientHeight-el.scrollTop<56
  if(follow.value){
    reading.value=undefined
    return
  }
  // Match the month near the top of the reading area, even on a long replay.
  const rows=months.value?.querySelectorAll<HTMLElement>('[data-month]')
  if(!rows?.length) return
  const at=el.getBoundingClientRect().top+Math.min(80,el.clientHeight*.25)
  let low=0,high=rows.length-1
  while(low<high){
    const mid=Math.floor((low+high)/2)
    if(rows[mid].getBoundingClientRect().bottom<at) low=mid+1
    else high=mid
  }
  reading.value=Number(rows[low].dataset.month)
}
function locate(m:number){
  if(!props.busy) emit('pause')
  const el=months.value?.querySelector<HTMLElement>('[data-month="'+m+'"]')
  if(el && stream.value) stream.value.scrollTop+=el.getBoundingClientRect().top-stream.value.getBoundingClientRect().top-8
  checkPosition()
}
function reveal(m:number){
  if(!props.busy) emit('pause')
  inspect.value=inspect.value===m?undefined:m
  nextTick(()=>locate(m))
}
function answer(id:string){
  if(props.busy || !pending.value) return
  follow.value=true
  emit('answer',id)
}
function act(target?:number){
  if(props.busy && !props.playing) return
  follow.value=true
  if(target) emit('step',target)
  else emit('play')
}
function nudge(){
  thinking.value=!thinking.value
  nextTick(()=>{if(thinking.value) months.value?.querySelector('.aside-note')?.scrollIntoView({block:'center'});else bottom()})
}
watch(()=>props.data.pending?.month,()=>thinking.value=false)
watch(()=>[last.value.month,pending.value?.month,done.value],()=>{
  if(follow.value) nextTick(bottom)
})
let observer:ResizeObserver|undefined
onMounted(()=>{
  bottom()
  observer=new ResizeObserver(()=>{if(follow.value) bottom()})
  if(stream.value) observer.observe(stream.value)
  if(months.value) observer.observe(months.value)
})
onUnmounted(()=>observer?.disconnect())
</script>

<template>
  <div class="chat-messenger" :class="{choosing:pending?.options[0]?.id==='A','with-scene':last.month>1}">
    <MonthScene v-if="last.month>1" mode="chat" :origin="origin" :path="path" :events="events"
      :month="sceneMonth" @pause="emit('pause')"/>
    <div class="chat-conversation">
      <div class="chat-head">
        <img src="/fork.svg" alt="" class="chat-portrait">
        <div class="chat-contact"><strong>WhatIf · {{path.name}}</strong>
          <small><i></i>{{waiting}} · 第 {{pending?.month ?? last.month}} 个月{{preview?' · 试玩':''}}</small>
        </div>
        <button v-if="turn.length" :disabled="busy" @click="emit('navigate','fork')">如果当时</button>
        <button :disabled="busy" @click="emit('timeline')" aria-label="切换到时间线" title="查看时间线和当月数据"><History/>时间线</button>
        <button :disabled="busy" class="gear" aria-label="推演设置与菜单" @click="emit('settings')"><SlidersHorizontal/></button>
      </div>
      <div class="meter-mobile"><i :style="{width:100*last.month/data.horizon+'%'}"></i></div>
      <div class="pulse" role="group" :aria-label="'第 '+sceneMonth+' 个月的状态与当月变化'">
        <span>第 {{sceneMonth}} 月</span>
        <div v-for="item in changes" :key="item.name">
          {{item.name}} <strong>{{item.value}}</strong>{{item.limit?'/'+item.limit:'h'}}
          <b v-if="item.delta" :key="sceneMonth" :class="{loss:item.delta<0}">{{item.delta>0?'+':''}}{{item.delta}}</b>
        </div>
      </div>
      <div ref="stream" class="chat-scroll" @scroll.passive="checkPosition" tabindex="0" aria-label="推演消息">
        <div ref="months" class="chat-inner" role="log" aria-label="聊天记录" aria-relevant="additions">
          <div v-if="focus && !preview" class="chat-outgoing chat-initial"><div class="chat-say">{{focus}}</div></div>
          <div v-for="e in events" :key="e.month" :data-month="e.month" class="chat-month">
            <div class="date-rule"><span>{{date(e.date)}} · 第 {{e.month}} 个月</span></div>
            <template v-if="e.decision">
              <div class="chat-incoming"><img src="/future.svg" alt=""><div class="chat-say">{{e.decision.prompt}}</div></div>
              <div class="chat-outgoing">
                <div class="chat-sent"><small v-if="e.automatic">人物代选</small>
                  <div class="chat-say">{{chosen(e)}}</div>
                  <button :disabled="busy" @click="emit('fork',e.month)" :aria-label="'回到第 '+e.month+' 个月改选'"><RotateCcw/>换个选择</button>
                </div>
              </div>
            </template>
            <div class="chat-incoming">
              <img src="/future.svg" alt="">
              <div class="chat-sent">
                <div class="chat-say">
                  <b v-if="['REVIEW','SUCCESS','SETBACK','BLOCKED'].includes(e.action)" :class="e.action">{{e.title}}</b>
                  {{describe(e)}}
                </div>
                <button class="evidence-link" :aria-label="'第 '+e.month+' 个月的推演依据'" :aria-expanded="inspect===e.month" @click="reveal(e.month)">
                  {{e.after.life?.phase ?? e.title}} · {{e.after.hoursSpent-(events[e.month-2]?.after.hoursSpent??0)}} 小时 <ChevronRight/>
                </button>
                <div v-if="inspect===e.month" class="chat-explain">
                  <small>{{e.context}}</small>{{e.reason}}
                  <small>精力 {{e.after.energy}} / 6 · 准备 {{e.after.preparation}} / 10<template v-if="e.after.life"> · 压力 {{e.after.life.stress}} / 100 · 空闲 {{e.after.life.spareHours}} 小时</template></small>
                  <small v-if="e.after.life?.balance!=null">月末余额 {{e.after.life.balance.toLocaleString('zh-CN')}} 元</small>
                  <button v-if="e.causeMonth" @click="locate(e.causeMonth)">看第 {{e.causeMonth}} 个月的经历 ←</button>
                </div>
              </div>
            </div>
          </div>
          <div class="waiting-message" v-if="pending" :key="'p'+pending.month">
            <div v-if="pending.options[0].id==='A'" class="fork-title">
              <b>第 {{pending.month}} 月<template v-if="age"> · {{Number(age)+Math.floor(pending.month/12)}} 岁</template>　/　{{pending.context}}</b>
              <h2>{{pending.month===2?(preview?'要不要搬去海边住一年？':focus):'这一年，要换个方向吗？'}}</h2>
              <p>{{preview && pending.month===2 ? '选一条路，看看一年后你会在哪里。' : pending.prompt}}</p>
              <small>每周可安排 {{last.after.weeklyHours}} 小时{{preview && pending.month===2?' · 选择后自动推演到年末':''}}</small>
            </div>
            <template v-else>
              <div class="date-rule"><span>第 {{pending.month}} 个月 · {{pending.context}}</span></div>
              <div class="chat-incoming"><img src="/future.svg" alt=""><div class="chat-say">{{pending.prompt}}</div></div>
            </template>
            <div v-if="thinking" class="aside-note">
              <button aria-label="收起提醒" @click="nudge"><X/></button>
              <b>给自己十秒钟</b>
              <p>{{pending.options.some(o=>o.id==='A')?'如果没有人替你拿主意，你更愿意承受哪一种代价？':'如果这一次先不追求进度，你最想留住什么？'}}</p>
              <button :disabled="busy" @click="answer('AUTO')">这次仍交给人物决定 <ArrowRight/></button>
            </div>
            <div :class="pending.options[0].id==='A'?'fork-cards':'quick-options'" role="group" aria-label="选择回复">
              <button v-for="(opt,i) in pending.options" :key="opt.id" :disabled="busy" @click="answer(opt.id)">
                <template v-if="pending.options[0].id==='A'">
                  <component :is="i?Footprints:Compass"/>
                  <span>{{opt.label}}<small>{{opt.tradeoff}}{{budget(opt.id)}}</small></span>
                  <ArrowRight/>
                </template><template v-else>
                <i>{{String.fromCharCode(65+i)}}</i>
                <span>{{opt.label}}<small>{{opt.tradeoff}}{{budget(opt.id)}}</small></span>
                <ArrowRight/></template>
              </button>
            </div>
            <button v-if="!thinking" class="delegate" :disabled="busy" @click="nudge">这次交给人物决定 <ChevronRight/></button>
          </div>
          <div v-else-if="done" class="chat-end">
            <b>走过了 {{path.years}} 年</b>
            <div v-if="preview && events[1]?.decision" class="echo">
              当初，你选了「{{chosen(events[1])}}」
              <button @click="locate(2)">回看那个月 <ChevronRight/></button>
            </div>
            <p>{{last.after.life?'现在走到了「'+last.after.life.phase+'」。':''}}你亲自做了 {{turn.filter(e=>!e.automatic).length}} 次选择，累计投入 {{last.after.hoursSpent}} 小时。</p>
            <small>之后还要面对的，是「{{last.after.target}}」。</small>
          </div>
          <div v-if="busy&&!pending" class="chat-typing" role="status">正在推演<span>···</span></div>
        </div>
      </div>
      <Teleport to="#chat-tools"><slot name="extra"/></Teleport>
      <div class="chat-dock">
        <button v-if="!follow" class="jump-now" @click="bottom"><ArrowDown/>回到最新</button>
        <p v-if="error" class="error" role="alert">{{error}}</p>
        <FreeAction v-if="pending" chat :decision="pending" :events="events" :busy="busy" @answer="answer"/>
        <div v-else-if="done" class="finish-chat"><slot name="finish"/></div>
        <template v-else>
          <div class="reply-steps">
            <button :disabled="busy&&!playing" class="continue" @click="act()">
              <Pause v-if="playing"/><Play v-else/>{{playing?'暂停':'继续推演'}}
            </button>
            <button :disabled="busy||playing" @click="act(last.month+1)"><StepForward/>推进一个月</button>
            <button v-if="!path.automatic" :disabled="busy||playing" @click="act(data.horizon)"><FastForward/>跳到下一次选择</button>
            <button v-else :disabled="busy||playing" @click="act(data.horizon)"><FastForward/>自动推演到终点</button>
          </div>
          <div class="chat-shortcuts">
            <button :disabled="busy||playing" @click="act(yearEnd)"><Clock3/>推进至第 {{yearEnd/12}} 年末</button>
            <button :disabled="busy" @click="emit('navigate','letters')"><MessageCircle/>问问未来</button>
          </div>
        </template>
        <small class="mobile-tip" v-if="preview">试玩不存档<button @click="emit('leave')" :disabled="busy">换成我的起点 →</button></small>
      </div>
    </div>
  </div>
</template>
