<script setup lang="ts">
import {computed,ref,watch,nextTick} from 'vue'
import {ArrowLeft,ArrowRight,ChevronDown,GitFork,Clapperboard,X} from '@lucide/vue'
import type {Save} from './archive'
import {maxYears} from './archive'
import {usePlay} from './usePlay'
import {summary} from './profile'
import Playback from './Playback.vue'
import ScenePlayback from './ScenePlayback.vue'
import LifeSetup from './LifeSetup.vue'
import DirectionEditor from './DirectionEditor.vue'
import Crossroads from './Crossroads.vue'
import Outlook from './Outlook.vue'
import Parallel from './Parallel.vue'
import Letters from './Letters.vue'
import StoryBackdrop from './StoryBackdrop.vue'
import {settingPhotos} from './scenery'
import Vault from './Vault.vue'
import {startNewStory} from './vault'
import {activate,fork,paths,type Alternative} from './branches'
import {freeHours,message,maxPaths,replay,restorePath,type Path} from './path'
import './game.css'

const props=defineProps<{save:Save;preview?:boolean}>()
const emit=defineEmits<{update:[save:Save];edit:[];erase:[];profile:[];leave:[];home:[];samples:[]}>()
const {path,data,directions,life,toggleRoutes,rememberSetup,years,scenario,scenes,conditions,speed,automatic,done,through,horizon,delay,
  playing,busy,error,setup,advance,play,pause,settings,act,persist}=usePlay(()=>props.save,s=>emit('update',s),props.preview)
const origin=props.save.origin
const last=computed(()=>data.value?.events.at(-1))
const subject=Array.from(origin.wish || origin.question || origin.present || '从眼下的一件小事开始')
const focus=subject.length>48 ? subject.slice(0,48).join('')+'…' : subject.join('')
const drafting=ref(false)
const customizing=ref(false)
const ready=computed(()=>!path.value && !!scenes.value)
const locked=computed(()=>busy.value || playing.value || drafting.value)
const packed=computed(()=>freeHours(conditions.value.weeklyHours,life.value)<=0)
const hours=ref(4)
const schedule=ref<HTMLDetailsElement>()
watch(last,m=>{if(m) hours.value=m.after.weeklyHours})
const view=ref<'play'|'fork'|'parallel'|'letters'>('play')
const displayKey='whatif:playback-view'
function preferredStory(){
  try{return localStorage.getItem(displayKey)!=='timeline'}catch{return true}
}
const story=ref(props.preview || preferredStory())
const panel=ref<HTMLDialogElement>()
const inStory=computed(()=>!!(story.value && view.value==='play' && path.value && data.value))
const setting=computed(()=>settingPhotos(path.value ?? {
  scenario:scenario.value ?? 'GENERAL',directions:directions.value,life:life.value
},origin,last.value))
const hasScene=computed(()=>view.value==='play' ? !!(path.value && data.value) :
  view.value==='fork' && data.value?.events.some(e=>e.decision))
function changeView(value:boolean){
  if(busy.value) return
  pause()
  story.value=value
  if(!props.preview){
    try{ localStorage.setItem(displayKey,value?'story':'timeline') }catch{ /* 保留本页偏好 */ }
  }
  nextTick(()=>window.scrollTo({top:0}))
}
function preferences(){
  if(busy.value) return
  pause()
  panel.value?.showModal()
}
const demoFirst=computed(()=>!!props.preview && through.value===1 && !!data.value?.pending)
const backToPlay=computed(()=>view.value==='fork' || (props.preview && view.value==='parallel'))
function begin(){
  if(packed.value) return advance(1)
  return automatic.value?play():advance(horizon.value)
}
function editHours(){
  if(busy.value || !schedule.value) return
  preferences()
  schedule.value.open=true
  schedule.value.querySelector('select')?.focus()
}
function adjustHours(){
  if(inStory.value) panel.value?.close()
  advance(through.value+1,undefined,hours.value)
}
function decide(id:string){
  if(demoFirst.value) return advance(12,id,undefined,true)
  return advance(through.value+1,id)
}
function restart(){
  if(props.preview || locked.value || !done.value) return
  try{startNewStory(props.save)}catch(e){error.value=message(e)}
}
function anotherYear(){
  if(!props.preview && done.value && years.value<maxYears && !locked.value)
    advance(through.value+1,undefined,undefined,false,years.value+1)
}
function toEnd(){
  if(!locked.value && !done.value && data.value && !data.value.pending)
    advance(horizon.value,undefined,undefined,true)
}
const full=computed(()=>paths(props.save).length>=maxPaths)
const choiceMonth=ref<number>()
function top(){
  nextTick(()=>window.scrollTo({top:0}))
}
function go(tab:typeof view.value,month?:number){
  if(busy.value) return
  pause()
  if(inStory.value) panel.value?.close()
  error.value=''
  choiceMonth.value=month
  view.value=tab
  top()
}
function show(p:Path,tab:typeof view.value){
  scenario.value=p.scenario
  years.value=p.years
  automatic.value=p.automatic
  view.value=tab
  top()
}
function createBranch(choice:Alternative){
  act(async signal=>{
    const before=props.save
    const next=fork(before,choice)
    const result=await replay(origin,next.path,next.target,false,signal)
    if(signal.aborted) return
    persist(before,activate(before,result.path))
    data.value=result.data
    show(result.path,choice.mode==='manual'?'play':'parallel')
  })
}
function openSample(choice:Alternative,pair:boolean,answer:string){
  if(!pair) return createBranch(choice)
  act(async signal=>{
    const before=props.save
    const third=choice.mode==='trial' ? fork(before,choice) : undefined
    const a=fork(before,third?{...choice,mode:'sample',answer:choice.point.selected!}:choice)
    const b=fork(before,{...choice,mode:'sample',answer})
    const names=paths(before).map(p=>p.name)
    let n=1
    while(names.some(name=>name.startsWith('对照 '+n+' ·'))) n++
    a.path.name='对照 '+n+' · 原选'
    b.path.name='对照 '+n+' · 改选'
    if(third) third.path.name='对照 '+n+' · 先试再换'
    const [left,right,trial]=await Promise.all((third?[a,b,third]:[a,b]).map(p=>replay(origin,p.path,p.target,false,signal)))
    if(signal.aborted) return
    const two=activate(activate(before,right.path),left.path)
    persist(before,trial?activate(two,trial.path):two)
    const current=trial ?? left
    data.value=current.data
    show(current.path,'parallel')
  })
}
function switchPath(p:Path){
  act(async signal=>{
    const before=props.save
    const restored=await restorePath(origin,p,signal)
    if(signal.aborted) return
    persist(before,activate(before,p))
    data.value=restored
    show(p,'play')
  })
}
function rename(name:string){
  const before=props.save
  if(!path.value || !name || name.length>40) return
  if(paths(before).some(p=>p.name===name)){error.value='请换一个没有用过的名字。';return}
  try{
    persist(before,{...before,journey:{...path.value,name}})
    error.value=''
  }catch(e){error.value=message(e)}
}
function drop(p:Path){
  if(!confirm('删除「'+p.name+'」？只删除这一条，不会影响其他时间线。')) return
  const before=props.save
  try{
    persist(before,{...before,others:before.others?.filter(o=>o.id!==p.id)})
    error.value=''
  }catch(e){error.value=message(e)}
}
</script>

<template>
  <section class="game" :class="{'scene-mode':inStory,'quiet-start':ready && !customizing,'revisit':view==='fork'}">
    <StoryBackdrop v-if="!hasScene" :photos="setting"/>
    <component :is="inStory?'dialog':'div'" ref="panel" :class="inStory?'scene-menu':'game-top'"
      :aria-label="inStory?'推演设置':undefined">
    <div v-if="inStory" class="spread"><b>推演设置</b>
      <button aria-label="关闭设置" @click="panel?.close()"><X/></button>
    </div>
    <div v-if="backToPlay" class="spread">
      <button class="back-play" :disabled="busy" @click="go('play')"><ArrowLeft/>返回当前推演</button>
      <button v-if="preview && view==='parallel'" class="link" :disabled="busy" @click="emit('leave')">换成我的起点 →</button>
    </div>
    <template v-else>
    <div class="spread sample-banner" v-if="preview">
      <span>{{demoFirst?'试玩 · 选一条路，直接看一年后。':'试玩 · 点「如果当时」就能走另一条路。离开即清除。'}}</span>
      <button class="link" @click="emit('leave')">换成我的起点 →</button>
    </div>
    <div class="spread heading">
      <div>
        <div class="kicker">{{path?path.name+'　/　第 '+Math.ceil(through/12)+' 年':'你的起点　/　'+save.date}}</div>
        <h1>{{focus}}</h1>
      </div>
      <details v-if="!ready || customizing" class="profile-card">
        <summary>起点档案</summary>
        <div class="sheet">
          <p v-if="origin.age">{{origin.age}} 岁</p>
          <p v-if="origin.present">{{origin.present}}</p>
          <p v-if="origin.wish">{{origin.wish}}</p>
          <p v-if="origin.question">{{origin.question}}</p>
          <p v-if="save.profile && summary(save.profile)">确认的补充 · {{summary(save.profile)}}</p>
          <p v-if="path?.directions">模拟方向 · {{path.directions.a.name}} / {{path.directions.b.name}}</p>
          <p v-if="path" class="note">开始时每周 {{path.conditions.weeklyHours}} 小时 · {{path.conditions.allowCosts?'可用工具点数':'不用工具点数'}} · {{path.conditions.allowContacts?'可结识虚构同伴':'不新增同伴'}}</p>
          <template v-if="path?.life">
            <p class="note">从每周时间里扣除通勤 {{path.life.commute ?? 0}} 小时、陪伴 {{path.life.family?1:0}} 小时，再留给自己 {{path.life.reserveHours ?? 0}} 小时。</p>
            <p class="note" v-if="path.life.savings!==undefined && path.life.income!==undefined && path.life.expenses!==undefined">
              试算起点 {{path.life.savings}} 元 · 每月收入 {{path.life.income}} 元，日常开支 {{path.life.expenses}} 元。
              <template v-if="path.directions">方向 A、B 每月各加 {{path.life.extraA ?? 0}}、{{path.life.extraB ?? 0}} 元开支。</template>
              <template v-else>计划每月另花 {{path.life.extraA ?? 0}} 元。</template>
            </p>
          </template>
          <p class="note" v-else-if="path">这条时间线沿用旧版规则。可在「我的档案」中保留并新开，体验生活条件与阶段记忆。</p>
        </div>
      </details>
    </div>
    <nav v-if="data && !demoFirst" class="segments tabs" aria-label="时间线视图">
      <button :aria-pressed="view==='play'" :disabled="busy" @click="go('play')">当前推演</button>
      <button :disabled="busy" @click="go('fork')">如果当时</button>
      <button :aria-pressed="view==='parallel'" :disabled="busy" @click="go('parallel')">平行时间线 · {{paths(save).length}}</button>
      <button :aria-pressed="view==='letters'" :disabled="busy" @click="go('letters')">问问未来</button>
    </nav>

    <template v-if="view==='play'">
      <button v-if="path && data && !inStory" class="switch-story" :disabled="busy" @click="changeView(true)"><Clapperboard/>切换到场景</button>
    <div v-if="data" class="progress">
      <div class="spread">
        <span>{{through}} / {{horizon}} 个月 <span v-if="origin.age">· 约 {{Number(origin.age)+Math.floor(through/12)}} 岁</span></span>
        <span>{{done?'推演结束':data.pending?'等待选择':playing?'每 '+delay/1000+' 秒推进一月':preview?'试玩中':'已自动保存'}}</span>
      </div>
      <progress :value="through" :max="horizon" aria-label="推演进度"/>
    </div>
    <div v-if="ready" class="first-step">
      <template v-if="!customizing">
        <p v-if="directions">在「{{directions.a.name}}」和「{{directions.b.name}}」之间，你会怎么选？</p>
        <p v-else>先从「{{scenes?.options.find(o=>o.id===scenario)?.name}}」开始。</p>
        <p>假设每周有 {{conditions.weeklyHours}} 小时，往后看 {{years}} 年。</p>
        <p v-if="packed" role="status">每周时间已经排满，计划暂时没法开始。可以调整设置，也可以先看看这个月。</p>
        <p v-else>{{automatic?'这次由人物自动做决定。':'遇到选择就会停下来。挑一个想试的，随时可以回头改选。'}}</p>
      </template>
      <div class="actions">
        <button v-if="!customizing" class="primary" :disabled="locked" @click="begin">
          {{packed?'先看看这个月':automatic?'开始自动推演':'走到第一次选择'}}<ArrowRight/>
        </button>
        <button class="link" :disabled="locked" :aria-expanded="customizing" aria-controls="setup-options" @click="customizing=!customizing">
          {{customizing?'收起设置':'调整推演设置'}}<ChevronDown/>
        </button>
      </div>
    </div>
    <div class="toolbar" v-if="!demoFirst && (data || (ready && customizing))">
      <label>推演时长
        <select :value="years" :disabled="locked" @change="settings($event,'years')">
          <option v-for="n in maxYears" :value="n" :key="n" :disabled="n*12<through">{{n}} 年</option>
        </select>
      </label>
      <template v-if="!done">
        <label>播放速度
          <select v-model.number="speed" aria-label="播放速度">
            <option v-for="n in [1,2,5,10]" :key="n" :value="n">{{n}}×</option>
          </select>
        </label>
        <label>关键选择
          <select :value="String(automatic)" :disabled="locked || !!data?.pending" aria-label="关键选择" @change="settings($event,'automatic')">
            <option value="false">由我决定</option>
            <option value="true">人物自动决定</option>
          </select>
        </label>
      </template>
      <span v-if="done && years<maxYears">可延长推演时长，继续往后走。</span>
    </div>

    </template>
    </template>
    <div v-if="inStory" id="story-tools"></div>
    </component>
    <p v-if="error && !inStory" class="error" role="alert">{{error}}</p>
    <button class="link" v-if="!busy && !data && !scenes" @click="setup">重新连接</button>
    <p v-if="busy && !data && !scenes" role="status">正在读取起点与进度…</p>
    <Crossroads v-if="view==='fork' && path && data" :path="path" :events="data.events" :month="choiceMonth"
      :focus="focus" :origin="origin" :preview="preview" :busy="busy" :full="full" @fork="createBranch" @manage="go('parallel')" v-slot="{point,answer}">
      <Outlook :origin="origin" :path="path" :point="point" :answer="answer" :busy="busy"
        :space="maxPaths-paths(save).length" @open="(choice,pair)=>openSample(choice,pair,answer)"/>
    </Crossroads>
    <Letters v-else-if="view==='letters' && path && data" :path="path" :save="save" :events="data.events"/>
    <Parallel v-else-if="view==='parallel' && path && data" :path="path" :save="save" :events="data.events" :preview="preview"
      :busy="busy" @activate="switchPath" @drop="drop" @rename="rename" @fork="go('fork')"/>
    <template v-else>
    <div class="stage-grid" id="setup-options" v-if="!path && scenes" v-show="customizing">
      <fieldset class="sheet setup" :disabled="locked">
        <span class="eyebrow">01　这次想探索什么？</span>
        <div class="segments">
          <button v-for="o in scenes.options" :key="o.id" :aria-pressed="o.id===scenario"
            @click="scenario=o.id">{{o.name}}</button>
        </div>
        <p>{{scenes.options.find(o=>o.id===scenario)?.description}}</p>
        <p class="note" v-if="save.profile && summary(save.profile)">你确认的补充 · {{summary(save.profile)}}</p>
        <button class="link" @click="rememberSetup();emit('profile')">{{save.profile?'修改补充信息':'补充起点信息'}}</button>
        <DirectionEditor v-if="scenario" :scenes="scenes" :scene="scenario" :origin="origin" v-model="directions"
          v-model:life="life" @toggle="toggleRoutes" @loading="drafting=$event"/>
      </fieldset>
      <fieldset class="sheet setup" :disabled="locked">
        <span class="eyebrow">02　这次推演的条件</span>
        <p v-if="save.profile?.hours">你确认的时间 · 每周 {{save.profile.hours}} 小时</p>
        <label v-else>假设每周可投入
          <select v-model.number="conditions.weeklyHours" aria-label="每周可投入">
            <option v-for="h in 40" :key="h" :value="h">{{h}} 小时</option>
          </select>
        </label>
        <label><input type="checkbox" v-model="conditions.allowCosts">允许使用工具或资料（模拟点数）</label>
        <label><input type="checkbox" v-model="conditions.allowContacts">允许遇见新的虚构同伴</label>
        <small>不勾选也能走完整条路。使用工具需要每周至少 4 小时、当月可用至少 8 小时，不扣实际金额。</small>
        <LifeSetup v-model="life" :directions="directions" :weekly="conditions.weeklyHours"/>
        <div class="actions">
          <button class="primary" @click="play">开始推演 <ArrowRight/></button>
          <button @click="advance(1)">推进一个月</button>
        </div>
        <button class="line-button" @click="advance(12)">推进至第 1 年末 <ArrowRight/></button>
        <button class="line-button" v-if="automatic && years>1" @click="advance(horizon)">自动推演到终点 <ArrowRight/></button>
      </fieldset>
    </div>
    <component :is="inStory?ScenePlayback:Playback" v-if="data && path" :origin="origin"
        v-bind="inStory?{preview,error}:{}"
        v-on="inStory?{settings:preferences,editHours,timeline:()=>changeView(false),leave:()=>emit('leave'),samples:()=>emit('samples'),navigate:go,restart,toEnd}:{}" :key="path.id" :path="path" :data="data" :playing="playing" :busy="busy"
        @answer="decide" @step="advance" @play="play" @pause="pause" @fork="go('fork',$event)">
      <template #finish>
        <button v-if="data.events.some(e=>e.decision)" class="primary" :disabled="busy" @click="go('fork')">如果当时，换个选择 <ArrowRight/></button>
        <button v-if="preview" class="link" :disabled="busy" aria-haspopup="dialog" @click="emit('samples')">换个场景</button>
        <button v-if="!preview && years<maxYears" class="link" :disabled="busy" @click="anotherYear">再走一年 <ArrowRight/></button>
        <button v-if="!preview" class="link" @click="go('letters')">读一封来自未来的信</button>
      </template>
      <template #extra>
        <details ref="schedule" class="intervene" v-if="!done && !data.pending" @toggle="($event.target as HTMLDetailsElement).open && pause()">
          <summary>下个月起，时间安排变了</summary>
          <label>调整每周时间
            <select v-model.number="hours" :disabled="locked">
              <option v-for="h in 40" :key="h" :value="h">{{h}} 小时</option>
            </select>
          </label>
          <small v-if="freeHours(hours,path.life)<=0" role="status">{{freeHours(40,path.life)>0?'每周至少安排 '+(1-freeHours(0,path.life))+' 小时，才能在预留时间之外开始行动。':'每周已预留至少 40 小时，这段时间里计划会暂停。'}}</small>
          <small v-else>影响接下来的可用时间，已发生的月份保持不变。</small>
          <button class="link" :disabled="locked || hours===last?.after.weeklyHours" @click="adjustHours">按新安排推进一个月 →</button>
        </details>
      </template>
    </component>
    </template>
    <Teleport v-if="view!=='fork'" :key="String(inStory)" to="#story-tools" :disabled="!inStory">
    <div class="disclaimer"><GitFork/> 推演是根据条件生成的虚构经历。可以改变决定，人生没有总分。</div>
    <Vault v-if="!preview && (!ready || customizing)" :save="save" :events="data?.events" :disabled="locked" @pause="playing && pause()"/>
    <div v-if="!preview" class="actions manage">
      <button :disabled="locked" @click="rememberSetup();emit('home')">返回列车首页</button>
      <button v-if="!ready || customizing" :disabled="locked" @click="emit('edit')">修改起点</button>
      <button v-if="!ready || customizing" :disabled="locked" @click="emit('erase')">删除档案</button>
    </div>
    </Teleport>
  </section>
</template>
