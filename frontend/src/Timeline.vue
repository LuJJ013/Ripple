<script setup lang="ts">
import {computed, onMounted, onUnmounted, ref} from 'vue'
import {newJourney,writeSave,type Save} from './archive'

type Event = {
  month:number; date:string; text:string; action:string; causeMonth:number
  after:{energy:number;progress:number;waitingForReply:boolean}
}
const props=defineProps<{save:Save}>()
const emit=defineEmits<{update:[data:Save], edit:[], erase:[]}>()
const events=ref<Event[]>([])
const current=computed(()=>events.value.at(-1))
const run=computed(()=>props.save.journey)
const month=computed(()=>run.value?.through ?? 0)
const horizon=ref(12), playing=ref(false), pending=ref(false), error=ref('')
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
  const journey=previous.journey ?? newJourney(previous.date)
  pending.value=true
  error.value=''
  controller=new AbortController()
  const signal=controller.signal
  try{
    const res=await fetch('/api/simulation/v'+journey.version+'/replay',{
      method:'POST',signal,headers:{'Content-Type':'application/json'},
      body:JSON.stringify({origin:previous.origin,start:journey.start,seed:journey.seed,through})
    })
    if(!res.ok) throw new Error('推演请求失败，请检查起点后重试。')
    const data=await res.json()
    if(signal.aborted) return
    if(data.events?.length!==through || data.events.at(-1)?.month!==through)
      throw new Error('时间线不完整，已暂停。')
    if(through!==journey.through){
      const next={...previous,journey:{...journey,through}}
      writeSave(previous,next)
      emit('update',next)
    }
    events.value=data.events
    horizon.value=data.horizon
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
  <div v-if="current" class="sheet story" aria-live="polite">
    <div><label>{{current.date}} · 第 {{current.month}} 个月</label>
      <p>{{current.text}}</p>
      <small v-if="current.causeMonth">接续第 {{current.causeMonth}} 个月的经历</small>
    </div>
  </div>
  <p class="note" v-if="done">这一年的推演到此为止，可以回看每个月发生的事。</p>
  <p class="note" v-else>本地规则模拟 · 每 5 秒推进一个月 · 共 {{horizon}} 个月</p>
  <p class="error" v-if="error" role="alert">{{error}}</p>
  <div class="actions">
    <button v-if="month && !current" class="primary" :disabled="pending" @click="step">{{pending?'正在恢复…':'恢复时间线'}}</button>
    <template v-else-if="!done">
      <button class="primary" :disabled="pending && !playing" @click="play">{{playing?'暂停':month?'继续推演':'开始推演'}}</button>
      <button :disabled="playing||pending" @click="step">推进一个月</button>
    </template>
  </div>
  <details v-if="events.length>1" @toggle="($event.target as HTMLDetailsElement).open && pause()">
    <summary>回看前 {{events.length-1}} 个月</summary>
    <div class="sheet story">
      <div v-for="e in events.slice(0,-1)" :key="e.month">
        <label>{{e.date}} · 第 {{e.month}} 个月</label><p>{{e.text}}</p>
      </div>
    </div>
  </details>
  <div class="actions">
    <button :disabled="pending||playing" @click="emit('edit')">修改起点</button>
    <button :disabled="pending||playing" @click="emit('erase')">删除档案</button>
  </div>
</template>

<style scoped>
details{margin-top:24px}
summary{cursor:pointer}
small{color:var(--muted)}
</style>
