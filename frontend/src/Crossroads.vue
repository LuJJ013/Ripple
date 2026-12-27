<script setup lang="ts">
import {computed,ref,watch} from 'vue'
import {ArrowRight,Split} from '@lucide/vue'
import {chosen,type Moment,type Path} from './path'
import type {Alternative} from './branches'

const props=defineProps<{path:Path;events:Moment[];busy:boolean;full:boolean;month?:number}>()
const emit=defineEmits<{fork:[choice:Alternative];manage:[]}>()
const points=computed(()=>props.events.filter(e=>e.decision))
const month=ref(props.month ?? points.value[0]?.month ?? 0)
const point=computed(()=>points.value.find(e=>e.month===month.value))
const options=computed(()=>point.value?.decision?.options.filter(o=>o.id!==point.value?.selected) ?? [])
const answer=ref(options.value[0]?.id)
watch(month,()=>answer.value=options.value[0]?.id)
function branch(mode:'manual'|'matched'){
  if(point.value && answer.value) emit('fork',{point:point.value,answer:answer.value,mode})
}
</script>

<template>
  <div v-if="!point" class="sheet">
    <h3>第一次选择还没发生</h3>
    <p>回到推演，做完一次决定，就能从这里走另一条路。</p>
  </div>
  <template v-else>
    <div class="spread pick">
      <label>回到哪次选择
        <select v-model.number="month" aria-label="回到哪次选择" :disabled="busy">
          <option v-for="e in points" :value="e.month" :key="e.month">第 {{e.month}} 个月 · {{e.date}} · {{e.automatic?'人物决定':'我的选择'}}</option>
        </select>
      </label>
      <span v-if="full">已存满 12 条。<button class="link" @click="emit('manage')">整理时间线</button></span>
    </div>
    <div class="stage-grid">
      <article class="sheet">
        <span class="eyebrow">当时 · {{point.context}}</span>
        <h3>{{point.decision!.prompt}}</h3>
        <p class="original">{{chosen(point)}}</p>
        <small>{{point.automatic?'当时交给了人物决定':'这是你当时做的决定'}}</small>
        <p>{{point.reason}}</p>
        <template v-if="events[month]?.causeMonth===month">
          <span class="eyebrow">接下来的一个月</span>
          <p>{{events[month].text}}</p>
        </template>
      </article>
      <article class="sheet">
        <span class="eyebrow">如果当时，换一个选择</span>
        <button v-for="o in options" :key="o.id" :aria-pressed="answer===o.id" class="option"
          @click="answer=o.id" :disabled="busy">
          <span>{{answer===o.id?'●':'○'}}</span>
          <span>{{o.label}}<small>{{o.tradeoff}}</small></span>
        </button>
        <div class="actions">
          <button :disabled="busy||full" class="primary" @click="branch('manual')"><Split/>改选并亲自继续</button>
          <button v-if="path.through>month" :disabled="busy||full" @click="branch('matched')">对照到第 {{path.through}} 个月 <ArrowRight/></button>
        </div>
        <small>原路完整保留。亲自继续会从这次决定重新出发。同期对照会沿用原来的时间安排和外部际遇，后续选择由人物自动完成。</small>
      </article>
    </div>
    <slot :point="point" :answer="answer"/>
  </template>
</template>

<style scoped>
.pick{margin:18px 0;flex-wrap:wrap}
.pick label{flex-wrap:wrap;min-width:0}
.pick select{max-width:100%}
.original{color:var(--gold);font-size:17px;margin-bottom:4px}
.option[aria-pressed=true]{color:var(--gold)}
.game .option:first-of-type{margin-top:16px}
</style>
