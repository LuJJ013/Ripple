<script setup lang="ts">
import {computed, onMounted, onUnmounted, ref, watch} from 'vue'
import {duration,maxYears,newJourney,writeSave,type Save,type Conditions} from './archive'

import CharacterLog from './CharacterLog.vue'
import Vault from './Vault.vue'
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
type Prompt = {month:number; kind:string; prompt:string; options:{id:string;label:string}[]}
const prompt=ref<Prompt>()
const interactive=computed(()=>!month.value || run.value?.version===3)
const profile=props.save.profile
const conditions=ref<Conditions>(run.value?.conditions ?? {
  weeklyHours:profile?.hours ?? 4,allowCosts:false,allowContacts:false,
  background:profile?.background,preference:profile?.preference
})
const setup=computed(()=>interactive.value && !run.value?.interactiveFrom)
const automatic=ref(run.value?.automatic ?? false)
const speeds=[1,2,5,10]
const speed=ref(2)
const delay=computed(()=>5000/speed.value)
const choiceBox=ref<HTMLElement>()
let timer:number|undefined
function schedule(){
  window.clearTimeout(timer)
  if(playing.value) timer=window.setTimeout(step,delay.value)
}
watch(speed,()=>{if(!pending.value) schedule()})
watch(prompt,point=>{
  if(point) choiceBox.value?.focus({preventScroll:false})
},{flush:'post'})
let controller:AbortController|undefined

function pause(){
  playing.value=false
  window.clearTimeout(timer)
  controller?.abort()
}
async function load(through:number,answer?:string){
  if(pending.value) return
  const previous=props.save
  const journey=previous.journey ? {...previous.journey} : newJourney(previous.date)
  if(!journey.through) journey.version=3
  pending.value=true
  error.value=''
  controller=new AbortController()
  const signal=controller.signal
  try{
    const request={origin:previous.origin,start:journey.start,seed:journey.seed,years:years.value,through}
    // 已经结算的旧月份仍用原规则，从下一月加入选择。
    const from=journey.interactiveFrom ?? journey.through+1
    const useChoices=journey.version===3 && through>=from
    if(useChoices && !journey.interactiveFrom) journey.conditions={...conditions.value}
    const answers={...journey.answers}
    if(answer && prompt.value) answers[prompt.value.month]=answer
    const payload=useChoices
      ? {journey:request,interactiveFrom:from,manual:!automatic.value,answers,conditions:journey.conditions}
      : request
    const res=await fetch('/api/simulation/v'+journey.version+(useChoices?'/play':'/replay'),{
      method:'POST',signal,headers:{'Content-Type':'application/json'},body:JSON.stringify(payload)
    })
    if(!res.ok) throw new Error('推演请求失败，请检查起点后重试。')
    const data=await res.json()
    if(signal.aborted) return
    if(journey.version===3 && !data.events?.every(isLifeEvent))
      throw new Error('人物状态不完整，已暂停。')
    const reached=data.pending ? data.pending.month-1 : through
    if(reached<journey.through || reached>through || data.horizon!==horizon.value ||
       data.events?.length!==reached || data.events.at(-1)?.month!==reached)
      throw new Error('时间线不完整，已暂停。')
    if(through!==journey.through || answer){
      if(useChoices){
        journey.interactiveFrom=from
        journey.answers=data.answers
        journey.awaiting=!!data.pending
        journey.automatic=automatic.value
      }
      const next={...previous,journey:{...journey,years:years.value,through:reached}}
      writeSave(previous,next)
      emit('update',next)
    }
    events.value=data.events
    prompt.value=data.pending ?? undefined
    if(reached>=data.horizon || prompt.value) playing.value=false
    schedule()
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
function resolve(id:string){
  if(prompt.value && !pending.value) load(prompt.value.month,id)
}
function step(){
  if(prompt.value) return
  if(month.value && !current.value) return load(month.value+(run.value?.awaiting?1:0))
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
  if(month.value) step()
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
  <div v-if="!done" class="duration">
    <label>播放速度
      <select v-model.number="speed" aria-label="播放速度">
        <option v-for="s in speeds" :value="s" :key="s">{{s}}×</option>
      </select>
    </label>
    <label v-if="interactive">关键选择
      <select v-model="automatic" :disabled="pending || !!prompt" aria-label="关键选择">
        <option :value="false">由我决定</option>
        <option :value="true">人物自动决定</option>
      </select>
    </label>
  </div>
  <fieldset v-if="setup && !done" :disabled="pending || playing">
    <legend>推演假设与限制</legend>
    <p>以下是情景假设，开始后固定。本版把每周 4 小时和允许额外开支设为接下大型挑战的条件。</p>
    <p v-if="profile?.hours">你确认的时间 · 每周 {{profile.hours}} 小时，可在「修改补充信息」调整。</p>
    <label v-else>假设每周可投入
      <select v-model.number="conditions.weeklyHours" aria-label="每周可投入">
        <option v-for="h in 40" :key="h" :value="h">{{h}} 小时</option>
      </select>
    </label>
    <label><input type="checkbox" v-model="conditions.allowCosts">允许额外开支（模拟预算）</label>
    <label><input type="checkbox" v-model="conditions.allowContacts">允许遇见新的虚构同伴</label>
  </fieldset>
  <p v-else-if="run?.conditions" class="note">
    {{profile?.hours?'你确认的时间':'模拟时间假设'}} · 每周 {{run.conditions.weeklyHours}} 小时 · {{run.conditions.allowCosts?'允许额外开支':'不额外花钱'}} ·
    {{run.conditions.allowContacts?'可能遇见虚构同伴':'不新增同伴'}}
  </p>
  <p v-if="interactive" class="note">以下是虚构的可能经历，不代表你的真实关系或未来结果。</p>
  <div v-if="prompt" ref="choiceBox" class="sheet decision" tabindex="-1" role="group" aria-label="等待选择">
    <label>第 {{prompt.month}} 个月 · 虚构情境 · 已暂停</label>
    <p>{{prompt.prompt}}</p>
    <button v-for="option in prompt.options" :key="option.id" :disabled="pending"
            @click="resolve(option.id)">{{option.label}}</button>
    <button :disabled="pending" @click="resolve('AUTO')">这次交给人物决定</button>
  </div>
  <CharacterLog v-if="lifeEvents.length" :events="lifeEvents" @pause="pause"/>
  <p v-if="month && run?.version!==3" class="note">这份旧档沿用原版规则。新起点会使用动态人物推演。</p>
  <div v-if="current && !lifeEvents.length" class="sheet story" aria-live="polite">
    <div><label>{{current.date}} · 第 {{current.month}} 个月</label>
      <p>{{current.text}}</p>
      <small v-if="current.causeMonth">接续第 {{current.causeMonth}} 个月的经历</small>
    </div>
  </div>
  <p class="note" v-if="done">已走过 {{years}} 年。可以回看往事{{years<maxYears?'，或延长推演时间继续观察':''}}。</p>
  <p class="note" v-else-if="!prompt">每 {{delay/1000}} 秒推进一个月 · 共 {{horizon}} 个月</p>
  <p class="error" v-if="error" role="alert">{{error}}</p>
  <div class="actions">
    <button v-if="month && !current" class="primary" :disabled="pending" @click="step">{{pending?'正在恢复…':'恢复时间线'}}</button>
    <template v-else-if="!done && !prompt">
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
  <Vault :save="save" :disabled="pending||playing" @pause="playing && pause()"/>
  <div class="actions">
    <button :disabled="pending||playing" @click="emit('edit')">修改起点</button>
    <button :disabled="pending||playing" @click="emit('erase')">删除档案</button>
  </div>
</template>

<style scoped>
fieldset{border:1px solid var(--line);border-radius:14px;margin:14px 0;padding:10px 16px}
fieldset p{font-size:13px;margin:0 0 8px;color:var(--muted)}
fieldset label{margin:8px 0;display:flex;gap:10px;align-items:center}
.decision{margin-top:12px;outline-color:var(--gold)}
.decision button{padding:10px 0;text-align:left;width:100%;border-top:1px solid var(--line)}
.decision button:last-child{color:var(--muted)}
.duration label{display:flex;align-items:center;gap:8px}
.duration{margin-top:18px;display:flex;align-items:center;gap:12px;flex-wrap:wrap}
.duration span{color:var(--muted)}
select{font:inherit;padding:5px 10px;border:1px solid var(--line);border-radius:8px;background:#232b45;color:inherit}
details{margin-top:24px}
summary{cursor:pointer}
small{color:var(--muted)}
</style>
