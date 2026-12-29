<script setup lang="ts">
import {computed,nextTick,onMounted,onUnmounted,ref,watch} from 'vue'
import {ArrowDown,ArrowRight,ChevronRight,Clock3,FastForward,History,MessageCircle,
  Pause,Play,RotateCcw,Ellipsis,StepForward,X,Bell,BellOff,CheckCheck} from '@lucide/vue'
import {chosen,type Moment,type Path,type Result} from './path'
import type {Origin} from './archive'
import MonthScene from './MonthScene.vue'
import {useChatDelivery} from './useChatDelivery'
import FreeAction from './FreeAction.vue'
import './chat.css'

const props=defineProps<{data:Result;path:Path;origin:Origin;busy:boolean;playing:boolean;preview?:boolean;
  age?:string;focus?:string;error?:string;greet?:boolean;delay?:number}>()
const emit=defineEmits<{answer:[id:string];step:[through:number];play:[];pause:[];fork:[month:number];
  settings:[];timeline:[];leave:[];navigate:[tab:'fork'|'parallel'|'letters']}>()
const {shown,typing,greeting,outgoing,sound,unavailable,toggleSound,begin,deliver}=useChatDelivery(props)
const events=computed(()=>shown.value.events)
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
const pending=computed(()=>shown.value.pending)
const demoChoice=computed(()=>props.preview && pending.value?.month===2)
const done=computed(()=>last.value.month===shown.value.horizon)
const yearEnd=computed(()=>12*(Math.floor(last.value.month/12)+1))
const months=ref<HTMLElement>()
const stream=ref<HTMLElement>()
const follow=ref(true)
const thinking=ref(false)
const more=ref(false)
const inspect=ref<number>()
const waiting=computed(()=>props.preview ? '海边的一年 · 试玩' : props.path.name)
const date=(value:string)=>value.replace(/-(\d\d)$/,(_,n)=>' 年 '+Number(n)+' 月')
const turn=computed(()=>events.value.filter(e=>e.decision))
function question(month:number,prompt:string){
  return month===2 && props.preview ? '这一年，你想从哪里开始？' : prompt
}
function describe(e:Moment){
  if(e.action==='BEGIN'){
    if(props.preview) return '我也想过这个问题。你想念的是海，还是想换一种过日子的方式？'
    if(props.path.directions) return '那时我也拿不准。要不，先跟我走一段，看看日子过得怎么样？'
    return e.text.replace(/^你写下「.*?」。/u,'').replace(/^你/,'我')
  }
  if(e.action==='REVIEW'){
    const completed=e.after.completed-(events.value[e.month-13]?.after.completed ?? 0)
    return '我翻了翻这一年的记录。'+(completed?'这一年，我完成了 '+completed+' 个阶段。':'这一年，手头的事还没做完。')+
      '接下来，我想试试「'+e.after.target+'」。'
  }
  if(e.action==='DIRECTION' && e.after.life?.usedHours===0)
    return '方向定了。不过这个月没腾出时间，我还没开始。'
  const prefix='你选择'+chosen(e)+'。'
  const text=e.text.startsWith(prefix) ? e.text.slice(prefix.length) || e.reason : e.text
  return text.replace(/^你选择「.*?」，先/u,'那个月，我先').replace(/^你/,'我')
    .replace(/^(难得有连贯的空档，|几次零散的空档，)你/,'$1我')
    .replace('几段排得很紧的日子过后，你','几段排得很紧的日子过后，我')
    .replace('这段时间想做到的是「'+e.after.target+'」。','')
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
  if(props.busy || typing.value || !pending.value) return
  follow.value=true
  begin(pending.value.options.find(o=>o.id===id)?.label ?? '这次请你帮我选。')
  emit('answer',id)
}
function act(target?:number){
  more.value=false
  if(!target && props.playing){emit('pause');deliver();return}
  if(props.busy || typing.value) return
  follow.value=true
  begin()
  if(target) emit('step',target)
  else emit('play')
}
function nudge(){
  thinking.value=!thinking.value
  nextTick(()=>{if(thinking.value) months.value?.querySelector('.aside-note')?.scrollIntoView({block:'center'});else bottom()})
}
watch(()=>pending.value?.month,()=>thinking.value=false)
watch(()=>[last.value.month,pending.value?.month,done.value,typing.value],()=>{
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
  <div class="chat-messenger" :class="{'with-scene':last.month>1}">
    <div class="scene-column">
      <MonthScene v-if="last.month>1" mode="chat" :origin="origin" :path="path" :events="events"
        :month="sceneMonth" @pause="emit('pause')"/>
      <div v-else class="departure">
        <span>{{preview?'试玩故事':'那时的我'}}</span>
        <strong>{{preview?'海边的一年':focus}}</strong>
      </div>
      <div class="pulse" role="group" :aria-label="'第 '+sceneMonth+' 个月的状态与当月变化'">
        <span>第 {{sceneMonth}} 月</span>
        <div v-for="item in changes" :key="item.name">
          {{item.name}} <strong>{{item.value}}</strong>{{item.limit?'/'+item.limit:'h'}}
          <b v-if="item.delta" :class="{loss:item.delta<0}">{{item.delta>0?'+':''}}{{item.delta}}</b>
        </div>
      </div>
    </div>
    <div class="chat-conversation">
      <div class="chat-head">
        <div class="chat-start">
          <button v-if="turn.length" :disabled="busy" @click="emit('navigate','fork')" title="如果当时" aria-label="如果当时"><RotateCcw/></button>
          <button :aria-pressed="sound" :title="sound?'关闭消息提示音':'打开消息提示音'" aria-label="消息提示音" @click="toggleSound">
            <Bell v-if="sound"/><BellOff v-else/>
          </button>
        </div>
        <div class="chat-contact" role="status">
          <strong>{{typing?'对方正在输入…':'未来的我'}}</strong>
          <small>{{unavailable?'暂时无法播放提示音':waiting}}</small>
        </div>
        <div class="chat-end-tools">
          <button :disabled="busy" @click="emit('timeline')" aria-label="切换到时间线" title="时间线"><History/></button>
          <button :disabled="busy" aria-label="推演设置与菜单" title="设置与档案" @click="emit('settings')"><Ellipsis/></button>
        </div>
      </div>
      <div ref="stream" class="chat-scroll" @scroll.passive="checkPosition" tabindex="0" aria-label="推演消息">
        <div ref="months" class="chat-inner" role="log" aria-label="聊天记录" aria-relevant="additions">
          <div v-if="focus" class="chat-outgoing chat-initial"><div class="chat-say">{{focus}}</div></div>
          <div v-for="e in greeting?[]:events" :key="e.month" :data-month="e.month" class="chat-month">
            <div class="date-rule"><span>{{date(e.date)}} · 第 {{e.month}} 个月</span></div>
            <template v-if="e.decision">
              <div class="chat-incoming"><div class="chat-say">{{question(e.month,e.decision.prompt)}}</div></div>
              <div class="chat-outgoing">
                <div class="chat-sent"><small v-if="e.automatic">人物代选</small>
                  <div class="chat-say">{{chosen(e)}}</div>
                  <button :disabled="busy" @click="emit('fork',e.month)" :aria-label="'回到第 '+e.month+' 个月改选'"><RotateCcw/>换个选择</button>
                </div>
              </div>
            </template>
            <div class="chat-incoming">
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
                  <small v-if="e.action==='DIRECTION'">这段时间的目标 · {{e.after.target}}</small>
                  <small>精力 {{e.after.energy}} / 6 · 准备 {{e.after.preparation}} / 10<template v-if="e.after.life"> · 压力 {{e.after.life.stress}} / 100 · 空闲 {{e.after.life.spareHours}} 小时</template></small>
                  <small v-if="e.after.life?.balance!=null">月末余额 {{e.after.life.balance.toLocaleString('zh-CN')}} 元</small>
                  <button v-if="e.causeMonth" @click="locate(e.causeMonth)">看第 {{e.causeMonth}} 个月的经历 ←</button>
                </div>
              </div>
            </div>
          </div>
          <div class="waiting-message" v-if="pending && !greeting" :key="'p'+pending.month">
            <div class="date-rule">
              <span>第 {{pending.month}} 个月<template v-if="age"> · {{Number(age)+Math.floor(pending.month/12)}} 岁</template> · {{pending.context}}</span>
            </div>
            <div class="chat-incoming" :class="{'fork-title':pending.options[0].id==='A'}">
              <div class="chat-say">{{question(pending.month,pending.prompt)}}
                <small v-if="demoChoice">选一句回复，看看一年后。看完还能改选。</small>
                <small v-else-if="pending.options[0].id==='A'">每周可安排 {{last.after.weeklyHours}} 小时</small>
              </div>
            </div>
            <template v-if="!typing">
              <div v-if="thinking" class="aside-note">
                <button aria-label="收起提醒" @click="nudge"><X/></button>
                <p>{{pending.options.some(o=>o.id==='A')?'如果没有人替你拿主意，你更愿意承受哪一种代价？':'如果这一次先不追求进度，你最想留住什么？'}}</p>
                <button :disabled="busy" @click="answer('AUTO')">这次仍交给人物决定 <ArrowRight/></button>
              </div>
              <div :class="pending.options[0].id==='A'?'fork-cards':'quick-options'" role="group" aria-label="选择回复">
                <button v-for="opt in pending.options" :key="opt.id" :disabled="busy" @click="answer(opt.id)">
                  <span>{{opt.label}}<small>{{opt.tradeoff}}{{budget(opt.id)}}</small></span>
                  <ArrowRight/>
                </button>
              </div>
              <button v-if="!thinking && !demoChoice" class="delegate" :disabled="busy" @click="nudge">这次交给人物决定 <ChevronRight/></button>
            </template>
          </div>
          <div v-if="outgoing" class="chat-outgoing just-sent">
            <div class="chat-say">{{outgoing}}<CheckCheck v-if="!busy"/></div>
          </div>
          <div v-if="typing" class="chat-incoming chat-typing" aria-hidden="true">
            <div class="chat-say"><i></i><i></i><i></i></div>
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
        </div>
      </div>
      <Teleport to="#chat-tools"><slot name="extra"/></Teleport>
      <div class="chat-dock">
        <button v-if="!follow" class="jump-now" @click="bottom"><ArrowDown/>回到最新</button>
        <p v-if="error" class="error" role="alert">{{error}}</p>
        <FreeAction v-if="pending && !demoChoice" v-show="!typing" chat :decision="pending" :events="events" :busy="busy||typing" @answer="answer"/>
        <div v-if="typing && !playing" class="receipt">{{outgoing?'已发送':'等待回复'}}<button v-if="!busy" @click="deliver()">立即显示</button></div>
        <div v-else-if="done && !typing" class="finish-chat"><slot name="finish"/></div>
        <template v-else-if="!pending || playing">
          <div class="reply-steps">
            <button :disabled="(busy||typing)&&!playing" class="continue" @click="act()">
              <Pause v-if="playing"/><Play v-else/>{{playing?'暂停':'继续推演'}}
            </button>
            <button v-if="!playing" :aria-expanded="more" @click="more=!more">{{more?'收起':'更多玩法'}}<ChevronRight/></button>
          </div>
          <small v-if="!more && !playing && !path.automatic && turn.length<=1" class="next-hint">遇到下一次选择时，会自动停下来。</small>
          <div v-if="more && !playing" class="chat-shortcuts">
            <button :disabled="busy||typing" @click="act(last.month+1)"><StepForward/>推进一个月</button>
            <button :disabled="busy||typing" @click="act(data.horizon)"><FastForward/>{{path.automatic?'自动推演到终点':'跳到下一次选择'}}</button>
            <button :disabled="busy||playing||typing" @click="act(yearEnd)"><Clock3/>推进至第 {{yearEnd/12}} 年末</button>
            <button :disabled="busy||typing" @click="emit('navigate','letters')"><MessageCircle/>问问未来</button>
          </div>
        </template>
        <small class="mobile-tip" v-if="preview">试玩不存档<button @click="emit('leave')" :disabled="busy">换成我的起点 →</button></small>
      </div>
    </div>
  </div>
</template>
