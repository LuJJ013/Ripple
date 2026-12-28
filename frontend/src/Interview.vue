<script setup lang="ts">
import {computed, onMounted, onUnmounted, ref, watch} from 'vue'
import {backgroundLabels, preferenceLabels, jobOptions, skillOptions, summary, type Plan, type Profile} from './profile'
import type {Origin} from './archive'

const props=defineProps<{origin:Origin;initial?:Profile}>()
const emit=defineEmits<{finish:[profile:Profile],cancel:[]}>()
const profile=ref<Profile>({...props.initial})
const plan=ref<Plan>()
const index=ref(0)
const question=computed(()=>plan.value?.questions[index.value])
const history=computed(()=>plan.value?.questions.slice(0,index.value).map(({key,prompt})=>({key,prompt,answer:reply(key)})) ?? [])
const current=ref<HTMLElement>()
function reply(key:Plan['questions'][number]['key']){
  const {hours,preference,background}=profile.value
  if(key==='hours') return hours ? '每周 '+hours+' 小时' : undefined
  if(key==='priority') return preference && preferenceLabels[preference]
  return background && backgroundLabels[background]
}
watch(index,()=>{
  current.value?.querySelector('h3')?.focus({preventScroll:true})
  current.value?.scrollIntoView({block:'nearest'})
},{flush:'post'})
const loading=ref(false), note=ref('')
let controller:AbortController|undefined
async function request(ai:boolean){
  if(loading.value) return
  loading.value=true
  note.value=''
  controller=new AbortController()
  try{
    const response=await fetch('/api/origin/questions',{method:'POST',signal:controller.signal,
      headers:{'Content-Type':'application/json'},body:JSON.stringify({origin:props.origin,ai})})
    if(!response.ok) throw new Error()
    plan.value=await response.json() as Plan
    if(ai && !plan.value.ai) note.value='AI 暂不可用或返回格式不符，已保留本机问题。'
  }catch{
    note.value='暂时无法获取问题。可以跳过，用页面上的假设继续。'
  }finally{loading.value=false}
}
onMounted(()=>request(false))
onUnmounted(()=>controller?.abort())
function next(skip=false){
  const key=question.value?.key
  if(skip){
    if(key==='hours') delete profile.value.hours
    else if(key==='priority') delete profile.value.preference
    else delete profile.value.background
  }
  index.value++
}
function complete(){
  emit('finish',{...profile.value})
}
</script>

<template>
  <section class="interview">
    <div class="kicker">补充起点 · 可跳过</div>
    <h2 class="mine">{{origin.wish || origin.question || origin.present || '从现在开始'}}</h2>
    <p v-if="loading" role="status">正在整理问题…</p>
    <p v-if="note" role="status">{{note}}</p>
    <template v-if="plan && !loading">
      <div v-for="past in history" :key="past.key" class="exchange">
        <div class="incoming">
          <img src="/future.svg" alt="">
          <p class="bubble">{{past.prompt}}</p>
        </div>
        <p class="mine" :class="{skipped:!past.answer}">{{past.answer || '这题跳过'}}</p>
      </div>
      <div ref="current" :key="index" class="current">
        <div class="incoming">
          <img src="/future.svg" alt="">
          <div class="bubble" v-if="question">
            <small>{{plan.ai?'AI 改写':'本机问题'}} · {{index+1}} / {{plan.questions.length}}</small>
            <h3 tabindex="-1">{{question.prompt}}</h3>
            <small>{{question.effect}}</small>
          </div>
          <div class="bubble" v-else>
            <h3 tabindex="-1">你的补充</h3>
            <p>{{summary(profile) || '暂未补充，不会替你填写。'}}</p>
            <small>没有回答的部分会保留为空。下一页可核对模拟假设。</small>
          </div>
        </div>
        <div class="replies" v-if="question">
          <template v-if="question.key==='hours'">
            <label>每周可投入的小时数
              <select v-model="profile.hours">
                <option :value="undefined">还不确定</option>
                <option v-for="n in 40" :key="n" :value="n">{{n}} 小时</option>
              </select>
            </label>
            <button class="answer" v-if="profile.hours" @click="next()">确认时间</button>
          </template>
          <template v-else-if="question.key==='priority'">
            <button class="answer" v-for="(label,id) in preferenceLabels" :key="id"
              :aria-pressed="profile.preference===id" @click="profile.preference=id;next()">{{label}}</button>
          </template>
          <template v-else>
            <button class="answer" v-for="id in question.key==='job'?jobOptions:skillOptions" :key="id"
              :aria-pressed="profile.background===id" @click="profile.background=id;next()">{{backgroundLabels[id]}}</button>
          </template>
        </div>
        <label v-else-if="plan.statedHours">自述中提到每周 {{plan.statedHours}} 小时，是否用于本次推演？
          <select v-model="profile.hours" aria-label="核对每周时间">
            <option :value="undefined">暂不采用</option>
            <option v-for="n in 40" :key="n" :value="n">{{n}} 小时</option>
          </select>
        </label>
        <div class="actions">
          <button v-if="index" @click="index--">上一题</button>
          <button v-if="question" @click="next(true)">这题跳过</button>
          <button v-else class="primary" @click="complete">确认并继续</button>
        </div>
      </div>
      <div v-if="index===0 && !plan.ai">
        <button class="link" @click="request(true)">让 AI 根据我的起点改写问题</button>
        <small>仅点击后发送已确认的起点到 DeepSeek，不发送后续回答。</small>
      </div>
    </template>
    <div class="actions">
      <button @click="emit('cancel')">返回起点</button>
      <button @click="emit('finish',{})">全部跳过</button>
    </div>
  </section>
</template>

<style scoped>
.interview{width:min(560px,100%);overflow-wrap:anywhere;--mint:#9be6d4}
h2,h3,p{margin:0;font:inherit}
.mine,.bubble{width:fit-content;padding:11px 16px;line-height:1.7}
.mine{max-width:86%;margin:12px 0 18px auto;border-radius:18px 5px 18px 18px;background:var(--mint);color:#102a2d;white-space:pre-wrap}
.skipped{background:#29344b;color:var(--muted)}
.incoming{display:flex;align-items:flex-start;gap:10px}
.incoming img{width:34px;height:34px;border-radius:50%}
.bubble{background:#25334b;color:white;border-radius:5px 18px 18px 18px;min-width:0}
.current{scroll-margin:20px}
h3{font-size:17px;font-weight:500;margin:4px 0}
small,p[role=status]{display:block;color:var(--muted)}
.replies,.current label{display:flex;align-items:center;justify-content:flex-end;gap:9px;flex-wrap:wrap;margin-top:14px}
.current label{margin:0;color:#eef4fa;font-size:14px}
.current>label{margin-top:14px}
.answer,select{color:var(--mint);background:#172938;border:1px solid #9be6d45c;border-radius:20px;padding:9px 15px;font:inherit;font-size:14px}
.answer:hover,.answer[aria-pressed=true],.interview .primary{background:var(--mint);color:#102a2d}
.interview .actions{justify-content:space-between;margin-top:16px;font-size:14px}
.current .actions{justify-content:flex-end;margin-top:10px}
.interview>.actions{border-top:1px solid var(--line);padding-top:10px}
.link{margin-top:12px;color:var(--gold);font-size:14px}
.interview :is(button,select):focus-visible{outline:2px solid var(--mint);outline-offset:3px}
@media(max-width:500px){
  .incoming{gap:7px}.incoming img{width:27px;height:27px}
  .mine,.bubble{padding:10px 12px}
  .answer,select{padding:9px 12px}
}
</style>
