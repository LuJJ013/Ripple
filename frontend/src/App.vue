<script setup lang="ts">
import { computed, nextTick, ref } from 'vue'
import { ArrowLeft, ArrowRight, Play, LockKeyhole, Sparkles } from '@lucide/vue'

import Timeline from './Timeline.vue'
import Game from './Game.vue'
import Vault from './Vault.vue'
import Interview from './Interview.vue'
import TrainScene from './TrainScene.vue'
import {summary,type Profile} from './profile'
import {message} from './path'
import {trials,trialSave,type TrialId} from './trials'
import TrialPicker from './TrialPicker.vue'
import {empty,readSave,writeSave,newJourney,type Origin,type Save} from './archive'

const fields = [
  ['age','年龄','可以留空'],
  ['present','现在的我','最近在过怎样的生活？'],
  ['wish','在意的事','有什么一直想做的事？'],
  ['question','心里的问号','最近在犹豫什么？']
] as const
const saved=ref<Save>()
const demo=ref<Save>()
const entry=trials.find(t=>t.id===new URLSearchParams(location.search).get('scene'))
const sample=ref<TrialId>('coast')
const episode=ref(0)
const picker=ref<InstanceType<typeof TrialPicker>>()
let trialRequest:AbortController|undefined
let readError=''
try{saved.value=readSave()} catch{readError='无法读取档案，原有记录未被覆盖。'}
const stage=ref<'menu'|'write'|'edit'|'interview'|'story'|'demo'>(saved.value && !entry?'story':'menu')
const opening=computed(()=>['menu','write','edit','interview'].includes(stage.value))
const activeGame=computed(()=>stage.value==='story' && saved.value && (!saved.value.journey?.through || saved.value.journey.version===4))
const text=ref(saved.value?.text || '')
const firstVisit=computed(()=>!saved.value && !text.value)
const origin=ref<Origin>({...saved.value?.origin || empty()})
const error=ref(readError), busy=ref(false), ai=ref(false)
const date=computed(()=>saved.value?.date ?? '')
const today=()=>new Date().toLocaleDateString('zh-CN',{year:'numeric',month:'long',day:'numeric'})

const prompts=[
  ['换个城市','如果我搬去喜欢的城市，一年后会想回来吗？'],
  ['重新出发','如果我离开现在的工作，从零开始学一门手艺呢？'],
  ['找回热爱','我想重新学钢琴。每周能留出 3 小时，能坚持下去吗？']
]
const placeholder='写下你一直想试，却迟迟没做的事…'
function go(next:typeof stage.value){ error.value=''; stage.value=next }
const draft=ref<HTMLTextAreaElement>()
function startWriting(){
  go('write')
  nextTick(()=>draft.value?.focus())
}
function restore(){
  if(!saved.value) return
  text.value=saved.value.text; origin.value={...saved.value.origin}; go('story')
}
function trialUrl(id?:TrialId){
  const url=new URL(location.href)
  if(id) url.searchParams.set('scene',id)
  else url.searchParams.delete('scene')
  if(url.href!==location.href) history.replaceState(history.state,'',url)
}
async function tryDemo(id:TrialId='coast'){
  if(busy.value) return
  busy.value=true
  error.value=''
  const request=trialRequest=new AbortController()
  try{
    const next=await trialSave(id,today(),request.signal)
    if(request.signal.aborted) return
    if(stage.value==='demo') trialUrl(id)
    picker.value?.close()
    demo.value=next
    sample.value=id
    episode.value++
    go('demo')
    window.scrollTo({top:0})
  }catch(e){if(!request.signal.aborted) error.value=message(e)}
  finally{busy.value=false;trialRequest=undefined}
}
if(entry) tryDemo(entry.id)
function leaveDemo(){
  trialUrl()
  demo.value=undefined
  if(saved.value) restore()
  else startWriting()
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
  <main :class="{opening,cover:stage==='menu',playingPage:activeGame || stage==='demo'}">
    <TrainScene v-if="opening" :menu="stage==='menu'"/>
    <header><div class="logo"><img v-if="!opening" src="/fork.svg" alt="">WhatIf</div><span>{{stage==='demo'?'试玩':stage==='story' && saved?.journey?.through ? '人生推演' : '序章 · 此刻'}}</span></header>
    <section v-if="stage==='menu'" class="menu">
      <h1 class="title" aria-label="如果，换一条路呢？">如果，<br>换一条路呢？</h1>
      <p v-if="firstVisit" class="welcome">第一次玩？选一次，看看一年后的自己。</p>
      <div class="launch">
        <button v-if="firstVisit" class="primary demo" :disabled="busy" @click="tryDemo()">
          <Play fill="currentColor"/>{{busy?'准备中…':'试玩一年'}}
        </button>
        <button v-if="saved" class="primary" :disabled="busy" @click="restore">继续我的故事<ArrowRight/></button>
        <button v-else :class="{primary:!firstVisit}" :disabled="busy" @click="startWriting">{{text?'继续写我的故事':'开始我的故事'}}<ArrowRight/></button>
        <button v-if="!firstVisit" type="button" class="demo" :disabled="busy" @click="tryDemo()">
          <Play fill="currentColor"/>{{busy?'准备中…':'试玩一年'}}
        </button>
      </div>
      <Vault v-if="!readError" :save="saved" :disabled="busy" compact/>
    </section>
    <section v-else-if="stage==='write'" class="compose">
      <div class="kicker">序章　/　此刻</div>
      <h1><label for="self">最近，你在犹豫什么？</label></h1>
      <p class="lead">写一句话就好。你可以在下一步修改。</p>
      <form @submit.prevent="extract">
        <div class="sheet">
          <textarea ref="draft" id="self" @keydown.enter.exact="send" v-model="text" :disabled="busy" maxlength="600" :placeholder="placeholder"></textarea>
          <div class="line">
            <template v-if="!text.trim()">
              <button v-for="[title,prompt] in prompts" :key="title" type="button" :disabled="busy" @click="text=prompt">{{title}}</button>
            </template>
            <template v-else>
              <label class="opt"><input type="checkbox" v-model="ai" :disabled="busy"><Sparkles/>用 AI 整理</label>
              <span>{{text.length}} / 600</span>
            </template>
          </div>
          <small v-if="ai">开启 AI 整理后，提交时会将文字发给 DeepSeek</small>
        </div>
        <div class="actions">
          <button class="primary" :disabled="busy || !text.trim()">整理我的起点<ArrowRight/></button>
          <button type="button" :disabled="busy" @click="origin={...empty(),present:text};go('edit')">手动填写</button>
          <button v-if="saved" type="button" @click="restore" :disabled="busy">取消</button>
          <span v-if="busy" role="status">正在准备…</span>
        </div>
      </form>
      <button v-if="!saved" class="back-menu" :disabled="busy" @click="go('menu')"><ArrowLeft/>返回首页</button>
      <Vault v-if="!saved && !readError" :disabled="busy"/>
    </section>
    <template v-else-if="stage==='demo' && demo">
      <Game :key="episode" :save="demo" preview @update="demo=$event" @leave="leaveDemo" @samples="picker?.show()"/>
      <TrialPicker ref="picker" :active="sample" :busy="busy" :error="error" @pick="tryDemo"
        @dismiss="trialRequest?.abort();error=''"/>
    </template>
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
    <Game v-else-if="saved && activeGame" :save="saved" @update="saved=$event" @edit="go('edit')" @erase="erase" @profile="go('interview')" @home="go('menu')"/>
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
      <button @click="go('menu')">返回列车首页</button>
    </section>
    <p v-if="error && stage!=='demo'" class="error" role="alert">{{error}}</p>
    <footer><LockKeyhole/>{{stage==='demo'?'试玩内容只在本页有效，退出或刷新即清除':'档案仅保存在此浏览器 · 无需注册'}}
      <a v-if="stage==='menu'" href="/room.html" target="_blank" rel="noopener">去窗边坐坐 ↗</a>
    </footer>
  </main>
</template>
