<script setup lang="ts">
import {computed,ref} from 'vue'
import {ChevronLeft,ChevronRight,Expand,Images,X} from '@lucide/vue'
import type {Origin} from './archive'
import {chosen,type Moment,type Path} from './path'
import {photoFor} from './scenery'
import {pianoMemory} from './pianoStory'
import ScenePhoto from './ScenePhoto.vue'

const props=defineProps<{path:Path;events:Moment[];month:number;origin:Origin;mode:'story'|'entry'|'compare'}>()
const emit=defineEmits<{pause:[];fork:[month:number]}>()
const viewer=ref<HTMLDialogElement>()
const viewed=ref<number>()
const current=computed(()=>props.events[props.month-1])
const memory=computed(()=>pianoMemory(props.path,props.origin,props.events))
const slide=computed(()=>viewed.value ? props.events[viewed.value-1] : undefined)
const frame=(m:Moment)=>photoFor(props.path,m,props.origin)
const caption=(m:Moment)=>m.decision ? chosen(m) :
  ['REST','BLOCKED','INTERRUPTED'].includes(m.action) ? m.title : m.after.direction || m.title
function open(){
  emit('pause')
  viewed.value=props.month
  viewer.value?.showModal()
}
function step(n:number){
  if(viewed.value) viewed.value=Math.min(props.events.length,Math.max(1,viewed.value+n))
}
</script>

<template>
  <button v-if="mode==='story'" class="scene-tool" type="button" aria-label="逐月回看" title="逐月回看" @click="open"><Images/></button>
  <button v-else-if="current" type="button" class="month-scene" :class="'scene-'+mode"
    :data-scene-month="month" :aria-label="'放大第 '+month+' 个月的场景 · '+caption(current)" @click="open">
    <ScenePhoto :photo="frame(current)"/>
    <span class="expand"><Expand/></span>
  </button>
  <dialog ref="viewer" class="scene-viewer" aria-label="回看生活场景" @close="viewed=undefined"
    @keydown.left.prevent="step(-1)" @keydown.right.prevent="step(1)" @click.self="viewer?.close()">
    <template v-if="slide">
      <div class="landscape">
        <ScenePhoto :photo="frame(slide)"/>
        <button type="button" class="close-scene" aria-label="收起场景" @click="viewer?.close()"><X/></button>
      </div>
      <div class="reading">
        <button aria-label="上一幕" :disabled="slide.month<=1" @click="step(-1)"><ChevronLeft/></button>
        <div>
          <span>{{slide.date}}　·　第 {{slide.month}} 个月{{slide.automatic?'　·　人物代选':''}}</span>
          <strong>{{caption(slide)}}</strong>
        </div>
        <button aria-label="下一幕" :disabled="slide.month===events.length" @click="step(1)"><ChevronRight/></button>
      </div>
      <p>
        <template v-if="memory?.month===slide.month">{{memory.echo}}<br></template>
        {{slide.month===2 && memory?memory.night:slide.text}}
      </p>
      <button v-if="mode==='story' && slide.decision" class="fork-here"
        @click="viewer?.close();emit('fork',slide.month)">回到第 {{slide.month}} 个月改选</button>
    </template>
  </dialog>
</template>

<style scoped>
.month-scene{position:relative;display:block;isolation:isolate;overflow:hidden;padding:0;width:100%;color:#fffdf6;background:#302f28;cursor:zoom-in;text-align:left}
.month-scene:hover{color:#fff}
.expand,.scene-viewer button{display:grid;place-items:center;border-radius:50%;width:38px;height:38px;border:1px solid #fff5;background:#201e1b66;backdrop-filter:blur(6px);color:#fff}
.expand,.close-scene{position:absolute;right:18px;top:18px}
.scene-viewer button:enabled:hover,.month-scene:hover .expand{background:#fff9ed;color:#25231e}
.scene-viewer .reading span{display:block;font-size:13px;letter-spacing:.08em;color:#fff1d8}
strong{display:block;font:400 clamp(22px,2.3vw,36px)/1.45 Georgia,"Songti SC",SimSun,serif;margin-top:7px;text-wrap:pretty}
.scene-entry,.scene-compare{aspect-ratio:2.2;border-radius:10px;margin:14px 0}
.scene-compare{aspect-ratio:1.85}
.scene-viewer{width:min(920px,94vw,125dvh);max-width:none;max-height:94dvh;margin:auto;overflow:auto;overscroll-behavior:contain;border:1px solid #ffffff24;padding:0;border-radius:16px;background:#25251f;color:#fffbef}
.scene-viewer::backdrop{background:#11120fe6}
.landscape{aspect-ratio:16/9;position:relative}
.reading{display:grid;grid-template-columns:auto 1fr auto;align-items:center;gap:18px;margin:20px;text-align:center}
.reading strong{font-size:22px;margin-top:2px}
.scene-viewer p{font-size:15px;line-height:1.8;margin:0 auto 24px;width:min(88%,630px);overflow-wrap:anywhere;white-space:pre-line}
@media(max-width:900px){
 .expand,.close-scene{top:10px;right:10px;width:32px;height:32px}
 .reading{margin:14px 12px;gap:10px}
 .reading strong{font-size:18px}
 .reading span{font-size:12px;letter-spacing:0}
 .scene-viewer p{font-size:14px}
}
@media(max-width:600px){
 .scene-compare{aspect-ratio:1.2}
 .scene-compare .expand{width:26px;height:26px;top:5px;right:5px}
}
.scene-viewer .fork-here{margin:0 auto 20px;width:auto;height:auto;padding:8px 15px;border-radius:25px;color:var(--gold)}
</style>
