<script setup lang="ts">
import {computed,ref,watch} from 'vue'
import {ArrowRight,Check,ChevronDown} from '@lucide/vue'
import {chosen,maxPaths,type Moment,type Path} from './path'
import type {Alternative} from './branches'

const props=defineProps<{path:Path;events:Moment[];busy:boolean;full:boolean;month?:number;focus:string;preview?:boolean}>()
const emit=defineEmits<{fork:[choice:Alternative];manage:[]}>()
const points=computed(()=>props.events.filter(e=>e.decision))
const month=ref(props.month ?? points.value[0]?.month ?? 0)
const point=computed(()=>points.value.find(e=>e.month===month.value))
const options=computed(()=>point.value?.decision?.options.filter(o=>o.id!==point.value?.selected) ?? [])
const selection=ref<string>()
const answer=computed(()=>options.value.length===1 ? options.value[0].id : selection.value)
const compareFirst=computed(()=>props.preview && props.path.through===12 && month.value<12)
const more=ref(false)
watch(month,()=>{
  selection.value=undefined
  more.value=false
})
function branch(mode:'manual'|'matched'){
  if(point.value && answer.value && !props.busy && !props.full)
    emit('fork',{point:point.value,answer:answer.value,mode})
}
</script>

<template>
  <div v-if="!point" class="sheet">
    <h3>第一次选择还没发生</h3>
    <p>回到推演，做完一次决定，就能从这里走另一条路。</p>
  </div>
  <template v-else>
    <div class="reconsider">
      <div class="kicker">{{focus}}</div>
      <div class="when">
        <span v-if="points.length===1">第 {{month}} 个月</span>
        <label v-else>回到
          <select v-model.number="month" aria-label="回到哪次选择" :disabled="busy">
            <option v-for="e in points" :value="e.month" :key="e.month">第 {{e.month}} 个月 · {{e.automatic?'人物决定':'我的选择'}}</option>
          </select>
        </label>
      </div>
      <h1>{{preview && month===2?'这一年，你想从哪里开始？':point.decision!.prompt}}</h1>
      <details :key="month" class="past">
        <summary>{{point.automatic?'当时人物选了':'当时你选了'}}「{{chosen(point)}}」<ChevronDown/></summary>
        <p>{{point.date}} · {{point.context}}</p>
        <p>{{point.reason}}</p>
        <p v-if="events[month]?.causeMonth===month">下一个月 · {{events[month].text}}</p>
      </details>
      <p v-if="full" role="status">已存满 {{maxPaths}} 条路。先腾出一个位置，才能保存新故事。</p>
      <button v-if="full" class="primary" @click="emit('manage')">整理时间线 <ArrowRight/></button>
      <p class="invitation">{{options.length===1?'这次，试试另一条路。':'这次，你想试试哪一种？'}}<span v-if="!full">原来的故事会保留。</span></p>
      <div v-if="options.length===1" class="only-route">
        {{options[0].label}}<small>{{options[0].tradeoff}}</small>
      </div>
      <div v-else class="alternatives" role="group" aria-label="换一个选择">
        <button v-for="o in options" :key="o.id" :aria-pressed="answer===o.id" class="option"
          @click="selection=o.id" :disabled="busy">
          <span>{{o.label}}<small>{{o.tradeoff}}</small></span>
          <i><Check v-if="answer===o.id"/></i>
        </button>
      </div>
      <button v-if="!full" class="primary" :disabled="busy||!answer" @click="branch(compareFirst?'matched':'manual')">
        {{compareFirst?'看看另一条路的一年':'沿这条路继续'}}<ArrowRight/>
      </button>
      <button v-if="answer && month<path.years*12" class="more" :aria-expanded="more"
        @click="more=!more">更多玩法 <ChevronDown/></button>
    </div>
    <div v-if="more && answer" class="other-ways">
      <template v-if="!full && path.through>month">
        <p>{{compareFirst?'想自己走下去？可以从这个月重新做决定。':'沿用原来的时间安排和外部际遇，让人物自动走到同一个月，再把两条路放在一起看。'}}</p>
        <button class="link" @click="branch(compareFirst?'manual':'matched')" :disabled="busy">
          {{compareFirst?'沿这条路继续':'对照到第 '+path.through+' 个月'}} <ArrowRight/>
        </button>
      </template>
      <slot :point="point" :answer="answer"/>
    </div>
  </template>
</template>

<style scoped>
.reconsider,.other-ways{max-width:650px}
.reconsider .kicker{letter-spacing:1px;font-size:14px;font-weight:400;color:var(--muted)}
.reconsider .kicker:before{flex:none}
.when{margin:18px 0 12px;color:var(--gold)}
.when select{max-width:85%;padding:6px 10px;background:#201f1990}
.reconsider h1{font-size:clamp(24px,3vw,34px);text-wrap:pretty}
.past{color:var(--muted);margin-top:8px;font-size:14px}
.past summary,.more{display:flex;align-items:center;gap:6px;color:inherit;list-style:none}
.past summary::-webkit-details-marker{display:none}
.past p{margin:4px 0}
.past svg,.more svg{flex:none;width:15px}
.past[open] svg,.more[aria-expanded=true] svg{transform:rotate(180deg)}
.invitation{margin:28px 0 12px;font-size:17px}
.invitation span{font-size:14px;color:var(--muted)}
.alternatives{display:grid;gap:10px}
.reconsider .alternatives .option,.only-route{border:1px solid var(--line);border-radius:14px;padding:14px 18px;background:#282821bf;font-size:17px}
.reconsider .alternatives .option{align-items:center;justify-content:space-between}
.reconsider .option span:first-child{font:inherit;color:inherit;flex:1}
.reconsider .option i{display:grid;place-items:center;width:22px;height:22px;border:1px solid #dad4bd90;border-radius:50%}
.reconsider .option[aria-pressed=true],.reconsider .option:hover{color:var(--gold);border-color:var(--gold);background:#453d2cef}
.option[aria-pressed=true] i{background:var(--gold);color:#231f17}
.reconsider .primary{margin:22px 0 6px}
.reconsider .more{padding:10px 0;font-size:14px;color:var(--muted)}
.other-ways{border-top:1px solid var(--line);color:var(--muted);font-size:14px}
.other-ways:has(.outlook){max-width:none}
.other-ways p{margin:16px 0 2px}
@media(max-width:600px){
 .reconsider .primary{width:100%;justify-content:center}
 .reconsider .more{margin-inline:auto}
 .invitation span{display:block;margin-top:4px}
 .reconsider .alternatives .option,.only-route{font-size:16px;padding:12px 14px}
}
</style>
