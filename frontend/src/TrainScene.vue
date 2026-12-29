<script setup lang="ts">
import {ref,onMounted,onUnmounted,watch} from 'vue'
import {Pause,Play,Volume2,VolumeX,Scan,Minimize2} from '@lucide/vue'
import {prepareWindow,carriageAudio} from './train'

const props=defineProps<{menu:boolean}>()
const canvas=ref<HTMLCanvasElement>()
const camera=ref<HTMLDivElement>()
const reduced=matchMedia('(prefers-reduced-motion: reduce)')
const moving=ref(!reduced.matches)
const ready=ref(false)
const sound=ref(false)
const failed=ref(false)
const gaze=ref(false)
let audio:ReturnType<typeof carriageAudio>|undefined
let draw:Awaited<ReturnType<typeof prepareWindow>>|undefined
let frame=0, last=0, elapsed=0, eye=0, target=0
let disposed=false

function animate(now:number){
  frame=requestAnimationFrame(animate)
  if(!last) last=now
  const dt=(now-last)/1000
  if(dt<.025) return
  last=now
  elapsed+=Math.min(.1,dt)
  eye+=(target-eye)*(1-Math.exp(-dt*4))
  const bounce=Math.sin(elapsed*4)*.6 + Math.cos(elapsed*7)*.24
  camera.value!.style.transform='translate3d('+(-6*eye)+'px,'+bounce+'px,0)'
  draw?.(elapsed,eye)
}
function soundState(){
  audio?.set(sound.value && !document.hidden).catch(()=>{
    if(!disposed){ failed.value=true; sound.value=false }
  })
}
function sync(){
  cancelAnimationFrame(frame)
  last=0
  if(ready.value && moving.value && !document.hidden) frame=requestAnimationFrame(animate)
  soundState()
}
function toggleSound(){
  try{
    audio??=carriageAudio()
    sound.value=!sound.value
    soundState()
  }catch{ failed.value=true }
}
function pointer(e:PointerEvent){ target=e.clientX/innerWidth*2-1 }
function key(e:KeyboardEvent){ if(e.key==='Escape') gaze.value=false }
function motion(){moving.value=!reduced.matches}
watch(moving,sync)
watch(()=>props.menu,()=>{gaze.value=false})
onMounted(async()=>{
  document.addEventListener('visibilitychange',sync)
  window.addEventListener('pointermove',pointer)
  window.addEventListener('keydown',key)
  reduced.addEventListener('change',motion)
  try{
    draw=await prepareWindow(canvas.value!)
    if(disposed) return
    draw(0,0)
    ready.value=true
    sync()
  }catch{ /* The original carriage photograph is also the static fallback. */ }
})
onUnmounted(()=>{
  disposed=true
  cancelAnimationFrame(frame)
  document.removeEventListener('visibilitychange',sync)
  window.removeEventListener('pointermove',pointer)
  window.removeEventListener('keydown',key)
  reduced.removeEventListener('change',motion)
  void audio?.close()
})
</script>

<template>
  <div class="train-view" :class="{gazing:gaze}" aria-hidden="true" @click="gaze=false">
    <div ref="camera" class="carriage">
      <canvas ref="canvas" width="1672" height="941"></canvas>
    </div>
  </div>
  <div class="train-tools">
    <span v-if="failed" role="status">无法开启环境音</span>
    <button v-else aria-label="列车环境音" :title="sound?'关闭环境音':'打开环境音'" :aria-pressed="sound" @click="toggleSound">
      <Volume2 v-if="sound"/><VolumeX v-else/>
    </button>
    <button v-if="ready" :aria-label="moving?'暂停窗景':'播放窗景'" :title="moving?'暂停窗景':'播放窗景'" @click="moving=!moving">
      <Pause v-if="moving"/><Play v-else/>
    </button>
    <button v-if="menu" :aria-label="gaze?'返回首页':'看窗外'" :title="gaze?'返回首页':'看窗外'" @click="gaze=!gaze">
      <Minimize2 v-if="gaze"/><Scan v-else/>
    </button>
  </div>
</template>

<style scoped>
.train-view{position:fixed;inset:0;overflow:clip;container-type:size;z-index:-2;background:#211f1a;transform-origin:76% 42%}
.carriage{position:absolute;left:44%;top:50%;translate:-44% -50%;width:max(102cqw,181cqh);aspect-ratio:1672/941;background:url(/train/carriage.png) center/cover;will-change:transform}
canvas{display:block;width:100%;height:100%}
.train-tools{position:absolute;right:4vw;top:4vh;display:flex;gap:10px;align-items:center;z-index:2}
.train-tools button{width:42px;height:42px;padding:0;justify-content:center;border-radius:50%;background:#211d185c;border:1px solid #fff5;color:#fffdf7;backdrop-filter:blur(9px)}
.train-tools button:hover,.train-tools button[aria-pressed=true]{background:#fff8ec;color:#322b22}
.train-tools svg{width:20px;height:20px}
.train-tools span{font-size:13px;background:#201a15ba;padding:5px 9px;border-radius:6px}
.train-view.gazing{transform:scale(1.56);cursor:zoom-out;z-index:1}
@media(prefers-reduced-motion:no-preference){
  .train-view{transition:transform .7s cubic-bezier(.18,.7,.23,1)}
}
@media(max-width:820px),(max-aspect-ratio:1/1){
  .train-view{bottom:auto;height:var(--window-height,54svh);transform-origin:55% 42%}
  .carriage{left:78%;translate:-78% -50%;width:max(102cqw,181cqh)}
  .train-tools{top:16px;gap:7px}
  .train-tools button{width:38px;height:38px}
  .train-view.gazing{height:100dvh;transform:none}
  .gazing .carriage{left:68%;translate:-68% -50%}
}
@media(max-aspect-ratio:1/1){
  .train-view:not(.gazing) .carriage{left:calc(44% + 18px);translate:-44% -50%;width:max(180cqw,181cqh)}
}
</style>
