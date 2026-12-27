<script setup lang="ts">
import {computed,ref,watch} from 'vue'
import {ArrowRight,Clock3,Leaf,Flag,ChevronLeft,ChevronRight} from '@lucide/vue'
import {chosen,type Result,type Path,type Moment} from './path'
import MonthMap from './MonthMap.vue'

const props=defineProps<{data:Result;path:Path;playing:boolean;busy:boolean}>()
const emit=defineEmits<{pause:[];answer:[id:string];step:[through:number];play:[]}>()
const list=computed(()=>props.data.events)
const last=computed(()=>list.value.at(-1)!)
const through=computed(()=>last.value.month)
const done=computed(()=>through.value===props.data.horizon)
const viewed=ref<number>()
const current=computed(()=>list.value[(viewed.value ?? through.value)-1])
const previous=computed(()=>list.value[current.value.month-2]?.after)
const stats=computed(()=>current.value.after)
const pending=computed(()=>props.data.pending)
const yearEnd=computed(()=>(Math.floor(through.value/12)+1)*12)
const decisions=computed(()=>list.value.filter(e=>e.decision))
const history=ref<'all'|'decisions'|'results'>('decisions')
const visible=computed(()=>list.value.filter(e=>history.value==='all' || (history.value==='decisions'? e.decision :
  ['SUCCESS','SETBACK','REVIEW'].includes(e.action))).slice().reverse())
const notes:Record<string,string>={SUCCESS:'跨过一步',SETBACK:'遇到阻力',REVIEW:'年末',REST:'停一停',INTERRUPTED:'意外变动'}
const delta=computed(()=>{
  const from=previous.value
  if(!from) return ''
  const keys=[['energy','精力'],['preparation','准备'],['hoursSpent','投入时间'],['costs','支出']] as const
  return keys.flatMap(([key,name])=>{
    const change=stats.value[key]-from[key]
    return change ? [name+' '+(change>0?'+':'')+change+(key==='hoursSpent'?' 小时':'')] : []
  }).join('　')
})
const historyBox=ref<HTMLElement>()
function inspect(m?:number){
  emit('pause')
  viewed.value=m===through.value?undefined:m
  historyBox.value?.scrollIntoView({block:'nearest'})
}
watch(()=>props.data,()=>viewed.value=undefined)
function label(m:Moment) {
  return m.decision?chosen(m):m.title
}
</script>

<template>
  <div class="stage-grid">
    <div>
      <article class="sheet entry" ref="historyBox" aria-live="polite">
        <div class="spread">
          <span class="eyebrow">{{current.date}}　/　第 {{current.month}} 个月</span>
          <div class="pager">
            <button :disabled="current.month<=1" aria-label="上个月" @click="inspect(current.month-1)"><ChevronLeft/></button>
            <button :disabled="!viewed" aria-label="下个月" @click="inspect(current.month+1)"><ChevronRight/></button>
          </div>
        </div>
        <h2>{{current.title}}</h2>
        <p v-if="stats.direction" class="eyebrow">正在走 · {{stats.direction}}</p>
        <small>{{current.context}}</small>
        <p class="passage">{{current.text}}</p>
        <div class="evidence">
          <b>为什么会这样</b>
          <p>{{current.reason}}</p>
          <button class="link" v-if="current.causeMonth" @click="inspect(current.causeMonth)">
            回看第 {{current.causeMonth}} 个月 · {{list[current.causeMonth-1].title}} ←
          </button>
        </div>
        <p v-if="delta" class="delta">{{delta}}</p>
        <button class="link" v-if="viewed" @click="inspect()">回到当前月份 <ArrowRight/></button>
      </article>
      <div class="metrics">
        <span><Flag/>完成阶段 <strong>{{stats.completed}}</strong></span>
        <span><Clock3/>投入 <strong>{{stats.hoursSpent}}h</strong></span>
        <span><Leaf/>停顿 <strong>{{stats.restMonths}} 月</strong></span>
      </div>
      <details class="stats" @toggle="($event.target as HTMLDetailsElement).open && emit('pause')">
        <summary>第 {{current.month}} 个月的状态</summary>
        <p>下一步 · {{stats.target}}</p>
        <p>精力 {{stats.energy}} / 6　准备度 {{stats.preparation}} / 10　受阻 {{stats.setbacks}} 次</p>
        <p>每周可用 {{stats.weeklyHours}} 小时　额外开支 {{stats.costs}} 点　协作 {{stats.meetings}} 次</p>
        <small>数值仅用于游戏规则。停顿包括主动或被动休息、临时打断，不含年末回顾。</small>
      </details>
    </div>

    <aside>
      <div v-if="pending" class="sheet decision" role="group" aria-label="等待选择">
        <span class="eyebrow">第 {{pending.month}} 个月 · 等你决定</span>
        <p>{{pending.context}}</p>
        <h3>{{pending.prompt}}</h3>
        <button v-for="(opt,i) in pending.options" :key="opt.id" :disabled="busy" @click="emit('answer',opt.id)" class="option">
          <span>{{String.fromCharCode(65+i)}}</span>
          <span>{{opt.label}}<small>{{opt.tradeoff}}</small></span>
        </button>
        <button class="link" :disabled="busy" @click="emit('answer','AUTO')">这次交给人物决定</button>
      </div>
      <div v-else-if="!done" class="sheet controls">
        <span class="eyebrow">{{playing?'时间正在前进':'此刻 · 已暂停'}}</span>
        <h3>接下来，{{last.after.target}}</h3>
        <div class="actions">
          <button class="primary" :disabled="busy && !playing" @click="emit('play')">{{playing?'暂停':'继续推演'}}</button>
          <button :disabled="busy||playing" @click="emit('step',through+1)">推进一个月</button>
        </div>
        <button v-if="!path.automatic" class="line-button" :disabled="busy||playing" @click="emit('step',data.horizon)">跳到下一次选择 <ArrowRight/></button>
        <button class="line-button" :disabled="busy||playing" @click="emit('step',yearEnd)">推进至第 {{yearEnd/12}} 年末 <ArrowRight/></button>
        <button v-if="path.automatic && yearEnd!==data.horizon" class="line-button" :disabled="busy||playing" @click="emit('step',data.horizon)">自动推演到终点 <ArrowRight/></button>
        <small>{{path.automatic?'人物会按已确认的偏好处理关键选择。':'快进遇到决定也会停下，没有新选择时推进到目标月份。'}}</small>
      </div>
      <div v-else class="sheet finish">
        <span class="eyebrow">走过 {{path.years}} 年 · 这条路的结尾</span>
        <h3>{{last.after.completed ? '跨过了 '+last.after.completed+' 个阶段' : '有些事还没等到结果'}}</h3>
        <p v-if="last.after.direction">此刻的方向 · {{last.after.direction}}</p>
        <p>在 {{decisions.length}} 次选择里，你亲自决定了 {{decisions.filter(e=>!e.automatic).length}} 次。投入了 {{last.after.hoursSpent}} 小时，有 {{last.after.restMonths}} 个月暂时停了下来。</p>
        <p v-if="last.after.setbacks">有 {{last.after.setbacks}} 次没达到预期，留下的经验仍会影响接下来的尝试。</p>
        <button v-if="list.some(e=>e.action==='SUCCESS')" class="link" @click="inspect(list.find(e=>e.action==='SUCCESS')!.month)">回看第一次完成阶段 →</button>
        <p>还没走完的下一步是「{{last.after.target}}」。</p>
        <slot name="finish"/>
      </div>
      <slot name="extra"/>
    </aside>
  </div>

  <details class="history" @toggle="($event.target as HTMLDetailsElement).open && emit('pause')">
    <summary>回看这条路 · {{through}} 个月 / {{decisions.length}} 次选择</summary>
    <MonthMap :rows="[{name:path.name,events:list}]" :month="current.month" @select="inspect"/>
    <div class="segments">
      <button @click="history='decisions'" :aria-pressed="history==='decisions'">关键选择</button>
      <button @click="history='results'" :aria-pressed="history==='results'">结果与年末</button>
      <button @click="history='all'" :aria-pressed="history==='all'">全部月份</button>
    </div>
    <p v-if="!visible.length" class="note">还没有这类记录。</p>
    <div class="trail">
      <button v-for="e in visible" :key="e.month" @click="inspect(e.month)">
        <span>{{e.date}}<small>第 {{e.month}} 个月</small></span>
        <span>{{label(e)}}<small>{{e.decision?(e.automatic?'人物决定':'我的选择'):notes[e.action] || e.context}}</small></span>
        <ChevronRight/>
      </button>
    </div>
  </details>
</template>
