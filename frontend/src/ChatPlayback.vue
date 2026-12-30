<script setup lang="ts">
import {computed,nextTick,onMounted,onUnmounted,ref,watch} from 'vue'
import {ArrowDown,ArrowRight,ChevronDown,ChevronRight,Clock3,FastForward,History,MessageCircle,
  Pause,Play,RotateCcw,Ellipsis,StepForward,X,Bell,BellOff,CheckCheck} from '@lucide/vue'
import {chosen,type Moment,type Path,type Result} from './path'
import type {Origin} from './archive'
import MonthScene from './MonthScene.vue'
import StoryBackdrop from './StoryBackdrop.vue'
import {settingPhotos} from './scenery'
import PianoDoor from './PianoDoor.vue'
import {canEnterPiano,pianoMemory} from './pianoStory'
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
const pending=computed(()=>shown.value.pending)
const piano=computed(()=>canEnterPiano(props.path,props.origin,pending.value))
const memory=computed(()=>pianoMemory(props.path,props.origin,events.value))
const textReply=ref(false)
const atPiano=computed(()=>piano.value && !textReply.value)
const hovered=ref<string>()
const peek=computed(()=>typing.value ? undefined : pending.value?.options.find(o=>o.id===hovered.value))
const setting=computed(()=>settingPhotos(props.path,props.origin,events.value[sceneMonth.value-1],peek.value?.id))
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
  if(month===2 && (piano.value || memory.value)) return '琴灯还亮着。今晚，你想怎么过？'
  return month===2 && props.preview ? '这一年，你想从哪里开始？' : prompt
}
function describe(e:Moment){
  if(e.month===2 && memory.value) return memory.value.night
  if(e.action==='BEGIN'){
    if(props.preview) return '我也想过这个问题。你想念的是海，还是想换一种过日子的方式？'
    if(props.path.directions) return '那时我也拿不准。要不，先跟我走一段，看看日子过得怎么样？'
    return e.text.replace(/^你写下「.*?」。/u,'').replace(/^你/,'我')
  }
  if(e.action==='REVIEW') return e.text
  if(e.action==='DO') return '我照这个办法试了一回。接下来，想试试能不能做到「'+e.after.target+'」。'
  if(e.action==='PLAN') return '那天我先理了理头绪，剩下的时间就留给自己了。'
  if(e.action==='REST' && e.decision) return '我没再往日历上添事。原本留给这个计划的时间，就拿来好好歇了歇。'
  if(e.action==='DIRECTION' && e.after.life?.usedHours===0)
    return '方向定了。不过这个月没腾出时间，我还没开始。'
  const prefix='你选择'+chosen(e)+'。'
  const text=e.text.startsWith(prefix) ? e.text.slice(prefix.length) || e.title : e.text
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
watch(()=>pending.value?.month,()=>{thinking.value=false;hovered.value=undefined;textReply.value=false})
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
  <StoryBackdrop :photos="setting"/>
  <div class="chat-messenger" :class="{'with-scene':last.month>1}">
    <div class="scene-column">
      <MonthScene v-if="last.month>1 && !peek" mode="chat" :origin="origin" :path="path" :events="events"
        :month="sceneMonth" @pause="emit('pause')"/>
      <div v-else class="departure">
        <StoryBackdrop inline :photos="setting"/>
        <span>{{peek?'如果我选择':preview?'试玩故事':'那时的我'}}</span>
        <strong>{{peek?.label ?? (preview?'海边的一年':focus)}}</strong>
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
            <div class="date-rule">
              <button class="evidence-link" :aria-label="'第 '+e.month+' 个月的推演依据'" :aria-description="date(e.date)"
                :aria-expanded="inspect===e.month" :title="inspect===e.month?'收起当月情况':'查看当月情况'" @click="reveal(e.month)">
                {{date(e.date)}} · 第 {{e.month}} 个月 <ChevronDown/>
              </button>
            </div>
            <div v-if="inspect===e.month" class="chat-explain">
              {{e.context}}
              <small v-if="e.after.life">这月用去 {{e.after.life.usedHours}} 小时，留给自己 {{e.after.life.spareHours}} 小时</small>
              <small v-if="e.after.life?.balance!=null">月末余额 {{e.after.life.balance.toLocaleString('zh-CN')}} 元</small>
              <small>当时想做的事 · {{e.after.target}}</small>
              <button v-if="e.causeMonth" @click="locate(e.causeMonth)">回看第 {{e.causeMonth}} 个月的经历 ←</button>
            </div>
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
              <div class="chat-say">
                <b v-if="e.action==='REVIEW'">{{e.title}}</b>
                <template v-if="memory?.month===e.month">{{memory.echo}}<br></template>
                {{describe(e)}}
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
              <PianoDoor v-if="piano" :busy="busy" @answer="answer"/>
              <button v-if="piano" class="delegate" :disabled="busy" :aria-expanded="textReply"
                @click="textReply=!textReply;thinking=false">{{textReply?'收起文字选项':'直接文字回复'}} <ChevronDown/></button>
              <div v-if="thinking" class="aside-note">
                <button aria-label="收起提醒" @click="nudge"><X/></button>
                <p>{{pending.options.some(o=>o.id==='A')?'如果没有人替你拿主意，你更愿意承受哪一种代价？':'如果这一次先不追求进度，你最想留住什么？'}}</p>
                <button :disabled="busy" @click="answer('AUTO')">这次仍交给人物决定 <ArrowRight/></button>
              </div>
              <div v-if="!atPiano" :class="pending.options[0].id==='A'?'fork-cards':'quick-options'" role="group" aria-label="选择回复">
                <button v-for="opt in pending.options" :key="opt.id" :disabled="busy" @click="answer(opt.id)"
                  @pointerenter="$event.pointerType==='mouse' && (hovered=opt.id)" @pointerleave="hovered=undefined"
                  @focus="hovered=opt.id" @blur="hovered=undefined">
                  <span>{{opt.label}}<small>{{opt.tradeoff}}{{budget(opt.id)}}</small></span>
                  <ArrowRight/>
                </button>
              </div>
              <button v-if="!thinking && !demoChoice && !atPiano" class="delegate" :disabled="busy" @click="nudge">这次交给人物决定 <ChevronRight/></button>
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
            <div v-if="turn.length" class="echo">
              当初，{{turn[0].automatic?'人物选了':'你选了'}}「{{chosen(turn[0])}}」
              <button @click="locate(turn[0].month)">回看那个月 <ChevronRight/></button>
            </div>
            <small>接下来，还想试试「{{last.after.target}}」。</small>
          </div>
        </div>
      </div>
      <Teleport to="#chat-tools"><slot name="extra"/></Teleport>
      <div class="chat-dock">
        <button v-if="!follow" class="jump-now" @click="bottom"><ArrowDown/>回到最新</button>
        <p v-if="error" class="error" role="alert">{{error}}</p>
        <FreeAction v-if="pending && !demoChoice && !atPiano" v-show="!typing" chat :decision="pending" :events="events" :busy="busy||typing" @answer="answer"/>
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
