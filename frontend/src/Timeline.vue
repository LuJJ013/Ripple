<script setup lang="ts">
import {computed, onMounted, onUnmounted, ref} from 'vue'
import {duration,maxYears,newJourney,writeSave,type Save} from './archive'

import CharacterLog from './CharacterLog.vue'
import {isLifeEvent,type MonthEvent} from './life'

const props=defineProps<{save:Save}>()
const emit=defineEmits<{update:[data:Save], edit:[], erase:[]}>()
const events=ref<MonthEvent[]>([])
const lifeEvents=computed(()=>events.value.filter(isLifeEvent))
const current=computed(()=>events.value.at(-1))
const run=computed(()=>props.save.journey)
const month=computed(()=>run.value?.through ?? 0)
const years=ref(duration(run.value))
const horizon=computed(()=>years.value*12)
const choices=Array.from({length:maxYears},(_,i)=>i+1)
const yearEnd=computed(()=>Math.min(horizon.value,(Math.floor(month.value/12)+1)*12))
const age=computed(()=>props.save.origin.age ? Number(props.save.origin.age)+Math.floor(month.value/12) : null)
const playing=ref(false), pending=ref(false), error=ref('')
const done=computed(()=>month.value>=horizon.value)
let timer:number|undefined
let controller:AbortController|undefined

function pause(){
  playing.value=false
  window.clearTimeout(timer)
  controller?.abort()
}
async function load(through:number){
  if(pending.value) return
  const previous=props.save
  const journey=previous.journey ? {...previous.journey} : newJourney(previous.date)
  if(!journey.through) journey.version=3
  pending.value=true
  error.value=''
  controller=new AbortController()
  const signal=controller.signal
  try{
    const res=await fetch('/api/simulation/v'+journey.version+'/replay',{
      method:'POST',signal,headers:{'Content-Type':'application/json'},
      body:JSON.stringify({origin:previous.origin,start:journey.start,seed:journey.seed,years:years.value,through})
    })
    if(!res.ok) throw new Error('推演请求失败，请检查起点后重试。')
    const data=await res.json()
    if(signal.aborted) return
    if(journey.version===3 && !data.events?.every(isLifeEvent))
      throw new Error('人物状态不完整，已暂停。')
    if(data.horizon!==horizon.value || data.events?.length!==through || data.events.at(-1)?.month!==through)
      throw new Error('时间线不完整，已暂停。')
    if(through!==journey.through){
      const next={...previous,journey:{...journey,years:years.value,through}}
      writeSave(previous,next)
      emit('update',next)
    }
    events.value=data.events
    if(through>=data.horizon) playing.value=false
    if(playing.value) timer=window.setTimeout(step,5000)
  }catch(e){
    playing.value=false
    if(!signal.aborted) error.value=e instanceof TypeError
      ? '本机服务连接失败，进度已保留。' : (e as Error).message
  }finally{
    controller=undefined
    pending.value=false
  }
}

function changeDuration(event:EventTarget | null){
  const select=event as HTMLSelectElement
  const value=Number(select.value)
  const previous=props.save
  const journey=previous.journey ? {...previous.journey} : newJourney(previous.date)
  if(!journey.through) journey.version=3
  const next={...previous, journey:{...journey,years:value}}
  try{
    writeSave(previous,next)
    years.value=value
    emit('update',next)
    error.value=''
  }catch(e){
    select.value=String(years.value)
    error.value=(e as Error).message
  }
}
function step(){
  if(month.value && !current.value) return load(month.value)
  if(!done.value) return load(month.value+1)
}
function play(){
  if(playing.value) return pause()
  playing.value=true
  step()
}
function visibility(){
  if(document.hidden && playing.value) pause()
}
onMounted(()=>{
  if(month.value) load(month.value)
  document.addEventListener('visibilitychange',visibility)
})
onUnmounted(()=>{
  pause()
  document.removeEventListener('visibilitychange',visibility)
})
</script>

<template>
  <label class="duration">推演时长
    <select :value="years" @change="changeDuration($event.target)" :disabled="pending || playing">
      <option v-for="n in choices" :key="n" :value="n" :disabled="n*12<month">{{n}} 年</option>
    </select>
    <span>{{month}} / {{horizon}} 个月</span>
    <span v-if="age!==null">约 {{age}} 岁</span>
  </label>
  <CharacterLog v-if="lifeEvents.length" :events="lifeEvents" @pause="pause"/>
  <p v-if="month && run?.version!==3" class="note">这份旧档沿用原版规则。新起点会使用动态人物推演。</p>
  <div v-if="current && !lifeEvents.length" class="sheet story" aria-live="polite">
    <div><label>{{current.date}} · 第 {{current.month}} 个月</label>
      <p>{{current.text}}</p>
      <small v-if="current.causeMonth">接续第 {{current.causeMonth}} 个月的经历</small>
    </div>
  </div>
  <p class="note" v-if="done">已走过 {{years}} 年。可以回看往事{{years<maxYears?'，或延长推演时间继续观察':''}}。</p>
  <p class="note" v-else>本地规则模拟 · 每 5 秒推进一个月 · 共 {{horizon}} 个月</p>
  <p class="error" v-if="error" role="alert">{{error}}</p>
  <div class="actions">
    <button v-if="month && !current" class="primary" :disabled="pending" @click="step">{{pending?'正在恢复…':'恢复时间线'}}</button>
    <template v-else-if="!done">
      <button class="primary" :disabled="pending && !playing" @click="play">{{playing?'暂停':month?'继续推演':'开始推演'}}</button>
      <button :disabled="playing||pending" @click="step">推进一个月</button>
      <button :disabled="playing||pending" @click="load(yearEnd)">推进至第 {{yearEnd/12}} 年末</button>
    </template>
  </div>
  <details v-if="events.length>1" @toggle="($event.target as HTMLDetailsElement).open && pause()">
    <summary>回看前 {{events.length-1}} 个月</summary>
    <div class="sheet story">
      <div v-for="e in events.slice(0,-1)" :key="e.month">
        <label>{{e.date}} · 第 {{e.month}} 个月</label><p>{{e.text}}</p>
        <small v-if="isLifeEvent(e)">{{e.reason}}</small>
      </div>
    </div>
  </details>
  <div class="actions">
    <button :disabled="pending||playing" @click="emit('edit')">修改起点</button>
    <button :disabled="pending||playing" @click="emit('erase')">删除档案</button>
  </div>
</template>

<style scoped>
.duration{margin-top:18px;display:flex;align-items:center;gap:12px;flex-wrap:wrap}
.duration span{color:var(--muted)}
select{font:inherit;padding:5px 10px;border:1px solid var(--line);border-radius:8px;background:#232b45;color:inherit}
details{margin-top:24px}
summary{cursor:pointer}
small{color:var(--muted)}
</style>
