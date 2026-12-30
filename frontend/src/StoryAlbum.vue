<script setup lang="ts">
import {computed,ref} from 'vue'
import {ArrowRight,Download,RotateCcw,X} from '@lucide/vue'
import {albumImage,makeAlbum} from './album'
import type {Origin} from './archive'
import type {Moment,Path} from './path'
import ScenePhoto from './ScenePhoto.vue'

const props=defineProps<{path:Path;events:Moment[];origin:Origin;busy:boolean;preview?:boolean}>()
const emit=defineEmits<{fork:[month:number];restart:[]}>()
const prints=computed(()=>makeAlbum(props.path,props.events,props.origin))
const viewer=ref<HTMLDialogElement>()
const exporting=ref(false)
const error=ref(false)
function open(){
  error.value=false
  viewer.value?.showModal()
  viewer.value?.scrollTo(0,0)
}
function change(month:number){
  viewer.value?.close()
  emit('fork',month)
}
async function save(){
  if(exporting.value) return
  exporting.value=true
  error.value=false
  try{
    const blob=await albumImage(prints.value,props.path.years)
    const href=URL.createObjectURL(blob)
    const download=document.createElement('a')
    download.href=href
    download.download='WhatIf-这一路-'+props.path.years+'年.png'
    download.click()
    setTimeout(()=>URL.revokeObjectURL(href),10000)
  }catch{error.value=true}
  finally{exporting.value=false}
}
</script>

<template>
  <button class="album-cover" aria-haspopup="dialog" aria-label="翻开这一路" :disabled="busy" @click="open">
    <span class="stack" aria-hidden="true">
      <span v-for="item in prints" :key="item.month" class="snapshot">
        <ScenePhoto :photo="item.photo==='marked'?'keys':item.photo"/>
      </span>
    </span>
    <span>翻开这一路 <ArrowRight/></span>
  </button>
  <dialog class="album" ref="viewer" aria-label="这一路的相册" @click.self="viewer?.close()">
    <div class="album-head">
      <div>
        <small>WhatIf　 /　 {{path.years}} 年之后</small>
        <h2>这一路，留下了什么？</h2>
      </div>
      <button aria-label="合上相册" @click="viewer?.close()"><X/></button>
    </div>
    <div class="prints">
      <article v-for="item in prints" :key="item.month" :data-print-month="item.month">
        <div class="snapshot"><ScenePhoto :photo="item.photo"
          :style="{scale:item.zoom,transformOrigin:item.x*100+'% '+item.y*100+'%'}"/></div>
        <small>{{item.date}}　·　{{item.heading}}</small>
        <p>{{item.caption}}</p>
        <button v-if="item.choiceMonth" :disabled="busy" @click="change(item.choiceMonth)">
          <RotateCcw/> 回到第 {{item.choiceMonth}} 个月改选
        </button>
      </article>
    </div>
    <div class="keepsake">
      <button class="export" :disabled="exporting" @click="save"><Download/>{{exporting?'正在整理…':'保存照片长图'}}</button>
      <button v-if="!preview" :disabled="busy || exporting" @click="viewer?.close();emit('restart')">保留故事，开始新的一程 <ArrowRight/></button>
    </div>
    <small class="notice">长图包含这些照片和文字，可能有你写的内容。只下载到本机，分享前请确认。</small>
    <p v-if="error" role="alert">图片暂时没能保存。可以合上相册，稍后再试。</p>
  </dialog>
</template>

<style scoped>
.album-cover{position:absolute;right:var(--margin);bottom:12%;display:flex;flex-direction:column;gap:26px;color:#fff6e5;text-shadow:0 2px 8px #150f09;font-size:16px;letter-spacing:.1em}
.album-cover>span:last-child{display:flex;align-items:center;gap:8px}
.stack{position:relative;width:min(19vw,33dvh);aspect-ratio:1.5}
.snapshot{display:block;position:relative;aspect-ratio:1672/941;overflow:hidden}
.stack .snapshot{position:absolute;inset:0;aspect-ratio:auto;background:#f7f1e4;box-shadow:0 4px 15px #17100763;rotate:-10deg;transform-origin:55% 90%}
.stack .snapshot>.photo{inset:5% 4% 13%}
.stack .snapshot:nth-child(2){rotate:11deg}
.stack .snapshot:last-child{rotate:2deg}
.album{width:min(94vw,1130px);max-width:none;padding:clamp(18px,3vw,42px);max-height:90dvh;overscroll-behavior:contain;border:0;background:#f2eee5;color:#302b21;text-shadow:none;border-radius:6px;box-shadow:0 20px 70px #1a130961}
.album::backdrop{background:#110e09ba;backdrop-filter:blur(9px)}
.album-head,.keepsake{display:flex;align-items:center;justify-content:space-between;gap:14px}
.album-head button{width:44px;height:44px;justify-content:center;border-radius:50%;background:#24190a0d}
.album-head button svg{width:22px;height:22px}
.album small{display:block;color:#796346;letter-spacing:.065em;font-size:13px}
.album h2{font:400 clamp(23px,2.4vw,35px)/1.45 STSong,SimSun,serif;letter-spacing:.05em;margin:6px 0 0}
.prints{display:grid;grid-template-columns:repeat(3,minmax(0,1fr));gap:clamp(12px,1.7vw,24px);margin:24px 0}
.prints article{padding:12px;display:flex;flex-direction:column;background:#fffdf7;box-shadow:0 3px 12px #51381315}
.prints article small{margin:16px 5px 0}
.prints p{font:400 clamp(16px,1.4vw,19px)/1.7 STSong,SimSun,serif;margin:8px 5px 18px;overflow-wrap:anywhere}
.album button{font-size:14px;min-height:42px}
.album button:focus-visible{outline:2px solid #98691e;outline-offset:3px}
.prints button{align-self:flex-start;margin:auto 5px 0;color:#755732;font-size:13px;border-top:1px solid #907b5b40}
.prints button svg{width:15px}
.album .export{border-radius:24px;padding:11px 20px;background:#333026;color:#fff9eb}
.album button:hover{color:#a15a1b}
.album .export:hover{background:#5c4a30;color:white}
.album .notice{letter-spacing:.02em;margin-top:10px;font-size:12px}
@media(prefers-reduced-motion:no-preference){
 .stack .snapshot{transition:rotate .4s ease,translate .4s ease}
 .album-cover:is(:hover,:focus-visible) .snapshot:first-child{rotate:-16deg}
 .album-cover:is(:hover,:focus-visible) .snapshot:nth-child(2){rotate:17deg}
 .album-cover:is(:hover,:focus-visible) .snapshot:last-child{translate:0 -8px;rotate:-3deg}
 .album[open] article{animation:develop .44s ease-out backwards}
 .album[open] article:nth-child(2){animation-delay:.07s}
 .album[open] article:nth-child(3){animation-delay:.14s}
 @keyframes develop{from{opacity:.1;translate:0 8px}}
}
@media(max-width:960px),(max-height:540px){
 .album-cover{position:relative;right:auto;bottom:auto;flex-direction:row;align-self:flex-start;margin:0 0 20px;gap:18px;font-size:14px}
 .stack{width:104px}
}
@media(max-width:750px){
 .prints{grid-template-columns:1fr;margin:14px 0}
 .keepsake{flex-wrap:wrap;justify-content:flex-start;gap:6px 16px}
 .album-head{position:sticky;top:-18px;z-index:1;background:#f2eee5;padding:8px 0}
 .album-head button{flex:none}
 .prints p{margin-bottom:9px}
}
@media(max-height:600px){
 .stack{width:68px}
 .album-cover{margin:0 0 8px}
}
</style>
