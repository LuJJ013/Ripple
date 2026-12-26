<script setup lang="ts">
import {computed, ref, watch} from 'vue'
import type {LifeEvent} from './life'

const props=defineProps<{events:LifeEvent[]}>()
const emit=defineEmits<{pause:[]}>()
const viewed=ref<number>()
const current=computed(()=>props.events.at(-1)!)
const item=computed(()=>props.events[(viewed.value ?? current.value.month)-1])
const state=computed(()=>item.value.after)
const previous=computed(()=>props.events[item.value.month-2]?.after)
const priorities={GROWTH:'尝试与成长',STABILITY:'先站稳脚跟',CONNECTION:'留时间给关系'}
const metrics=[
  ['energy','精力'],['budget','模拟预算'],['skill','熟练度'],['initiative','尝试意愿'],
  ['openness','交流意愿'],['trust','同伴信任'],['milestones','完成挑战'],['familyTime','陪伴家人']
] as const
const changes=computed(()=>metrics.flatMap(([key,name])=>{
  const before=previous.value?.[key]
  if(before===undefined || before===state.value[key]) return []
  return [name+' '+before+' → '+state.value[key]]
}))
function inspect(month:number){
  emit('pause')
  viewed.value=month
}
watch(()=>current.value.month,()=>viewed.value=undefined)
</script>

<template>
  <div class="sheet story" aria-live="polite">
    <div>
      <label>{{item.date}} · 第 {{item.month}} 个月 · {{item.title}}</label>
      <p>{{item.text}}</p>
      <p class="why">{{item.reason}}</p>
      <button v-if="item.causeMonth" class="link" @click="inspect(item.causeMonth)">
        查看第 {{item.causeMonth}} 个月 · {{events[item.causeMonth-1].title}} ←
      </button>
      <button v-if="item.month!==current.month" class="link" @click="viewed=undefined">回到当前月份 →</button>
    </div>
    <div v-if="changes.length" class="changes">{{changes.join('　')}}</div>
  </div>
  <details @toggle="($event.target as HTMLDetailsElement).open && emit('pause')">
    <summary>第 {{item.month}} 个月的人物状态与记忆</summary>
    <p>当前目标 · {{state.goal}}</p>
    <p>目前更在意 · {{priorities[state.priority]}}</p>
    <dl>
      <template v-for="[key,name] in metrics" :key="key">
        <template v-if="(key!=='familyTime' || state.familyTime) && (key!=='trust' || state.trust)">
          <dt>{{name}}</dt><dd>{{state[key]}}</dd>
        </template>
      </template>
    </dl>
    <small>这些是游戏中的模拟值。预算单位为点，数值不代表真实收入或人格测评。</small>
    <div class="memories">
      <button v-for="m in [...state.memories].reverse()" :key="m.month" @click="inspect(m.month)">
        第 {{m.month}} 个月 · {{m.title}}
      </button>
    </div>
  </details>
</template>

<style scoped>
details{margin-top:18px;overflow-wrap:anywhere}
summary{cursor:pointer}
.why,.changes,small{font-size:14px;color:var(--muted)}
.story .why{margin-top:12px}
dl{display:grid;grid-template-columns:1fr auto 1fr auto;gap:6px 18px}
dd{margin:0;color:var(--gold)}
.link{color:var(--gold);font-size:14px;text-align:left}
.memories{max-height:210px;overflow:auto;margin:10px 0}
</style>
