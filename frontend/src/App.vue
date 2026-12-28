<script setup lang="ts">
import { computed, ref } from 'vue'
import { ArrowLeft, ArrowRight, Feather, LockKeyhole, Sparkles } from '@lucide/vue'

import ZhouPreview from './ZhouPreview.vue'
import Timeline from './Timeline.vue'
import Game from './Game.vue'
import Vault from './Vault.vue'
import Interview from './Interview.vue'
import {summary,type Profile} from './profile'
import {api,message,type Path,type Scenes} from './path'
import {empty,readSave,writeSave,newJourney,type Origin,type Save} from './archive'

const fields = [
  ['age','年龄','可以留空'],
  ['present','现在的我','最近在过怎样的生活？'],
  ['wish','在意的事','有什么一直想做的事？'],
  ['question','心里的问号','最近在犹豫什么？']
] as const
const saved=ref<Save>()
const demo=ref<Save>()
let readError=''
try{saved.value=readSave()} catch{readError='无法读取档案，原有记录未被覆盖。'}
const stage=ref<'write'|'edit'|'interview'|'story'|'demo'>(saved.value?'story':'write')
const activeGame=computed(()=>stage.value==='story' && saved.value && (!saved.value.journey?.through || saved.value.journey.version===4))
const text=ref(saved.value?.text || '')
const origin=ref<Origin>({...saved.value?.origin || empty()})
const error=ref(readError), busy=ref(false), ai=ref(false)
const date=computed(()=>saved.value?.date ?? '')
const today=()=>new Date().toLocaleDateString('zh-CN',{year:'numeric',month:'long',day:'numeric'})
const personal=ref(false)
const selfInput=ref<HTMLTextAreaElement>()
function explore(){
  personal.value=true
  selfInput.value?.focus({preventScroll:true})
  selfInput.value?.scrollIntoView({block:'center'})
}
const placeholder='我想重新学钢琴。每周能留出 3 小时，能坚持下去吗？'
const examples=['我在犹豫考研还是找工作？每周可以投入6小时。',placeholder,'我在家乡做了五年设计，一直想去海边住一年。现在要不要辞职？','我读高中，想学编程，喜欢和人讨论。','我毕业二十年了，想转行。','我刚退休，想重新学会小时候喜欢的钢琴。']
let example=0
function go(next:typeof stage.value){ error.value=''; stage.value=next }
function restore(){
  if(!saved.value) return
  text.value=saved.value.text; origin.value={...saved.value.origin}; go('story')
}
async function tryDemo(){
  if(busy.value) return
  busy.value=true
  error.value=''
  try{
    const sample={...empty(),wish:'想去海边生活一年',question:'搬到海边，还是把现在的生活过得不一样？'}
    const info=await api<Scenes>('scenarios',sample)
    const date=today()
    const {start,seed}=newJourney(date)
    const journey:Path={version:4,id:crypto.randomUUID(),name:'海边的一年',scenario:'MOVE',years:1,life:{a:'MOVE',b:'GENERAL'},
      start,seed,through:1,answers:{},hours:{},changes:{},awaiting:true,automatic:false,
      conditions:{weeklyHours:5,allowContacts:false,allowCosts:false},directions:info.directions.MOVE}
    demo.value={text:'',origin:sample,date,journey}
    go('demo')
  }catch(e){error.value=message(e)}
  finally{busy.value=false}
}
function leaveDemo(){
  demo.value=undefined
  go('write')
}
function send(e:KeyboardEvent){
  if(e.isComposing || e.keyCode===229) return
  e.preventDefault()
  if(!e.repeat) extract()
}
async function extract(){
  if(busy.value || !text.value.trim()) return
  busy.value=true; error.value=''
  try {
    const response=await fetch('/api/origin',{method:'POST',headers:{'Content-Type':'application/json'},
      body:JSON.stringify({text:text.value.trim(),ai:ai.value})})
    if(!response.ok) throw new Error(response.status===503?'未配置 DeepSeek 密钥，可以关闭 AI 整理后重试。':'整理失败，请重试或直接手动填写。')
    origin.value=await response.json()
    go('edit')
  } catch(e){error.value=e instanceof TypeError?'暂时无法连接本机服务，可以手动填写。':(e as Error).message}
  finally{busy.value=false}
}
function save(){
  const profile={...origin.value}
  for(const [k] of fields) profile[k]=profile[k].trim()
  if(!Object.values(profile).some(Boolean)){error.value='至少留下一条关于你的线索。';return}
  if(profile.age && (!/^\d{1,3}$/.test(profile.age) || Number(profile.age)>125)){
    error.value='年龄请填 0 到 125 的整数，或者留空。';return
  }
  const before=saved.value
  const changed=before && fields.some(([k])=>before.origin[k]!==profile[k])
  if(changed && before.journey?.through && !confirm('修改起点会重置这里的所有时间线，确定继续吗？')) return
  const day=before?.date ?? today()
  const journey=(!changed && before?.journey) || newJourney(day)
  const data={text:text.value.trim(),origin:profile,date:day,journey,others:changed?undefined:before?.others,profile:changed?undefined:before?.profile}
  try{writeSave(before,data)}
  catch(e){error.value=(e as Error).message;return}
  saved.value=data; restore()
  if(!journey.through && !data.profile) go('interview')
}
function finishProfile(profile:Profile){
  if(!saved.value || saved.value.journey?.through) return
  const next={...saved.value,profile}
  try{writeSave(saved.value,next)}
  catch(e){error.value=(e as Error).message;return}
  saved.value=next
  restore()
}
function erase(){
  if(!confirm('删除当前起点及其所有时间线？之前保留的副本不会删除。')) return
  try{writeSave(saved.value)}catch(e){error.value=(e as Error).message;return}
  saved.value=undefined; text.value=''; ai.value=false; origin.value=empty(); go('write')
}
</script>

<template>
  <main :class="{playingPage:activeGame || stage==='demo',opening:stage==='write' && !saved}">
    <header><div class="logo"><img src="/future.svg" alt="">WhatIf</div><span>{{stage==='write'?'人生选择':stage==='demo'?'试玩':stage==='story' && saved?.journey?.through ? '人生推演' : '序章 · 此刻'}}</span><small v-if="stage==='write'">虚构演绎</small></header>
    <section v-if="stage==='write'" class="welcome">
      <div v-if="!saved" class="phone"><ZhouPreview v-if="!personal" @explore="explore"/>
        <div v-else class="prologue"><div class="bot-line">最近，有什么让你拿不定主意的事？</div>
          <button class="back-story" @click="personal=false">← 回到开场</button></div></div>
      <div class="introduction">
      <div class="kicker">WHAT IF　/　从此刻出发</div>
      <h1 class="title">如果，换一条路呢？</h1>
      <p class="lead">从一句「我在犹豫」开始，和未来聊上几个月。每次选择都能回头，看看另一种生活。</p>
      <button v-if="!saved" type="button" class="demo" :disabled="busy" @click="tryDemo">
        <span>直接试玩 <b>海边的一年</b></span><span>无需填写 · 不存档 <ArrowRight/></span>
      </button>
      <form @submit.prevent="extract">
        <div class="sheet">
          <label for="self">写写现在的你</label>
          <textarea ref="selfInput" id="self" @keydown.enter.exact="send" v-model="text" :disabled="busy" maxlength="600" :placeholder="personal?placeholder:'输入你的问题，开始自己的推演…'"></textarea>
          <div class="line">
            <button type="button" :disabled="busy" @click="text=examples[example++%examples.length]"><Feather/>试试示例</button>
            <span>{{text.length}} / 600</span>
          </div>
        </div>
        <label class="opt"><input type="checkbox" v-model="ai" :disabled="busy"><Sparkles/>用 AI 整理 <span>会将这段文字发给 DeepSeek</span><small v-if="ai">发送给 DeepSeek</small></label>
        <div class="actions">
          <button class="primary" :disabled="busy || !text.trim()">{{busy?'正在整理…':'整理我的起点'}}<ArrowRight/></button>
          <button type="button" :disabled="busy" @click="origin={...empty(),present:text};go('edit')">手动填写</button>
          <button v-if="saved" type="button" @click="restore" :disabled="busy">取消</button>
        </div>
      </form>
      <Vault v-if="!saved && !readError" :disabled="busy"/>
      </div>
    </section>
    <Game v-else-if="stage==='demo' && demo" :save="demo" preview @update="demo=$event" @leave="leaveDemo"/>
    <section v-else-if="stage==='edit'">
      <div class="kicker">ORIGIN &nbsp; 00</div>
      <h1>这是现在的你吗？</h1>
      <p class="lead">改成你的说法。还没想好的地方，就留白。</p>
      <form @submit.prevent="save">
        <div class="sheet fields">
          <label v-for="[k,title,hint] in fields" :key="k">{{title}}
            <input v-if="k==='age'" v-model="origin.age" inputmode="numeric" maxlength="3" :placeholder="hint">
            <textarea v-else rows="2" v-model="origin[k]" maxlength="600" :placeholder="hint"></textarea>
          </label>
        </div>
        <div class="actions">
          <button class="primary">保存起点<ArrowRight/></button>
          <button type="button" @click="go('write')"><ArrowLeft/>改写自述</button>
          <button v-if="saved" type="button" @click="restore">取消</button>
        </div>
      </form>
    </section>
    <Interview v-else-if="stage==='interview' && saved" :origin="saved.origin" :initial="saved.profile"
      @finish="finishProfile" @cancel="go('edit')"/>
    <Game v-else-if="saved && activeGame" :save="saved" @update="saved=$event" @edit="go('edit')" @erase="erase" @profile="go('interview')"/>
    <section v-else-if="saved">
      <div class="kicker">起点 &nbsp; / &nbsp; {{date}}</div>
      <h1>{{saved.journey?.through ? '第 '+Math.ceil(saved.journey.through/12)+' 年' : '故事从这里开始。'}}</h1>
      <details :open="!saved.journey?.through">
      <summary>起点档案</summary>
      <div class="sheet story">
        <template v-for="[k,title] in fields" :key="k">
          <div v-if="origin[k]"><label>{{title}}</label><p>{{origin[k]}}{{k==='age'?' 岁':''}}</p></div>
        </template>
      </div>
        <p v-if="saved.profile && summary(saved.profile)">你确认的补充 · {{summary(saved.profile)}}</p>
      </details>
      <button v-if="!saved.journey?.through" @click="go('interview')">{{saved.profile?'修改补充信息':'补充起点信息'}}</button>
      <Timeline :save="saved" @update="saved=$event" @edit="go('edit')" @erase="erase"/>
    </section>
    <p v-if="error" class="error" role="alert">{{error}}</p>
    <footer><LockKeyhole/>{{stage==='demo'?'试玩内容只在本页有效，退出或刷新即清除':'档案仅保存在此浏览器 · 无需注册'}}</footer>
  </main>
</template>
