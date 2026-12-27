<script setup lang="ts">
import {computed,ref,watch} from 'vue'
import {ArrowRight,GitFork} from '@lucide/vue'
import type {Save} from './archive'
import {maxYears} from './archive'
import {usePlay} from './usePlay'
import {summary} from './profile'
import Playback from './Playback.vue'
import './game.css'

const props=defineProps<{save:Save}>()
const emit=defineEmits<{update:[save:Save];edit:[];erase:[];profile:[]}>()
const {path,data,years,scenario,scenes,conditions,speed,automatic,done,through,horizon,delay,
  playing,busy,error,setup,advance,play,pause,settings}=usePlay(()=>props.save,s=>emit('update',s))
const origin=props.save.origin
const last=computed(()=>data.value?.events.at(-1))
const subject=Array.from(origin.wish || origin.question || origin.present || '从眼下的一件小事开始')
const focus=subject.length>48 ? subject.slice(0,48).join('')+'…' : subject.join('')
const locked=computed(()=>busy.value || playing.value)
const hours=ref(4)
watch(last,m=>{if(m) hours.value=m.after.weeklyHours})
</script>

<template>
  <section class="game">
    <div class="spread heading">
      <div>
        <div class="kicker">{{path?path.name+'　/　第 '+Math.ceil(through/12)+' 年':'出发之前　/　'+save.date}}</div>
        <h1>{{focus}}</h1>
      </div>
      <details class="profile-card">
        <summary>起点档案</summary>
        <div class="sheet">
          <p v-if="origin.age">{{origin.age}} 岁</p>
          <p v-if="origin.present">{{origin.present}}</p>
          <p v-if="origin.wish">{{origin.wish}}</p>
          <p v-if="origin.question">{{origin.question}}</p>
          <p v-if="save.profile && summary(save.profile)">确认的补充 · {{summary(save.profile)}}</p>
          <p v-if="path" class="note">开始时每周 {{path.conditions.weeklyHours}} 小时 · {{path.conditions.allowCosts?'允许额外开支':'不额外花钱'}} · {{path.conditions.allowContacts?'可结识虚构同伴':'不新增同伴'}}</p>
        </div>
      </details>
    </div>
    <p v-if="error" class="error" role="alert">{{error}}</p>
    <button class="link" v-if="!busy && !data && !scenes" @click="setup">重新连接</button>
    <p v-if="busy && !data && !scenes" role="status">正在读取起点与进度…</p>
    <div v-if="data" class="progress">
      <div class="spread">
        <span>{{through}} / {{horizon}} 个月 <span v-if="origin.age">· 约 {{Number(origin.age)+Math.floor(through/12)}} 岁</span></span>
        <span>{{done?'推演结束':data.pending?'等待选择':playing?'每 '+delay/1000+' 秒推进一月':'已自动保存'}}</span>
      </div>
      <progress :value="through" :max="horizon" aria-label="推演进度"/>
    </div>
    <div class="toolbar" v-if="data || scenes">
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

    <div class="stage-grid" v-if="!path && scenes">
      <fieldset class="sheet setup" :disabled="busy">
        <span class="eyebrow">01　这次想探索什么？</span>
        <div class="segments">
          <button v-for="o in scenes.options" :key="o.id" :aria-pressed="o.id===scenario"
            @click="scenario=o.id">{{o.name}}</button>
        </div>
        <p>{{scenes.options.find(o=>o.id===scenario)?.description}}</p>
        <p class="note" v-if="save.profile && summary(save.profile)">你确认的补充 · {{summary(save.profile)}}</p>
        <button class="link" @click="emit('profile')">{{save.profile?'修改补充信息':'补充起点信息'}}</button>
      </fieldset>
      <fieldset class="sheet setup" :disabled="busy">
        <span class="eyebrow">02　这次推演的条件</span>
        <p v-if="save.profile?.hours">你确认的时间 · 每周 {{save.profile.hours}} 小时</p>
        <label v-else>假设每周可投入
          <select v-model.number="conditions.weeklyHours" aria-label="每周可投入">
            <option v-for="h in 40" :key="h" :value="h">{{h}} 小时</option>
          </select>
        </label>
        <label><input type="checkbox" v-model="conditions.allowCosts">允许额外开支（模拟预算）</label>
        <label><input type="checkbox" v-model="conditions.allowContacts">允许遇见新的虚构同伴</label>
        <small>不勾选也可以走完整条路。每周至少 4 小时才会出现付费选项。</small>
        <div class="actions">
          <button class="primary" @click="play">开始推演 <ArrowRight/></button>
          <button @click="advance(1)">推进一个月</button>
        </div>
        <button class="line-button" @click="advance(12)">推进至第 1 年末 <ArrowRight/></button>
        <button class="line-button" v-if="automatic && years>1" @click="advance(horizon)">自动推演到终点 <ArrowRight/></button>
      </fieldset>
    </div>
    <Playback v-if="data && path" :path="path" :data="data" :playing="playing" :busy="busy"
        @answer="advance(through+1,$event)" @step="advance" @play="play" @pause="pause">
      <template #extra>
        <details class="intervene" v-if="!done && !data.pending" @toggle="($event.target as HTMLDetailsElement).open && pause()">
          <summary>下个月起，时间安排变了</summary>
          <label>调整每周时间
            <select v-model.number="hours" :disabled="locked">
              <option v-for="h in 40" :key="h" :value="h">{{h}} 小时</option>
            </select>
          </label>
          <small>影响接下来的可用时间，已发生的月份保持不变。</small>
          <button class="link" :disabled="locked || hours===last?.after.weeklyHours" @click="advance(through+1,undefined,hours)">按新安排推进一个月 →</button>
        </details>
      </template>
    </Playback>
    <div class="disclaimer"><GitFork/> 推演是根据条件生成的虚构经历。可以改变决定，人生没有总分。</div>
    <div class="actions manage">
      <button :disabled="locked" @click="emit('edit')">修改起点</button>
      <button :disabled="locked" @click="emit('erase')">删除档案</button>
    </div>
  </section>
</template>
