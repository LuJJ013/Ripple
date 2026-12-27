<script setup lang="ts">
import {computed,onUnmounted,ref,watch} from 'vue'
import {Download,Sparkles} from '@lucide/vue'
import {message,restorePath,type Moment,type Path} from './path'
import type {Save} from './archive'
import {download,extracts,localLetter,questions,type Letter} from './reflection'

const props=defineProps<{path:Path;save:Save;events:Moment[]}>()
const id=ref('')
const other=computed(()=>props.save.others?.find(p=>p.id===id.value))
const second=ref<Moment[]>([])
const topic=ref(0)
const query=ref('')
const generated=ref<Letter[]>([])
const submitted=ref('')
const loading=ref(false),restoring=ref(false)
const error=ref('')
const limit=computed(()=>second.value.length?Math.min(props.events.length,second.value.length):props.events.length)
const branches=computed(()=>{
  const list=[{name:props.path.name,events:props.events.slice(0,limit.value)}]
  if(other.value && second.value.length) list.push({name:other.value.name,events:second.value.slice(0,limit.value)})
  return list
})
const paths=computed(()=>branches.value.map(b=>extracts(b.events)))
const question=computed(()=>query.value.trim() || questions[topic.value])
const response=computed(()=>generated.value.length?generated.value:branches.value.map(b=>localLetter(b.events,topic.value)))
const answered=computed(()=>generated.value.length?submitted.value:questions[topic.value])
let controller:AbortController|undefined
function local(i:number){
  topic.value=i
  query.value=''
  generated.value=[]
  error.value=''
}
watch(other,async(p,_,cleanup)=>{
  local(topic.value)
  second.value=[]
  restoring.value=!!p
  if(!p) return
  const restore=new AbortController()
  cleanup(()=>restore.abort())
  try{
    const list=(await restorePath(props.save.origin,p,restore.signal)).events
    if(!restore.signal.aborted) second.value=list
  }catch(e){if(!restore.signal.aborted){error.value=message(e)}}
  finally{if(!restore.signal.aborted) restoring.value=false}
})
async function ask(){
  if(loading.value || restoring.value) return
  controller=new AbortController()
  const signal=controller.signal
  loading.value=true
  error.value=''
  try{
    const res=await fetch('/api/origin/reflect',{method:'POST',signal,headers:{'Content-Type':'application/json'},
      body:JSON.stringify({question:question.value,paths:paths.value})})
    if(!res.ok) throw new Error()
    const letters=await res.json() as Letter[]
    if(letters.length!==branches.value.length ||
      !letters.every((v,i)=>v.body && v.months.length && v.months.every(m=>paths.value[i].some(e=>e.month===m)))) throw new Error()
    generated.value=letters
    submitted.value=question.value
  }catch{
    if(!signal.aborted){
      generated.value=[]
      error.value='AI 回信不可用或引用月份不符。下方仍显示本机问题的复盘。'
    }
  }finally{loading.value=false}
}
function saveLetter(){
  const lines=['WhatIf · 来自第 '+limit.value+' 个月的回信','这是虚构推演，不能预测真实未来。',answered.value,
    generated.value.length?'AI 回信':'本机复盘']
  branches.value.forEach((b,i)=>{
    const r=response.value[i]
    lines.push('',b.name,r.body,'经历摘录')
    for(const m of r.months) lines.push('第 '+m+' 个月 · '+b.events[m-1].text)
  })
  download('WhatIf-回信-'+limit.value+'.txt',lines.join('\n'))
}
onUnmounted(()=>controller?.abort())
</script>

<template>
  <div class="letters">
    <div class="spread">
      <h2>问问走过这段路的自己</h2>
      <label v-if="save.others?.length">一起问
        <select :disabled="loading" v-model="id" aria-label="一起问">
          <option value="">只问当前的我</option>
          <option v-for="p in save.others" :key="p.id" :value="p.id">{{p.name}}</option>
        </select>
      </label>
    </div>
    <p class="note">回信只看已走过的月份。选择两条路时，双方都回到第 {{limit}} 个月。切换页面后不会保留对话。</p>
    <div class="segments">
      <button v-for="(title,i) in questions" :key="i" :disabled="loading||restoring" :aria-pressed="!generated.length && i===topic" @click="local(i)">{{title}}</button>
    </div>
    <details class="custom">
      <summary>自己提问 · 可选 AI 回信</summary>
      <textarea aria-label="我的问题" rows="2" maxlength="200" :disabled="loading" :placeholder="questions[topic]" v-model="query"></textarea>
      <small>只有点击「请 AI 回信」才将问题和下方事件摘录发给 DeepSeek。摘录可能含你写的活动或目标，回复可能有误，请对照原记录。</small>
      <details>
        <summary>预览即将发送的内容</summary>
        <p>{{question}}</p>
        <div v-for="(path,i) in paths" :key="i">
          <b>第 {{i+1}} 条路</b>
          <p v-for="e in path" :key="e.month">第 {{e.month}} 个月 · {{e.text}}</p>
        </div>
      </details>
      <button class="primary" :disabled="loading||restoring" @click="ask"><Sparkles/>{{loading?'正在写回信…':'请 AI 回信'}}</button>
    </details>
    <p v-if="error" class="error" role="status">{{error}}</p>
    <p v-if="restoring" role="status">正在重放另一条时间线…</p>
    <template v-else>
      <h3>{{answered}}</h3>
      <div :class="{'stage-grid':branches.length===2}" aria-live="polite">
        <article class="sheet" v-for="(b,i) in branches" :key="i">
          <span class="eyebrow">{{b.name}} · {{generated.length?'AI 回信':'本机复盘'}}</span>
          <p class="body">{{response[i].body}}</p>
          <details v-for="m in response[i].months" :key="m" class="source">
            <summary>第 {{m}} 个月 · {{b.events[m-1].title}}</summary>
            <p>{{b.events[m-1].text}}</p>
            <small>{{b.events[m-1].reason}}</small>
            <small v-if="b.events[m-1].after.life">
              {{b.events[m-1].after.life!.phase}} · 当月投入 {{b.events[m-1].after.life!.usedHours}} 小时 ·
              压力 {{b.events[m-1].after.life!.stress}} · 累计空闲 {{b.events[m-1].after.life!.totalSpare}} 小时
            </small>
          </details>
        </article>
      </div>
      <button class="link" @click="saveLetter"><Download/>保存回信与引用</button>
    </template>
  </div>
</template>

<style scoped>
.letters .spread{flex-wrap:wrap}
.letters label{min-width:0}
.letters select{min-width:0;max-width:280px}
.letters .sheet{max-width:710px}
.letters .body{white-space:pre-wrap;line-height:1.95;font-size:17px}
.custom{margin:8px 0 22px}
.custom textarea{border:1px solid var(--line);background:#171e32;border-radius:8px;padding:10px;margin:10px 0}
.custom textarea:focus{border-color:var(--gold)}
.custom .primary,.letters .link{margin-top:12px}
.source,.custom details{font-size:14px;border-top:1px solid var(--line);padding:6px 0;margin-top:6px}
</style>
