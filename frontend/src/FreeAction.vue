<script setup lang="ts">
import {computed,onUnmounted,ref,watch} from 'vue'
import {ArrowUp,CirclePlus,Sparkles,X} from '@lucide/vue'
import type {Decision,Moment} from './path'

const props=defineProps<{decision:Decision;events:Moment[];busy:boolean;chat?:boolean}>()
const emit=defineEmits<{answer:[id:string]}>()
type Proposal={scene:string;optionId:string|null;ai:boolean}
const text=ref('')
const proposal=ref<Proposal>()
const mode=ref<'local'|'ai'>()
const notice=ref('')
const showAI=ref(false)
const reply=ref<HTMLTextAreaElement>()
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
watch(()=>props.decision,()=>{clear();text.value='';showAI.value=false})
onUnmounted(clear)
function keydown(event:KeyboardEvent){
  if(event.key!=='Enter' || event.shiftKey || event.isComposing || event.keyCode===229) return
  event.preventDefault()
  if(!event.repeat) draft(false)
}
function dismiss(){
  clear()
  showAI.value=false
  reply.value?.focus()
}
async function draft(ai:boolean){
  if(props.busy || mode.value || (!ai && !text.value.trim())) return
  clear()
  showAI.value=false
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
  <component :is="chat?'div':'details'" class="free-action" :class="{'chat-reply':chat}" @keydown.esc="chat && dismiss()">
    <div v-if="chat" class="reply-bar">
      <button class="spark" type="button" :aria-expanded="showAI" :disabled="busy || !!mode"
        aria-label="预览 AI 情境与意图匹配" title="预览发送给 AI 的内容" @click="clear();showAI=!showAI">
        <CirclePlus aria-hidden="true"/>
      </button>
      <textarea ref="reply" v-model="text" rows="1" maxlength="180" enterkeyhint="send" aria-label="我想怎么做"
        placeholder="写下你想做的事…" autocomplete="off" spellcheck="false" :disabled="busy || !!mode" @keydown="keydown"></textarea>
      <button type="button" class="send" :disabled="busy || !!mode || !text.trim()" aria-label="在本机匹配行动"
        title="在本机匹配行动，确认后再推进" @click="draft(false)"><ArrowUp aria-hidden="true"/></button>
    </div>
    <template v-else>
      <summary>我想自己写个行动</summary>
      <small>把想法匹配到这次可用的行动。确认后只记录选项，原话和设想不会写入档案。</small>
      <textarea v-model="text" rows="2" maxlength="180" aria-label="我想怎么做" autocomplete="off" spellcheck="false"
        :placeholder="decision.options.some(o=>o.id==='A')?'例如，我想走方向 B':'例如，我想先休息一阵'"
        :disabled="busy || !!mode"></textarea>
      <button type="button" class="link" :disabled="busy || !!mode || !text.trim()" @click="draft(false)">
        {{mode==='local'?'正在匹配…':'在本机匹配行动'}}
      </button>
    </template>
    <component :is="chat?'div':'details'" v-if="!chat || showAI" class="share">
      <summary v-if="!chat">AI 情境与意图匹配 · 可选</summary>
      <button v-else type="button" class="dismiss" aria-label="关闭 AI 预览" @click="dismiss"><X/></button>
      <small>点击下方 AI 按钮才会尝试将以下内容发给 DeepSeek。请先移除个人信息。也可以留空行动，只看可能遇到的情境。</small>
      <p>第 {{payload.decision.month}} 个月 · {{payload.decision.context}}</p>
      <p>{{payload.decision.prompt}}</p>
      <p v-for="o in payload.decision.options" :key="o.id">{{o.id}} · {{o.label}} · {{o.tradeoff}}</p>
      <p v-for="m in payload.recent" :key="m.month">第 {{m.month}} 个月 · {{m.title}}</p>
      <p>我的想法 · {{payload.text || '留空'}}</p>
      <button type="button" class="link" :disabled="busy || !!mode" @click="draft(true)">
        <Sparkles/>{{mode==='ai'?'正在构思…':'请 AI 描写当月情境'}}
      </button>
    </component>
    <button v-if="mode" type="button" class="waiting" @click="clear">
      <small v-if="chat">{{mode==='ai'?'正在构思…':'正在匹配…'}}</small>取消等待
    </button>
    <div role="status">
      <button v-if="chat && (proposal || notice)" type="button" class="dismiss" aria-label="收起行动提示" @click="dismiss"><X/></button>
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
  </component>
</template>

<style scoped>
.free-action{margin-top:8px;padding-top:8px;border-top:1px solid var(--line);overflow-wrap:anywhere}
.free-action .share{font-size:13px;margin:4px 0 10px}
.free-action textarea{padding:10px 12px;margin:10px 0 0;border:1px solid var(--line);border-radius:10px;background:#10162b99;line-height:1.6}
.free-action textarea:focus{border-color:var(--gold)}
.free-action strong{font-weight:500;color:var(--gold)}
.free-action .primary{margin-top:12px;font-size:14px;padding:10px 16px}
.game .free-action [role=status] p{color:#edf0ff;font-size:15px}
.chat-reply{margin:0;padding:0;border:0;display:flex;flex-direction:column;min-width:0}
.reply-bar{order:1;display:flex;gap:6px;align-items:flex-end;padding:5px;border:1px solid #dde1d9;border-radius:25px;background:#fff;transition:border-color .16s}
.reply-bar:focus-within{border-color:#97b6a2}
.reply-bar textarea{field-sizing:content;flex:1;min-width:0;min-height:38px;max-height:90px;line-height:22px;padding:8px 0;border:0;margin:0;background:none;resize:none;color:#202c23}
.reply-bar textarea::placeholder{color:#747c75}
.reply-bar button,.chat-reply .dismiss{display:grid;place-items:center;width:38px;height:38px;flex:none;padding:0;border-radius:50%}
.reply-bar button svg{width:20px;height:20px}
.reply-bar .spark{color:#5a695f}
.reply-bar .spark[aria-expanded=true],.reply-bar .spark:hover{background:#dfeddf;color:var(--accent)}
.game .reply-bar .send,.game .chat-reply .primary{background:#36694f;color:white}
.reply-bar .send svg{stroke-width:2.4}
.game .reply-bar .send:hover:enabled,.game .chat-reply .primary:hover:enabled{background:#234832;color:white}
.chat-reply .share,.chat-reply [role=status]:not(:empty){margin:0 0 8px;padding:12px 14px;max-height:min(250px,33dvh);overflow:auto;overscroll-behavior:contain;background:#edf1ea;border-radius:16px}
.chat-reply .dismiss{float:right;width:30px;height:30px;margin:-4px -4px 4px 8px;color:var(--soft)}
.game .chat-reply small,.game .chat-reply .share p,.game .chat-reply [role=status] p{color:#495c4d}
.chat-reply .waiting,.chat-reply strong,.game .chat-reply .share .link{color:var(--accent)}
.chat-reply .share p,.chat-reply [role=status] p{margin:4px 0}
.chat-reply .primary{margin:8px 0 0;padding:8px 14px}
</style>
