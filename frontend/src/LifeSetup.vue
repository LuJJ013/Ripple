<script setup lang="ts">
import {computed} from 'vue'
import {validLife,type Directions,type LifeConfig} from './path'
import Benchmarks from './Benchmarks.vue'

const props=defineProps<{weekly:number;directions?:Directions}>()
const config=defineModel<LifeConfig>({required:true})
const hours=[['commute','每周通勤'],['reserveHours','每周留给自己']] as const
const amounts=[['savings','起始存款'],['income','每月收入'],['expenses','每月生活费']] as const
type NumberKey=Exclude<keyof LifeConfig,'a'|'b'|'family'>
function setNumber(field:NumberKey,event:Event){
  const input=event.target as HTMLInputElement
  config.value={...config.value,[field]:input.value===''?undefined:input.valueAsNumber}
}
const available=computed(()=>props.weekly-(config.value.commute ?? 0)-(config.value.reserveHours ?? 0)-(config.value.family?1:0))
const money=computed(()=>{
  const {savings,income,expenses}=config.value
  return savings!==undefined && income!==undefined && expenses!==undefined ? income-expenses : undefined
})
const details=computed(()=>{
  const c=config.value
  const notes=[]
  if(c.commute || c.reserveHours || c.family) notes.push('每周可用 '+Math.max(0,available.value)+' 小时')
  if(money.value!==undefined) notes.push('已开启收支试算')
  else if(amounts.some(([k])=>c[k]!==undefined) || c.extraA || (props.directions && c.extraB)) notes.push('收支未填全')
  return notes.join(' · ')
})
function signed(n:number){return (n>0?'+':'')+n.toLocaleString('zh-CN')+' 元'}
</script>

<template>
  <details class="life-setup">
    <summary>生活条件 · 可选<small>{{details || '通勤、留给自己的时间、陪伴与收支'}}</small></summary>
    <p>每周的 {{weekly}} 小时怎么分？</p>
    <small>按通勤、陪伴、个人时间的顺序预留，剩下的才能用来行动。已经扣过的时间可以留空。</small>
    <div class="inputs">
      <label v-for="[key,label] in hours" :key="key">{{label}}
        <input type="number" min="0" max="40" step="1" inputmode="numeric" :aria-label="label" placeholder="小时"
          :value="config[key]" @input="setNumber(key,$event)">
      </label>
    </div>
    <label><input type="checkbox" v-model="config.family">每周预留 1 小时陪伴时间</label>
    <small>只记录预留的时间，不推断你和谁在一起。</small>
    <small v-if="available>0" class="estimate">每周还可用 {{available}} 小时，具体投入看当月际遇和选择。</small>
    <small v-else class="error">每周时间已用完{{available<0?'，还缺 '+(-available)+' 小时':''}}。计划将暂停，直到你增加可用时间。</small>
    <p>试算每月收支</p>
    <small>金额以元为单位，可以填假设值。填齐存款、收入和生活费才会计算余额。未填的额外开支按 0 元算。</small>
    <div class="inputs">
      <label v-for="[key,label] in amounts" :key="key">{{label}}
        <input type="number" min="0" max="10000000" step="1" inputmode="numeric" :aria-label="label" placeholder="元"
          :value="config[key]" @input="setNumber(key,$event)">
      </label>
      <label>{{directions?'A 每月额外开支':'每月额外开支'}}
        <input type="number" min="0" max="10000000" step="1" inputmode="numeric" placeholder="元"
          :value="config.extraA" @input="setNumber('extraA',$event)">
      </label>
      <label v-if="directions">B 每月额外开支
        <input type="number" min="0" max="10000000" step="1" inputmode="numeric" placeholder="元"
          :value="config.extraB" @input="setNumber('extraB',$event)">
      </label>
    </div>
    <small class="estimate" v-if="money!==undefined">
      <template v-if="directions">选定方向后，每月结余 A {{signed(money-(config.extraA ?? 0))}}，B {{signed(money-(config.extraB ?? 0))}}。</template>
      <template v-else>每月结余 {{signed(money-(config.extraA ?? 0))}}。</template>
      余额低于 0 时模拟压力会增加。
    </small>
    <small v-else>尚未启用余额试算。可以填 0 表示没有收入、存款或生活费。</small>
    <Benchmarks :config="config" @apply="config.expenses=$event"/>
    <small>开始后，这些假设会留在当前档案和导出的备份中。</small>
  </details>
  <small v-if="!validLife(config)" class="error" role="alert">请输入整数，时间为 0 至 40 小时，金额为 0 至 1000 万元。</small>
  <small v-else-if="available<=0" class="error" role="status">请留意，当前的生活条件没有为计划留出时间。</small>
</template>

<style scoped>
.life-setup{margin-top:16px;padding-block:8px;border-block:1px solid var(--line)}
.game .life-setup>summary{color:var(--gold)}
.life-setup>summary small{padding-left:18px}
.life-setup>p{margin:16px 0 5px}
.life-setup>.inputs{display:grid;grid-template-columns:repeat(auto-fit,minmax(min(137px,100%),1fr));gap:8px 12px;margin:12px 0}
.game .life-setup>.inputs label{min-width:0;display:block;margin:0;font-size:13px;color:var(--muted)}
.game .life-setup>label{margin:12px 0 4px}
.game .life-setup input[type=number]{font-size:15px;background:var(--input);border-radius:6px;padding:8px;margin-top:3px}
.life-setup input:focus-visible{outline:1px solid var(--gold)}
.game small.error,.game .estimate{margin:8px 0}
.game small.error{color:#ffb9a7}
.game .estimate{color:#99d5cf}
</style>
