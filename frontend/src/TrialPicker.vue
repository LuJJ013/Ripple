<script setup lang="ts">
import {computed,ref} from 'vue'
import {ArrowLeft,ArrowRight,X} from '@lucide/vue'
import ScenePhoto from './ScenePhoto.vue'
import {trials,type TrialId} from './trials'

const props=defineProps<{active:TrialId;busy:boolean;error:string}>()
defineEmits<{pick:[id:TrialId];dismiss:[]}>()
const dialog=ref<HTMLDialogElement>()
const page=ref(0)
const visible=ref(false)
const count=Math.ceil(trials.length/3)
const selection=computed(()=>trials.slice(3*page.value,3*page.value+3))
function show(){
  page.value=props.active==='coast'?0:Math.floor(trials.findIndex(t=>t.id===props.active)/3)
  visible.value=true
  dialog.value?.showModal()
}
function close(){dialog.value?.close()}
defineExpose({show,close})
</script>

<template>
  <dialog ref="dialog" class="samples" aria-label="换个场景" :aria-busy="busy" @close="visible=false;$emit('dismiss')">
    <div class="heading">
      <h2>想试哪一种生活？</h2>
      <button aria-label="返回这次试玩" @click="close"><X/></button>
    </div>
    <p>做一次选择，看看一年后的自己。换场景会重新试玩。</p>
    <div v-if="visible" class="prints" :key="page">
      <button v-for="t in selection" :key="t.id" :disabled="busy" :aria-label="t.name" :data-trial="t.id"
        @click="$emit('pick',t.id)">
        <span class="frame"><ScenePhoto :photo="t.photo" aria-hidden="true"/></span>
        <span class="caption">{{t.name}}<small v-if="active===t.id">再玩一次</small></span>
      </button>
    </div>
    <div class="turn">
      <button :disabled="busy" @click="page=(page+count-1)%count"><ArrowLeft/>上一组</button>
      <span role="status">{{busy?'准备中…':(page+1)+' / '+count}}</span>
      <button :disabled="busy" @click="page=(page+1)%count">再看三幕<ArrowRight/></button>
    </div>
    <p v-if="error" role="alert">{{error}}</p>
  </dialog>
</template>

<style scoped>
.samples{color:#fff9ef;width:min(880px,90vw);max-width:none;max-height:94dvh;padding:12px 18px;background:transparent;border:0;overscroll-behavior:contain}
.samples::backdrop{background:#15110cba;backdrop-filter:blur(18px)}
.heading,.turn{display:flex;align-items:center;justify-content:space-between}
.heading h2{font:400 clamp(23px,3vw,34px)/1.5 STSong,SimSun,serif;letter-spacing:.05em;margin:0}
.heading button,.turn button{min-height:44px;min-width:44px;justify-content:center}
.heading svg{width:22px;height:22px}
.samples p{font-size:14px;color:#e9e1d4;margin:6px 0 0;text-wrap:pretty}
.samples [role=alert]{color:#ffd4ab}
.prints{display:grid;grid-template-columns:repeat(3,1fr);gap:clamp(15px,3vw,32px);margin:clamp(24px,6dvh,68px) 0}
.prints button{display:block;min-width:0;background:#f9f4e8;box-shadow:0 12px 20px #140f0840;padding:10px 10px 0;color:#302818;rotate:-2deg;transition:transform .22s}
.prints button:nth-child(2){rotate:1.5deg}
.prints button:last-child{rotate:-.75deg}
.frame{position:relative;display:block;aspect-ratio:1.32;background:#ddd1b9}
.caption{display:flex;align-items:center;justify-content:center;gap:7px;font:400 clamp(16px,1.6vw,20px)/1.5 STSong,SimSun,serif;padding:14px 0}
.caption small{font:12px/1.4 "Microsoft YaHei",sans-serif;color:#815532}
.turn{font-size:14px}
.turn span{letter-spacing:.15em;color:#ded3c5;font-family:Georgia,serif}
.samples button:focus-visible{outline:2px solid #ffe1a4;outline-offset:5px}
@media(hover:hover) and (prefers-reduced-motion:no-preference){
 .prints button:enabled:is(:hover,:focus-visible){transform:translateY(-6px) scale(1.03)}
}
@media(prefers-reduced-motion:reduce){.prints button{transition:none}}
@media(max-width:680px){
 .samples{width:min(96vw,440px);padding:10px 14px}
 .samples p{font-size:13px}
 .prints{grid-template-columns:1fr;gap:14px;margin:24px 0 15px}
 .prints button{display:flex;padding:6px;gap:0;rotate:-1deg}
 .prints button:nth-child(2){rotate:1deg}
 .frame{flex:none;width:40%;aspect-ratio:1.6}
 .caption{flex:1;flex-direction:column;gap:1px;padding:0}
}
@media(max-height:480px) and (min-width:681px){
 .prints{margin:14px 0}
 .frame{aspect-ratio:2}
 .caption{padding:6px 0}
}
</style>
