<script setup lang="ts">
import {computed} from 'vue'
import {ArrowRight,ChevronDown,History,TrainFront,MoveRight} from '@lucide/vue'
import {chosen,maxPaths,type Moment,type Path,type Option} from './path'
import type {Origin} from './archive'
import type {Design} from './choiceDesign'
import {photoFor} from './scenery'
import ScenePhoto from './ScenePhoto.vue'

const props=defineProps<{
  design:Design;path:Path;origin:Origin;point:Moment;points:Moment[];options:Option[]
  focus:string;answer?:string;busy:boolean;more:boolean;compare:boolean;demo?:boolean
  following?:Moment;advanced:boolean;full:boolean
}>()
defineEmits<{select:[id:string];month:[value:number];more:[];go:[];manage:[]}>()
const title=computed(()=>{
  if(props.demo && props.point.month===2) return '这一年，你想从哪里开始？'
  if(props.point.month===2 && props.point.decision?.options.some(o=>o.id==='DO')) return '那段空闲，你想怎么过？'
  return props.point.decision!.prompt
})
const month=computed(()=>String(props.point.month).padStart(2,'0'))
const many=computed(()=>props.options.length>2)
const call=computed(()=>props.compare?'看看另一条路的一年':'沿这条路继续')
function glint(event:PointerEvent){
  if(props.design!=='c' || event.pointerType!=='mouse') return
  const target=event.currentTarget as HTMLElement
  const box=target.getBoundingClientRect()
  target.style.setProperty('--light-x',((event.clientX-box.left)/box.width*100)+'%')
}
// The label belongs to the proposed action. An A/B alternative can use a different
// scene from the one recorded in the original month, even before it is replayed.
function picture(id:string){
  const after=props.point.after
  const side=id==='A'?'a':id==='B'?'b':undefined
  const life=side && after.life ? {...after.life,scene:props.path.life?.[side] ?? null} : after.life
  return photoFor(props.path,{...props.point,selected:id,after:{...after,life}},props.origin)
}
</script>

<template>
  <div :class="['choice-panel','design-'+design,{many,solo:options.length===1,picked:answer}]" :key="point.month">
    <div class="question">
      <div class="scene-id">
        <TrainFront v-if="design==='b'"/>
        <span class="moment-select">
          第 {{month}} 个月
          <template v-if="points.length>1">
            <ChevronDown/>
            <select aria-label="回到哪次选择" :value="point.month" :disabled="busy"
              @change="$emit('month',Number(($event.target as HTMLSelectElement).value))">
              <option v-for="e in points" :key="e.month" :value="e.month">第 {{e.month}} 个月 · {{e.automatic?'人物决定':'我的选择'}}</option>
            </select>
          </template>
        </span>
        <i></i>
        <span>{{focus}}</span>
      </div>
      <h1 :class="{long:title.length>22}">{{design!=='b' && title.length<=22 ? title.replace('，','，\n') : title}}</h1>
      <details class="then">
        <summary><History/>{{point.automatic?'当时人物选了':'当时你选了'}}「{{chosen(point)}}」<ChevronDown/></summary>
        <div>
          <span>{{point.date}} · {{point.context}}</span>
          <p>{{point.reason}}</p>
          <p v-if="following?.causeMonth===point.month">下一个月 · {{following.text}}</p>
        </div>
      </details>
    </div>
    <div :class="['paths',options.length===1?'only-route':'alternatives']"
      role="group" aria-label="换一个选择">
      <div class="junction" aria-hidden="true" v-if="design==='c'"></div>
      <component :is="options.length===1?'div':'button'" v-for="(o,i) in options" :key="o.id" :class="['route',{current:answer===o.id}]"
        :disabled="busy || undefined" :aria-pressed="options.length===1?undefined:answer===o.id"
        @pointermove="glint" @click="options.length>1 && $emit('select',o.id)">
        <template v-if="design==='a'">
          <span class="print">
            <ScenePhoto :photo="picture(o.id)"/>
            <svg class="mark" viewBox="0 0 72 70" aria-hidden="true">
              <path d="M56 11C43 1 15 10 8 31S20 67 44 61 76 32 56 17Q46 9 34 12M22 36L32 46Q46 23 66 9"/>
            </svg>
          </span>
        </template>
        <template v-else-if="design==='b'">
          <span class="stop" aria-hidden="true">{{String.fromCharCode(65+i)}}</span>
        </template>
        <span v-else class="branch-line" aria-hidden="true">
          <svg viewBox="0 0 128 100" preserveAspectRatio="none">
            <path :d="i===0?'M0 100C57 100 51 50 104 50H128':i===options.length-1?'M0 0C57 0 51 50 104 50H128':'M0 50H128'"/>
          </svg>
          <i></i>
        </span>
        <span class="description">
          <strong>{{o.label}}</strong>
          <small>{{o.tradeoff}}</small>
        </span>
        <MoveRight v-if="design!=='a' && options.length>1" class="fwd" aria-hidden="true"/>
      </component>
    </div>
    <div class="follow">
      <template v-if="design==='b'">
        <span class="serial">{{point.date.replace('-',' / ')}}</span>
        <div class="perforation" aria-hidden="true"></div>
        <div class="barcode" aria-hidden="true"></div>
        <span class="stamp" aria-hidden="true">WhatIf<br><em>第 {{month}} 月</em></span>
      </template>
      <template v-if="full">
        <div class="hint" role="status">已存满 {{maxPaths}} 条路。请先腾出一个位置。</div>
        <button class="go" :disabled="busy" @click="$emit('manage')">整理时间线 <ArrowRight/></button>
      </template>
      <button v-else-if="answer" class="go" :disabled="busy" @click="$emit('go')">
        {{busy?'正在出发…':call}}<ArrowRight/>
      </button>
      <div class="hint" v-else>{{design==='a'?'选一张照片':design==='b'?'选一个目的地':'选一条路'}}，原来的故事会保留。</div>
      <button v-if="advanced && answer" class="more" :aria-expanded="more" :disabled="busy" @click="$emit('more')">
        更多玩法 <ChevronDown/>
      </button>
    </div>
  </div>
</template>

<style scoped src="./choice-panel.css"></style>
