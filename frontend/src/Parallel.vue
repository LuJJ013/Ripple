<script setup lang="ts">
import {computed,ref,watch} from 'vue'
import {chosen,restorePath,message,type Path,type Moment} from './path'
import type {Save} from './archive'
import {firstDifference} from './branches'
import MonthMap from './MonthMap.vue'
import MonthScene from './MonthScene.vue'

const props=defineProps<{path:Path;save:Save;events:Moment[];busy:boolean}>()
const emit=defineEmits<{activate:[p:Path];rename:[name:string];drop:[p:Path];fork:[]}>()
const name=ref(props.path.name)
const others=computed(()=>props.save.others ?? [])
const id=ref(others.value[0]?.id)
const other=computed(()=>others.value.find(p=>p.id===id.value))
const events=ref<Moment[]>([])
const error=ref('')
const index=ref(1)
const end=computed(()=>Math.min(events.value.length,props.events.length))
const difference=computed(()=>firstDifference(props.events,events.value))
const turningPoint=computed(()=>{
  for(let i=0;i<end.value;i++){
    const a=props.events[i],b=events.value[i]
    if(a.after.completed!==b.after.completed || a.after.setbacks!==b.after.setbacks)
      return {month:i+1,detail:a.title+' / '+b.title}
  }
  return null
})
const pair=computed(()=>[props.events[index.value-1],events.value[index.value-1]])
const metrics=[['completed','完成阶段'],['hoursSpent','投入小时'],['restMonths','停顿月份'],['setbacks','受阻次数'],
  ['costs','额外开支'],['meetings','协作次数'],['energy','剩余精力'],['preparation','当前准备度']] as const
const resources=[['totalSpare','空闲小时'],['totalFamily','陪伴小时'],['highStressMonths','高压月份'],['balance','月末余额（元）']] as const
const config=(p:Path)=>p.fork?'从「'+p.fork.parent+'」第 '+p.fork.month+' 个月分出，'+p.fork.reason:'从最初的起点出发'
watch(others,list=>{if(!other.value) id.value=list[0]?.id})
watch(other,async(p,_,cleanup)=>{
  events.value=[]
  error.value=''
  if(!p) return
  const controller=new AbortController()
  cleanup(()=>controller.abort())
  try{
    const data=await restorePath(props.save.origin,p,controller.signal)
    if(controller.signal.aborted) return
    events.value=data.events
    index.value=end.value
  }catch(e){if(!controller.signal.aborted) error.value=message(e)}
},{immediate:true})
</script>

<template>
  <div class="stage-grid parallel">
    <div class="sheet">
      <span class="eyebrow">正在查看 · 第 {{path.through}} 个月</span>
      <form class="rename" @submit.prevent="emit('rename',name.trim())">
        <input aria-label="当前时间线名称" maxlength="40" v-model="name"/>
        <button class="link" :disabled="busy||!name.trim()||name.trim()===path.name">保存名称</button>
      </form>
      <small>{{config(path)}}</small>
    </div>
    <div class="sheet" v-if="other">
      <span class="eyebrow">对照 · 第 {{other.through}} 个月{{other.awaiting?' / 等待选择':''}}</span>
      <select v-model="id" aria-label="对照时间线" :disabled="busy">
        <option v-for="o in others" :key="o.id" :value="o.id">{{o.name}}</option>
      </select>
      <small>{{config(other)}}</small>
      <div class="actions">
        <button class="link" :disabled="busy" @click="emit('activate',other)">切换到这条路 →</button>
        <button :disabled="busy" @click="emit('drop',other)">删除这条分支</button>
      </div>
    </div>
    <div v-else class="sheet">
      <h3>还只有一条时间线</h3>
      <p>从做过的决定中选择一次改选，原路就会保留在这里。</p>
      <button class="link" @click="emit('fork')">如果当时 →</button>
    </div>
  </div>
  <p v-if="error" role="alert" class="error">{{error}}</p>
  <div v-else-if="other && end" class="comparison">
    <h2>同一个月，两段经历</h2>
    <button v-if="difference" class="link" @click="index=difference">查看最早的差异 · 第 {{difference}} 个月 →</button>
    <p v-else>两条路在共同走过的月份里还没有出现差异。</p>
    <button v-if="turningPoint" class="link" @click="index=turningPoint.month">
      阶段结果首次不同 · 第 {{turningPoint.month}} 个月 · {{turningPoint.detail}} →
    </button>
    <MonthMap :rows="[{name:path.name,events:props.events},{name:other.name,events}]" :month="index" @select="index=$event"/>
    <div class="spread">
      <label>第 {{index}} 个月 · {{pair[0].date}}</label>
      <button v-if="index!==end" class="link" @click="index=end">回到共同进度</button>
    </div>
    <input aria-label="对比月份" type="range" v-model.number="index" min="1" :max="end" />
    <small>只对比双方都走过的 {{end}} 个月。拖动滑块查看同月的行动和累计结果。</small>
    <div class="side-by-side">
      <article v-for="(e,i) in pair" :key="i" class="sheet">
        <span class="eyebrow">{{i?other.name:path.name}}</span>
        <MonthScene mode="compare" :origin="save.origin" :path="i?other:path"
          :events="i?events:props.events" :month="index"/>
        <h3>{{chosen(e)}}</h3>
        <p v-if="e.after.direction && e.after.direction!==chosen(e)">方向 · {{e.after.direction}}</p>
        <p v-if="e.after.life" class="phase">{{e.after.life.phase}} · 压力 {{e.after.life.stress}}</p>
        <small>{{e.context}}{{e.decision?(e.automatic?' · 人物决定':' · 我的选择'):''}}</small>
        <p>{{e.text}}</p>
        <small>{{e.reason}}</small>
      </article>
    </div>
    <div v-for="[key,title] in metrics" :key="key" class="numbers">
      <strong>{{pair[0].after[key]}}</strong><span>{{title}}</span><strong>{{pair[1].after[key]}}</strong>
    </div>
    <template v-if="pair[0].after.life && pair[1].after.life">
      <template v-for="[key,title] in resources" :key="key">
        <div v-if="pair.every(e=>e.after.life![key]!=null) && (key!=='totalFamily'||path.life?.family)" class="numbers">
          <strong>{{pair[0].after.life[key]!.toLocaleString('zh-CN')}}</strong><span>{{title}}</span>
          <strong>{{pair[1].after.life[key]!.toLocaleString('zh-CN')}}</strong>
        </div>
      </template>
    </template>
    <p class="note">时间、精力与生活留白各有取舍。后续遇到的选择可能随状态变化，两条经历的差别不全来自第一次改选。</p>
    <slot :other="other" :events="events" :index="index"/>
  </div>
  <p v-else-if="other" role="status">正在重放另一条时间线…</p>
</template>

<style scoped>
.parallel{margin:16px 0;align-items:stretch}
.rename{display:flex;gap:14px;margin:12px 0}
.rename input{border-bottom:1px solid var(--line);padding:8px 0;min-width:0}
.rename input:focus{border-color:var(--gold)}
.rename button{flex:none}
.parallel select{display:block;margin:12px 0;max-width:100%}
.parallel .actions{margin-bottom:0}
.comparison{margin-top:24px}
.comparison .spread{height:46px}
.comparison input[type=range]{appearance:auto;accent-color:var(--gold);margin:6px 0 12px;cursor:pointer}
.side-by-side{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:18px;margin:20px 0}
.numbers{display:grid;grid-template-columns:1fr auto 1fr;text-align:center;padding:8px 0;border-bottom:1px solid var(--line);color:var(--muted)}
.numbers strong{color:#f6f4ef;overflow-wrap:anywhere}.comparison .phase{color:var(--gold)}
@media(max-width:600px){
 .side-by-side{gap:8px}
 .side-by-side .sheet{padding:12px;font-size:14px}
 .side-by-side h3{font-size:16px}
}
</style>
