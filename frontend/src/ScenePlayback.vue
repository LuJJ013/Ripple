<script setup lang="ts">
import {computed,defineAsyncComponent,ref,watch} from 'vue'
import {ArrowLeft,ArrowRight,ChevronDown,Ellipsis,History,Pause,Play,RotateCcw,X} from '@lucide/vue'
import type {Origin} from './archive'
import {chosen,freeHours,type Path,type Result} from './path'
import {photoFor} from './scenery'
import {objectsFor} from './sceneObjects'
import {canEnterPiano,pianoMemory} from './pianoStory'
import FreeAction from './FreeAction.vue'
import SceneChoices from './SceneChoices.vue'
import ScenePhoto from './ScenePhoto.vue'
import MonthScene from './MonthScene.vue'
import './scene-playback.css'

const StoryAlbum=defineAsyncComponent(()=>import('./StoryAlbum.vue'))
const ObjectScene=defineAsyncComponent(()=>import('./ObjectScene.vue'))
const PianoEvening=defineAsyncComponent(()=>import('./PianoEvening.vue'))
const props=defineProps<{data:Result;path:Path;origin:Origin;busy:boolean;playing:boolean;preview?:boolean;error?:string}>()
const emit=defineEmits<{answer:[id:string];step:[through:number];play:[];pause:[];fork:[month:number];
  settings:[];editHours:[];timeline:[];leave:[];samples:[];restart:[];toEnd:[];navigate:[tab:'fork'|'parallel'|'letters']}>()
const last=computed(()=>props.data.events.at(-1)!)
const pending=computed(()=>props.data.pending)
const demoFirst=computed(()=>props.preview && pending.value?.month===2)
const done=computed(()=>last.value.month===props.data.horizon)
const packed=computed(()=>freeHours(last.value.after.weeklyHours,props.path.life)<=0)
const yearEnd=computed(()=>(Math.floor(last.value.month/12)+1)*12)
const memory=computed(()=>pianoMemory(props.path,props.origin,props.data.events))
const piano=computed(()=>canEnterPiano(props.path,props.origin,pending.value))
const room=computed(()=>objectsFor(props.path,last.value,props.origin,pending.value))
const showList=ref(false)
const inRoom=computed(()=>piano.value && !showList.value)
const more=ref(false)
const skip=ref<HTMLDialogElement>()
const other=ref<HTMLDialogElement>()
const info=ref(false)
const headline=computed(()=>{
  const e=last.value
  if(e.month===2 && memory.value) return '那两小节'
  if(['DIRECTION','DO','PLAN'].includes(e.action)) return chosen(e)
  if(done.value) return props.path.years===1?'一年之后':props.path.years+' 年之后'
  return e.title
})
const passage=computed(()=>{
  const e=last.value
  if(e.month===2 && memory.value) return memory.value.night
  if(e.action==='DIRECTION' && e.after.life?.usedHours===0) return '方向定了。但这个月没腾出时间，还没真正开始。'
  if(e.action==='DO' || e.action==='PLAN') return '接下来，试试看能不能做到「'+e.after.target+'」。'
  if(e.action==='REVIEW' && e.causeMonth){
    const then=props.data.events[e.causeMonth-1]
    return '第 '+then.month+' 个月，'+then.text
  }
  return e.text.replace(/^你选择「.*?」，先/u,'你先')
})
function answer(id:string){
  if(props.busy || !pending.value) return
  other.value?.close()
  emit('answer',id)
}
watch(()=>[last.value.month,pending.value?.month],()=>{
  more.value=false
  info.value=false
  showList.value=false
  window.scrollTo({top:0})
})
</script>

<template>
  <div class="story-view" :data-month="pending?.month ?? last.month" :aria-busy="busy">
    <PianoEvening v-if="inRoom" story :preview="preview" :busy="busy" @answer="answer"
      @leave="showList=true" @samples="emit('samples')"/>
    <template v-else>
      <div class="scene-bar">
        <span class="logo"><img src="/fork.svg" alt="">WhatIf</span>
        <button v-if="demoFirst" class="switch-sample" :disabled="busy" aria-haspopup="dialog"
          @click="emit('samples')">换个场景<ChevronDown/></button>
        <span v-else-if="preview" class="scene-date">试玩</span>
        <span v-else-if="pending" class="scene-date">第 {{pending.month}} 个月</span>
        <button v-else class="scene-date" :aria-expanded="info" :aria-label="'第 '+last.month+' 个月的推演依据'"
          @click="emit('pause');info=!info">第 {{last.month}} 个月 <ChevronDown/></button>
        <span class="bar-space"></span>
        <button v-if="preview" class="quit-demo" :disabled="busy" @click="emit('leave')">换成我的起点 →</button>
        <template v-if="!demoFirst">
          <MonthScene v-if="last.month>1" mode="story" :origin="origin" :path="path" :events="data.events"
            :month="last.month" @pause="emit('pause')" @fork="emit('fork',$event)"/>
          <button class="scene-tool" aria-label="切换到时间线" title="时间线" :disabled="busy" @click="emit('timeline')"><History/></button>
          <button v-if="!preview" class="scene-tool" aria-label="推演设置与菜单" title="设置与档案" :disabled="busy" @click="emit('settings')"><Ellipsis/></button>
        </template>
      </div>
      <div v-if="info" class="scene-info">
        {{last.date}} · {{last.context}}
        <small v-if="last.after.life">这月用去 {{last.after.life.usedHours}} 小时，留给自己 {{last.after.life.spareHours}} 小时</small>
        <small v-if="last.after.life?.balance!=null">月末余额 {{last.after.life.balance.toLocaleString('zh-CN')}} 元</small>
        <small>当时想做的事 · {{last.after.target}}</small>
      </div>
      <template v-if="pending">
        <ObjectScene v-if="room && !showList" :key="pending.month" :room="room" :busy="busy" :preview="demoFirst"
          @answer="answer" @leave="showList=true"/>
        <SceneChoices v-else :key="pending.month" :path="path" :origin="origin" :previous="last" :decision="pending"
          :busy="busy" :preview="preview" @answer="answer"/>
        <div class="alternate-actions" v-if="!demoFirst || room || piano">
          <button v-if="room" :disabled="busy" @click="showList=!showList">{{showList?'回到物件':'直接看选项'}}</button>
          <button v-if="piano" :disabled="busy" @click="showList=false"><ArrowLeft/>走到琴边</button>
          <button v-if="!demoFirst" :disabled="busy" aria-haspopup="dialog" @click="other?.showModal()">其他做法 <ChevronDown/></button>
        </div>
        <dialog v-if="!demoFirst" class="scene-menu" ref="other" aria-label="其他做法">
          <div class="spread"><b>其他做法</b><button aria-label="返回场景" @click="other?.close()"><X/></button></div>
          <button class="link" :disabled="busy" @click="answer('AUTO')">这次交给人物决定</button>
          <FreeAction :decision="pending" :events="data.events" :busy="busy" @answer="answer"/>
        </dialog>
      </template>
      <div v-else class="scene-moment" :class="{ending:done}" :data-scene-month="last.month">
        <ScenePhoto :photo="photoFor(path,last,origin)"/>
        <StoryAlbum v-if="done" :path="path" :events="data.events" :origin="origin" :busy="busy" :preview="preview"
          @fork="emit('fork',$event)" @restart="emit('restart')"/>
        <div :key="last.month" class="scene-words" aria-live="polite" aria-atomic="true">
          <div class="scene-stamp">{{last.date.replace('-',' 年 ').replace(/ 0(\d)$/,' $1')}} 月
            <template v-if="last.automatic"> · 人物代选</template>
            <template v-if="done && last.after.direction"> · {{last.after.direction}}</template>
          </div>
          <h1>{{headline}}</h1>
          <p v-if="memory?.month===last.month">{{memory.echo}}</p>
          <p>{{passage}}</p>
          <p v-if="packed && !done && last.month===1">这周的时间都留给了日常。腾出一点空闲后，计划才能开始。</p>
        </div>
        <div v-if="done" class="scene-controls scene-end"><slot name="finish"/></div>
        <div v-else class="scene-controls">
          <button class="scene-continue" :disabled="busy && !playing" @click="emit('play')">
            <Pause v-if="playing"/><Play v-else/>{{playing?'暂停':'继续推演'}}
          </button>
          <button v-if="packed && !playing && !preview && freeHours(40,path.life)>0" :disabled="busy"
            @click="emit('editHours')">调整可用时间</button>
          <button v-if="last.decision && !playing" :disabled="busy" :aria-label="'回到第 '+last.month+' 个月改选'"
            @click="emit('fork',last.month)"><RotateCcw/>换个选择</button>
          <button v-if="!playing" :aria-expanded="more" @click="more=!more">{{more?'收起':'更多玩法'}}<ChevronDown/></button>
        </div>
        <div v-if="more && !playing && !done" class="scene-shortcuts">
          <button :disabled="busy" @click="emit('step',last.month+1)">推进一个月</button>
          <button v-if="path.automatic || !packed || path.directions" :disabled="busy" @click="emit('step',data.horizon)">{{path.automatic?'自动推演到终点':'跳到下一次选择'}}</button>
          <button :disabled="busy" @click="emit('step',yearEnd)">推进至第 {{yearEnd/12}} 年末</button>
          <button v-if="!path.automatic" :disabled="busy" aria-haspopup="dialog" @click="skip?.showModal()">快进到结局</button>
          <button :disabled="busy" @click="emit('navigate','letters')">问问未来</button>
        </div>
        <dialog ref="skip" class="scene-menu" aria-label="快进到结局">
          <div class="spread"><b>快进到第 {{path.years}} 年末？</b><button aria-label="取消快进" @click="skip?.close()"><X/></button></div>
          <p>已经走过的月份会保留。剩下的决定交给人物，之后仍能回到某个月改选。</p>
          <button class="primary" :disabled="busy" @click="skip?.close();emit('toEnd')">让人物走完这一程 <ArrowRight/></button>
        </dialog>
      </div>
    </template>
    <p v-if="error" class="scene-error" role="alert">{{error}}</p>
    <Teleport to="#story-tools"><slot name="extra"/></Teleport>
  </div>
</template>
