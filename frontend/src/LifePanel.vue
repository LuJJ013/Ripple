<script setup lang="ts">
import {computed,ref} from 'vue'
import type {LifeConfig,LifeDetail,Moment} from './path'

const props=defineProps<{events:Moment[];month:number;config:LifeConfig}>()
const emit=defineEmits<{inspect:[month:number]}>()
const current=computed(()=>props.events[props.month-1].after)
const life=computed(()=>current.value.life!)
const year=computed(()=>Math.floor((props.month-1)/12))
const row=computed(()=>props.events.slice(year.value*12,year.value*12+12))
const metrics=[['stress','压力'],['usedHours','投入'],['spareHours','空闲']] as const
const metric=ref<typeof metrics[number][0]>('stress')
const total=computed(()=>life.value.commuteHours+life.value.familyHours+life.value.spareHours+life.value.usedHours)
const time=computed(()=>[
  {label:'投入',value:life.value.usedHours,key:'used'},
  {label:'通勤',value:life.value.commuteHours,key:'commute'},
  {label:'陪伴',value:life.value.familyHours,key:'family'},
  {label:'空闲',value:life.value.spareHours,key:'spare'}
].filter(item=>item.value || item.key==='used' || item.key==='spare' || (item.key==='family' && props.config.family)))
const peak=computed(()=>metric.value==='stress'?100:Math.max(1,...row.value.map(e=>e.after.life![metric.value])))
function describe(m:number,detail:LifeDetail){
  return '查看第 '+m+' 个月 · '+metrics.find(([key])=>metric.value===key)![1]+' '+detail[metric.value]+(metric.value==='stress'?'':' 小时')
}
const previousBalance=computed(()=>props.month===1 ? props.config.savings : props.events[props.month-2].after.life?.balance)
const change=computed(()=>{
  if(life.value.balance==null || previousBalance.value==null) return ''
  const delta=life.value.balance-previousBalance.value
  return (delta>0?'+':'')+delta.toLocaleString('zh-CN')+' 元'
})
</script>

<template>
  <article class="life-panel" aria-label="当月生活状态">
    <div class="spread">
      <b>第 {{month}} 个月 · {{life.phase}}</b>
      <span v-if="life.scene">熟练度 {{life.skill}} / 100</span>
    </div>
    <div class="time" aria-hidden="true">
      <i v-for="t in time" :key="t.key" :class="t.key" :style="{flexGrow:t.value}"></i>
    </div>
    <div class="legend">
      <span v-for="t in time" :key="t.key"><i :class="t.key"></i>{{t.label}} {{t.value}} 小时</span>
    </div>
    <small v-if="life.shortage" class="warn">本月比预留的安排少 {{life.shortage}} 小时，可以调整每周时间。</small>
    <p v-if="life.balance!=null" :class="{warn:life.balance<0}">月末余额 {{life.balance.toLocaleString('zh-CN')}} 元 · 本月 {{change}}</p>
    <div class="spread trend">
      <span>第 {{year+1}} 年 · {{metric==='stress'?life.stress+' / 100':life[metric]+' 小时'}}</span>
      <div role="group" aria-label="趋势指标" class="measure">
        <button v-for="[key,label] in metrics" :key="key" :aria-pressed="metric===key" @click="metric=key">{{label}}</button>
      </div>
    </div>
    <div class="bars" role="group" aria-label="按月查看生活状态">
      <button v-for="e in row" :key="e.month" :aria-current="month===e.month?'date':undefined"
        :title="describe(e.month,e.after.life!)" :aria-label="describe(e.month,e.after.life!)" @click="emit('inspect',e.month)">
        <span><i :class="{hot:metric==='stress' && e.after.life!.stress>=60}" :style="{height:e.after.life![metric]/peak*100+'%'}"></i></span>
        {{e.month}}
      </button>
    </div>
    <small>点月份回看。{{metric==='stress'?'压力达到 60 会影响准备与检验，至今共 '+life.highStressMonths+' 个月。':'当月合计 '+total+' 小时，按每周 '+current.weeklyHours+' 小时和 '+total/current.weeklyHours+' 个可用周计算。'}}</small>
    <div class="memory" v-if="life.memory">
      <b>这条路留下的经验</b>
      <p>{{life.memory}}</p>
      <button v-if="life.memoryMonth && life.memoryMonth!==month" class="link" @click="emit('inspect',life.memoryMonth)">看那次经历 ←</button>
    </div>
  </article>
</template>

<style scoped>
.life-panel{padding:16px 18px;border-radius:15px;border:1px solid var(--line);background:#19243bc9;color:var(--muted);font-size:13px;font-variant-numeric:tabular-nums;margin-bottom:14px}
.life-panel .spread,.legend,.legend span,.measure{display:flex;align-items:center;flex-wrap:wrap;gap:6px}
.life-panel b{font-size:14px;font-weight:500;color:#f4ecd9}
.time{display:flex;border-radius:6px;overflow:hidden;margin:12px 0 7px;height:6px}
.legend{gap:2px 12px}
.legend i{width:7px;height:7px;border-radius:2px}
.used{background:#f8d6ae}
.commute{background:#adabdb}
.family{background:#8bb9ef}
.spare{background:#8dd0c3}
.life-panel p{margin:8px 0 0}
.game .life-panel .warn{color:#ffb9a7}
.trend,.memory{margin-top:12px;padding-top:10px;border-top:1px solid var(--line)}
.measure{padding:2px;background:#10162baa;border-radius:10px;gap:1px}
.measure button{border-radius:8px;padding:3px 8px}
.measure [aria-pressed=true]{background:#3a425f;color:var(--gold)}
.bars{display:grid;grid-template-columns:repeat(12,minmax(0,1fr));margin:8px 0 6px}
.bars button{display:grid;justify-items:stretch;text-align:center;gap:4px;min-width:0;font-size:11px;padding:4px 0}
.bars span{height:36px;display:flex;align-items:end;justify-content:center}
.bars i{min-height:2px;width:55%;border-radius:3px 3px 0 0;background:#88c1b9}
.bars .hot{background:#eea08e}
.bars [aria-current]{border-radius:5px;background:#ffd39e20;color:var(--gold);outline:1px solid #ffd39e90}
.memory p{margin-top:4px}
@media(max-width:440px){.life-panel{padding:12px}.measure button{padding:5px 7px}}
</style>
