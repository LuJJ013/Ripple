<script setup lang="ts">
import {computed,onUnmounted,ref,watch} from 'vue'
import {Sparkles} from '@lucide/vue'
import type {Decision,Moment} from './path'

const props=defineProps<{decision:Decision;events:Moment[];busy:boolean}>()
const emit=defineEmits<{answer:[id:string]}>()
type Proposal={scene:string;optionId:string|null;ai:boolean}
const text=ref('')
const proposal=ref<Proposal>()
const mode=ref<'local'|'ai'>()
const notice=ref('')
const payload=computed(()=>{
  const {month,context,prompt,options}=props.decision
  return {
    decision:{month,context,prompt,options:options.map(({id,label,tradeoff})=>({id,label,tradeoff}))},
    recent:props.events.slice(-2).map(({month,title})=>({month,title})),
    text:text.value.trim()
  }
})
const candidate=computed(()=>props.decision.options.find(o=>o.id===proposal.value?.optionId))
let controller:AbortController|undefined
function clear(){
  controller?.abort()
  controller=undefined
  mode.value=undefined
  notice.value=''
  proposal.value=undefined
}
watch(text,clear)
watch(()=>props.decision,()=>{clear();text.value=''})
onUnmounted(clear)
function keydown(event:KeyboardEvent){
  if(event.key!=='Enter' || event.shiftKey || event.isComposing || event.keyCode===229) return
  event.preventDefault()
  if(!event.repeat) draft(false)
}
async function draft(ai:boolean){
  if(props.busy || mode.value || (!ai && !text.value.trim())) return
  clear()
  mode.value=ai?'ai':'local'
  controller=new AbortController()
  const signal=controller.signal
  const timeout=window.setTimeout(()=>{
    if(signal.aborted) return
    clear()
    notice.value='等待超时。可以重新在本机匹配，或直接选择上方行动。'
  },35000)
  try{
    const response=await fetch('/api/origin/action',{method:'POST',signal,
      headers:{'Content-Type':'application/json'},body:JSON.stringify({...payload.value,ai})})
    if(!response.ok) throw new Error()
    const result=await response.json() as Proposal
    if(signal.aborted) return
    if(typeof result?.scene!=='string' || !result.scene.trim() || typeof result.ai!=='boolean' ||
       (!ai && result.ai) || (result.optionId!==null && (!payload.value.text ||
       !props.decision.options.some(o=>o.id===result.optionId)))) throw new Error()
    proposal.value=result
    if(ai && !result.ai) notice.value='这次使用本机提示。可能未配置 AI、内容涉及隐私，或 AI 没有返回可用结果。'
  }catch{
    if(!signal.aborted) notice.value='暂时无法理解这段话。原来的选项仍然可用。'
  }finally{
    window.clearTimeout(timeout)
    if(!signal.aborted){
      mode.value=undefined
      controller=undefined
    }
  }
}
function confirm(){
  if(candidate.value && !props.busy && !mode.value) emit('answer',candidate.value.id)
}
</script>

<template>
  <details class="free-action">
      <summary>我想自己写个行动</summary>
      <small>把想法匹配到这次可用的行动。确认后只记录选项，原话和设想不会写入档案。</small>
      <textarea v-model="text" rows="2" maxlength="180" aria-label="我想怎么做" autocomplete="off" spellcheck="false" @keydown="keydown"
        :placeholder="decision.options.some(o=>o.id==='A')?'例如，我想走方向 B':'例如，我想先休息一阵'"
        :disabled="busy || !!mode"></textarea>
      <button type="button" class="link" :disabled="busy || !!mode || !text.trim()" @click="draft(false)">
        {{mode==='local'?'正在匹配…':'在本机匹配行动'}}
      </button>
    <details class="share">
      <summary>AI 情境与意图匹配 · 可选</summary>
      <small>点击下方 AI 按钮才会尝试将以下内容发给 DeepSeek。请先移除个人信息。也可以留空行动，只看可能遇到的情境。</small>
      <p>第 {{payload.decision.month}} 个月 · {{payload.decision.context}}</p>
      <p>{{payload.decision.prompt}}</p>
      <p v-for="o in payload.decision.options" :key="o.id">{{o.id}} · {{o.label}} · {{o.tradeoff}}</p>
      <p v-for="m in payload.recent" :key="m.month">第 {{m.month}} 个月 · {{m.title}}</p>
      <p>我的想法 · {{payload.text || '留空'}}</p>
      <button type="button" class="link" :disabled="busy || !!mode" @click="draft(true)">
        <Sparkles/>{{mode==='ai'?'正在构思…':'请 AI 描写当月情境'}}
      </button>
    </details>
    <button v-if="mode" type="button" class="waiting" @click="clear">
      <small>{{mode==='ai'?'正在构思…':'正在匹配…'}}</small>取消等待
    </button>
    <div role="status">
      <small v-if="notice">{{notice}}</small>
      <template v-if="proposal">
        <p>{{proposal.ai?'AI 设想':'本机提示'}} · {{proposal.scene}}</p>
        <template v-if="candidate">
          <strong>对应行动 · {{candidate.label}}</strong>
          <small>{{candidate.tradeoff}}</small>
          <button type="button" class="primary" :disabled="busy || !!mode" @click="confirm">确认采用这个行动</button>
        </template>
        <small v-else-if="text.trim()">没找到明确对应的行动。请只写一件想做的事，或直接选上方按钮。</small>
      </template>
    </div>
  </details>
</template>

<style scoped>
.free-action{margin-top:8px;padding-top:8px;border-top:1px solid var(--line);overflow-wrap:anywhere}
.free-action .share{font-size:13px;margin:4px 0 10px}
.free-action textarea{padding:10px 12px;margin:10px 0 0;border:1px solid var(--line);border-radius:10px;background:#10162b99;line-height:1.6}
.free-action textarea:focus{border-color:var(--gold)}
.free-action strong{font-weight:500;color:var(--gold)}
.free-action .primary{margin-top:12px;font-size:14px;padding:10px 16px}
.game .free-action [role=status] p{color:#edf0ff;font-size:15px}
</style>
