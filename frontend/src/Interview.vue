<script setup lang="ts">
import {computed, onMounted, onUnmounted, ref} from 'vue'
import {backgroundLabels, preferenceLabels, jobOptions, skillOptions, summary, type Plan, type Profile} from './profile'
import type {Origin} from './archive'

const props=defineProps<{origin:Origin;initial?:Profile}>()
const emit=defineEmits<{finish:[profile:Profile],cancel:[]}>()
const profile=ref<Profile>({...props.initial})
const plan=ref<Plan>()
const index=ref(0)
const question=computed(()=>plan.value?.questions[index.value])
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
    <h2>{{origin.wish || origin.question || origin.present || '从现在开始'}}</h2>
    <p v-if="loading" role="status">正在整理问题…</p>
    <p v-if="note" role="status">{{note}}</p>
    <template v-if="plan && !loading">
      <div class="sheet" v-if="question">
        <small>{{plan.ai?'AI 改写':'本机问题'}} · {{index+1}} / {{plan.questions.length}}</small>
        <h3>{{question.prompt}}</h3>
        <p>{{question.effect}}</p>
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
        <div class="actions">
          <button v-if="index" @click="index--">上一题</button>
          <button @click="next(true)">这题跳过</button>
        </div>
      </div>
      <div class="sheet" v-else>
        <label>你的补充</label>
        <p>{{summary(profile) || '暂未补充，不会替你填写。'}}</p>
        <label v-if="plan.statedHours">自述中提到每周 {{plan.statedHours}} 小时，是否用于本次推演？
          <select v-model="profile.hours" aria-label="核对每周时间">
            <option :value="undefined">暂不采用</option>
            <option v-for="n in 40" :key="n" :value="n">{{n}} 小时</option>
          </select>
        </label>
        <p>没有回答的部分会保留为空。下一页可核对模拟假设。</p>
        <div class="actions">
          <button class="primary" @click="complete">确认并继续</button>
          <button @click="index--">上一题</button>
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
h2,h3{line-height:1.5;overflow-wrap:anywhere}
h2{font-size:22px}
h3{font-size:19px}
small,p{color:var(--muted)}
.answer{display:block;width:100%;text-align:left;padding:12px 0;border-top:1px solid var(--line)}
.answer[aria-pressed=true],.link{color:var(--gold)}
.link{margin-top:18px}
select{display:block;color:inherit;font:inherit;margin:12px 0;padding:8px;background:#232b45;border:1px solid var(--line);border-radius:8px}
</style>
