<script setup lang="ts">
import {onUnmounted,ref,watch} from 'vue'
import {validDirections,type Directions,type LifeConfig,type Scene,type Scenes} from './path'
import type {Origin} from './archive'

const props=defineProps<{scenes:Scenes;scene:Scene;origin:Origin}>()
const directions=defineModel<Directions>()
const life=defineModel<LifeConfig>('life',{required:true})
const emit=defineEmits<{loading:[value:boolean];toggle:[reset:boolean]}>()
const sides=['a','b'] as const
const note=ref('')
const pending=ref(false)
let controller:AbortController|undefined
function toggle(reset=false){
  emit('toggle',reset)
  note.value=''
}
watch(()=>props.scene,()=>note.value='')

async function draft(){
  if(pending.value) return
  controller=new AbortController()
  pending.value=true
  emit('loading',true)
  note.value=''
  try{
    const {wish,question}=props.origin
    const res=await fetch('/api/origin/directions',{method:'POST',signal:controller.signal,
      headers:{'Content-Type':'application/json'},body:JSON.stringify({wish,question,scenario:props.scene})})
    if(!res.ok) throw new Error()
    const d=await res.json()
    if(!validDirections(d)) throw new Error()
    directions.value=d
    note.value='AI 草稿已填入。情景沿用之前的设置，请核对两边的情景、行动与目标。'
  }catch{
    note.value='AI 未配置、暂时不可用或格式不符，原内容已保留，可以直接修改。'
  }finally{
    pending.value=false
    emit('loading',false)
  }
}
onUnmounted(()=>controller?.abort())
</script>

<template>
  <div class="directions">
    <label><input type="checkbox" :checked="!!directions" @change="toggle()" :disabled="pending">我在两条路之间犹豫</label>
    <template v-if="directions">
      <small>第 2 个月做决定，每个新年度可以换方向。请核对两条路的情景，它会影响后续事件。改名不会自动更换情景。</small>
      <template v-if="origin.wish || origin.question">
        <button class="link" type="button" :disabled="pending" @click="draft">{{pending?'正在起草…':'让 AI 起草两条路'}}</button>
        <small>点击后将「在意的事」「心里的问号」和情景类别发给 DeepSeek。成功后会替换下方草稿。</small>
      </template>
      <p v-if="note" role="status">{{note}}</p>
      <div v-for="key in sides" :key="key" class="route">
        <div class="name">
          <b>{{key.toUpperCase()}}</b>
          <input v-model="directions[key].name" :disabled="pending" maxlength="32" :aria-label="'方向 '+key.toUpperCase()"/>
        </div>
        <div class="category">
          <label>情景
            <select v-model="life[key]" :disabled="pending" :aria-label="key.toUpperCase()+' 的情景'">
              <option v-for="o in scenes.options" :key="o.id" :value="o.id">{{o.name}}</option>
            </select>
          </label>
          <label>节奏
            <select v-model="directions[key].pace" :disabled="pending" :aria-label="key+' 的投入节奏'">
              <option value="FOCUSED">集中投入</option>
              <option value="FLEXIBLE">灵活投入</option>
            </select>
          </label>
        </div>
        <details>
          <summary>核对活动与阶段目标</summary>
          <small>日常做什么</small>
          <input v-for="n in 3" :key="'t'+n" :aria-label="key+' 活动 '+n" v-model="directions[key].tasks[n-1]" maxlength="64" :disabled="pending"/>
          <small>想依次做到什么</small>
          <input v-for="n in 3" :key="'g'+n" :aria-label="key+' 目标 '+n" v-model="directions[key].goals[n-1]" maxlength="64" :disabled="pending"/>
        </details>
      </div>
      <button class="link" :disabled="pending" @click="toggle(true)">恢复本机示例</button>
    </template>
    <small v-else>打开后可自己填写两种方向和各自的活动、投入节奏与目标。</small>
  </div>
</template>

<style scoped>
.directions{margin-top:14px;border-top:1px solid var(--line)}
.game .directions label{margin:12px 0 4px}
.route{border-top:1px solid var(--line);margin-top:12px;padding-top:12px}
.name,.category{display:flex;align-items:center;gap:12px}
.name b{color:var(--gold);font:italic 21px Georgia,serif}
.category{flex-wrap:wrap;gap:4px 12px;margin:10px 0 0}
.game .category label{margin:0;color:var(--muted);font-size:13px;gap:6px}
.category select{padding:5px 6px;max-width:100%}
.directions input:not([type=checkbox]){min-width:0;font-size:14px;background:var(--input);border-radius:6px;padding:8px}
.directions input:focus{outline:1px solid var(--gold)}
.directions summary{font-size:13px}
.directions details input,.directions details small{margin:6px 0}
</style>
