<script setup lang="ts">
import {computed,ref,watch} from 'vue'
import {chosen,type Moment} from './path'
import {ChevronLeft,ChevronRight} from '@lucide/vue'

const props=defineProps<{rows:{name:string;events:Moment[]}[];month:number}>()
const emit=defineEmits<{select:[month:number]}>()
const length=computed(()=>Math.min(...props.rows.map(r=>r.events.length)))
const yearOf=(month:number)=>Math.floor((month-1)/12)+1
const year=ref(yearOf(props.month))
watch(()=>[props.month,length.value],()=>year.value=yearOf(props.month))
const count=computed(()=>Math.ceil(length.value/12))
const start=computed(()=>(year.value-1)*12)
const slots=computed(()=>Array.from({length:Math.min(12,length.value-start.value)},(_,i)=>i+start.value))
const kind=(e:Moment)=>e.decision?'choice':e.action==='SUCCESS'?'passed':e.action==='SETBACK'?'blocked':
  e.action==='REVIEW'?'review':e.action==='INTERRUPTED'||e.action==='REST'?'rest':'ordinary'
const label=(e:Moment)=>'第 '+e.month+' 个月 · '+chosen(e)
</script>

<template>
  <div class="month-map">
    <div class="spread">
      <span>第 {{year}} 年 · 点击月份回看</span>
      <div class="pager" v-if="count>1">
        <button aria-label="时间图上一年" :disabled="year<=1" @click="year--"><ChevronLeft/></button>
        <span>{{year}} / {{count}}</span>
        <button aria-label="时间图下一年" :disabled="year>=count" @click="year++"><ChevronRight/></button>
      </div>
    </div>
    <div v-for="row in rows" :key="row.name">
      <div class="row-name" v-if="rows.length>1">{{row.name}}</div>
      <div class="months" role="group" :aria-label="row.name+'的月份'">
        <button v-for="idx in slots" :key="idx" :class="kind(row.events[idx])"
          :aria-label="label(row.events[idx])" :title="label(row.events[idx])"
          :aria-current="idx+1===month?'date':undefined" @click="emit('select',idx+1)">
          <span>{{idx+1}}</span><i></i>
        </button>
      </div>
    </div>
    <div class="legend">
      <span class="choice"><i></i>决定</span><span class="passed"><i></i>完成</span>
      <span class="blocked"><i></i>受阻</span><span class="rest"><i></i>停顿</span>
      <span class="review"><i></i>年末</span>
    </div>
  </div>
</template>

<style scoped>
.month-map{margin:14px 0;padding:14px 0;border-block:1px solid var(--line);font-size:13px;color:var(--muted)}
.month-map .pager{gap:8px}
.month-map .spread{flex-wrap:wrap;margin-bottom:8px}
.months{display:grid;grid-template-columns:repeat(12,minmax(0,1fr));position:relative}
.months button{display:flex;flex-direction:column;gap:4px;align-items:center;justify-content:center;position:relative;padding:6px 0 11px;height:51px;color:#d8dcea;font-size:12px;border-radius:6px}
.months button:before{content:"";position:absolute;bottom:14px;left:0;right:0;height:1px;background:#565e77}
.months button:first-child:before{left:50%}
.months button:last-child:before{right:50%}
.months button[aria-current],.months button:hover{background:#ffd39e1f;color:var(--gold)}
.months button[aria-current]{outline:1px solid #ffd39eaa}
.row-name{color:#e9eafa;margin:8px 0}
i{position:relative;display:inline-block;width:8px;height:8px;background:#7c87a8;border-radius:50%;flex:none}
.choice i{background:var(--gold);border-radius:2px;transform:rotate(45deg)}
.passed i{background:#90dbc7;width:10px;height:10px}
.blocked i{background:#ff998c;clip-path:polygon(50% 0,100% 100%,0 100%);border-radius:0;width:11px;height:11px}
.rest i{background:#262f4d;border:1px solid #bbc5e0}
.review i{border-radius:0;background:#a79cf7;width:3px;height:12px}
.legend,.legend span{display:flex;align-items:center;gap:6px}
.legend{flex-wrap:wrap;gap:14px;font-size:12px;margin-top:10px}
@media(max-width:440px){.legend{gap:9px}.months button{font-size:11px}}
</style>
