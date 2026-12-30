<script setup lang="ts">
import {computed,onMounted,onUnmounted,ref} from 'vue'
import {ArrowRight,BookOpen,Users,Volume2,VolumeX} from '@lucide/vue'
import type {ObjectRoom,Spot} from './sceneObjects'
import {photos} from './scenery'
import {useTouchSound} from './useTouchSound'
import ScenePhoto from './ScenePhoto.vue'
import SceneTouch from './SceneTouch.vue'
import PianoPage from './PianoPage.vue'

const props=defineProps<{room:ObjectRoom;busy:boolean;preview?:boolean}>()
const emit=defineEmits<{answer:[id:string];leave:[]}>()
const selected=ref<string>()
const active=computed(()=>props.room.points.find(p=>p.option.id===selected.value))
const extra=computed(()=>props.room.extras.find(o=>o.id===selected.value))
const choice=computed(()=>active.value?.option ?? extra.value)
const position=ref(.5)
const {quiet,toggle,play,stop}=useTouchSound()
function cancel(){
  selected.value=undefined
  stop()
}
function touch(point:ObjectRoom['points'][number],event:MouseEvent){
  if(props.busy) return
  const box=(event.currentTarget as HTMLElement).getBoundingClientRect()
  const x=event.detail?Math.max(0,Math.min(.999,(event.clientX-box.left)/box.width)):.5
  const slots=point.effect==='string'?6:point.effect==='key'?25:point.effect==='swatch'?5:1
  if(selected.value===point.option.id && Math.floor(position.value*slots)===Math.floor(x*slots)) return cancel()
  position.value=x
  selected.value=point.option.id
  play(point.effect,x)
}
function useExtra(id:string){
  if(props.busy) return
  const again=selected.value===id
  cancel()
  if(!again) selected.value=id
}
function escape(event:KeyboardEvent){
  if(event.key!=='Escape' || props.busy || document.querySelector('dialog[open]')) return
  if(choice.value) cancel()
  else emit('leave')
}
onMounted(()=>window.addEventListener('keydown',escape))
onUnmounted(()=>window.removeEventListener('keydown',escape))
// On phones, zoom towards the actual objects. Keep both outside labels inside the frame.
const crop=computed(()=>{
  const xs=props.room.points.map(({rect})=>(rect[0]/836-.5)*1.02)
  const a=Math.min(...xs),b=Math.max(...xs)
  return {'--spread':b-a,'--offset':-(a+b)/2}
})
function bounds({rect:[x,y,w,h]}:Spot){
  return {left:x/836*100+'%',top:y/470.5*100+'%',width:w/836*100+'%',height:h/470.5*100+'%'}
}
</script>

<template>
  <div class="object-room" :data-room="room.photo" role="group" aria-labelledby="object-question">
    <ScenePhoto class="surround" :photo="room.photo" aria-hidden="true"/>
    <h1 id="object-question" :class="{long:room.question.length>18}">{{room.question}}</h1>
    <div class="plate" :style="crop">
      <ScenePhoto :photo="room.photo" @unavailable="emit('leave')"/>
      <ScenePhoto v-if="active?.effect==='lamp'" class="lit" photo="evening"/>
      <div class="plane" :class="{tile:photos[room.photo].x!==50}">
        <PianoPage v-if="room.marked || active?.effect==='page'" :drawing="active?.effect==='page'"/>
        <SceneTouch v-if="active" :key="active.option.id+position" :spot="active" :position="position"/>
        <button v-for="(point,i) in room.points" :key="point.option.id" class="prop" type="button"
          :data-option="point.option.id" :aria-label="point.name"
          :aria-description="point.option.label+'。'+point.option.tradeoff"
          :aria-pressed="selected===point.option.id" :disabled="busy"
          :style="{...bounds(point),'--i':i}" @click="touch(point,$event)">
          <span class="pin" aria-hidden="true">
            <span :class="{edge:point.rect[0]>730,west:point.rect[0]<100,low:point.rect[1]<170,book:point.effect==='page'}">{{point.name}}</span>
          </span>
        </button>
      </div>
    </div>
    <div class="reaction" aria-live="polite" aria-atomic="true">
      <template v-if="choice">
        <p :key="choice.id">{{active?.line ?? choice.tradeoff}}</p>
        <button type="button" class="commit" :disabled="busy" @click="emit('answer',choice.id)">
          {{choice.label}}<ArrowRight/>
        </button>
      </template>
      <template v-else>
        <p class="invitation">{{preview?'碰一碰发光的物件，选好再看一年后的自己。':'碰一碰发光的物件，想好了再决定。'}}</p>
        <div v-if="room.extras.length" class="extra-choices">
          <button v-for="o in room.extras" :key="o.id" :data-option="o.id" :aria-description="o.tradeoff"
            :disabled="busy" @click="useExtra(o.id)">
            <BookOpen v-if="o.id==='TOOLS'"/><Users v-else/>{{o.id==='TOOLS'?'借助资料':'找同伴一起试'}}
          </button>
        </div>
      </template>
      <button v-if="extra" class="undo-extra" :disabled="busy" @click="cancel">再想想</button>
    </div>
    <button class="sound" type="button" :aria-label="quiet?'打开场景音效':'关闭场景音效'" @click="toggle">
      <VolumeX v-if="quiet"/><Volume2 v-else/>
    </button>
  </div>
</template>

<style scoped>
.object-room{
  --mat:#191712;
  --width:min(100vw,max(530px,(100dvh - 287px) * 2.72));
  position:relative;isolation:isolate;display:flex;flex-direction:column;align-items:center;justify-content:center;
  min-height:100dvh;padding:68px 0 max(56px,7dvh,env(safe-area-inset-bottom));overflow:hidden;
  color:#fffaf0;background:var(--mat);text-align:center;text-shadow:0 2px 7px #191106a6,0 0 25px #0c0905
}
.game .object-room h1{position:relative;font:400 clamp(23px,2.5vw,40px)/1.5 STSong,SimSun,serif;letter-spacing:.06em;z-index:1;max-width:92%;text-wrap:balance;pointer-events:none}
.game .object-room h1.long{font-size:clamp(18px,2vw,32px);letter-spacing:.03em}
.surround{inset:-40px;filter:blur(28px);opacity:.34;pointer-events:none}
.plate{position:relative;flex:none;width:var(--width);aspect-ratio:1672/941;margin:calc(var(--width)*-.12) 0 calc(var(--width)*-.076)}
.plate>.photo{mask-image:linear-gradient(transparent,#000 10%,#000 84%,transparent),linear-gradient(90deg,transparent,#000 4%,#000 96%,transparent);mask-composite:intersect}
.object-room:after{content:"";position:absolute;inset:0;pointer-events:none;background:linear-gradient(#15110c95,transparent 32%,transparent 63%,#15110cba 94%)}
.plane{position:absolute;inset:0}
.plane.tile{inset:-1%}
.prop{position:absolute;display:grid;place-items:center;min-width:44px;min-height:44px;translate:-50% -50%;touch-action:manipulation;-webkit-tap-highlight-color:transparent;padding:0;border-radius:16px;z-index:1}
.pin{position:relative;display:grid;place-items:center;width:9px;height:9px;background:#fff8e5;border-radius:50%;box-shadow:0 0 4px #443420,0 0 16px 3px #ffdb92;pointer-events:none}
.pin:before{content:"";position:absolute;inset:-8px;border-radius:50%;border:1px solid #fffcf6;box-shadow:0 0 5px #150f0a66,inset 0 0 6px #130d0655}
.pin span{position:absolute;bottom:26px;white-space:nowrap;font-size:14px;letter-spacing:.07em;padding:5px 12px;background:#241b13af;color:#fff9ec;border-radius:7px;backdrop-filter:blur(7px);pointer-events:auto;cursor:pointer}
.prop[aria-pressed=true] .pin{opacity:0}
.prop[aria-pressed=true] .pin span{pointer-events:none}
.object-room button:focus-visible{outline:2px solid #ffe6b9;outline-offset:3px;box-shadow:0 0 5px #221901}
.prop:focus-visible .pin,.prop[aria-pressed=true]:focus-visible .pin{opacity:1}
.prop:focus-visible .pin span{background:#271e14e6;color:#ffe1aa}
.reaction{position:relative;z-index:1;width:min(94%,900px);min-height:103px;display:flex;align-items:center;justify-content:center;gap:7px;flex-direction:column}
.reaction p{margin:0;text-wrap:balance;font:400 clamp(18px,1.65vw,26px)/1.55 STSong,SimSun,serif;letter-spacing:.04em}
.reaction .invitation{font-size:17px;letter-spacing:.09em}
.extra-choices{display:flex;align-items:center;gap:22px}
.extra-choices button,.undo-extra{font-size:14px;min-height:44px;text-shadow:inherit}
.extra-choices button{color:#ffe0ad}
.extra-choices button:hover{color:white}
.undo-extra{position:absolute;right:2%;bottom:8px}
.commit{padding:6px 9px;min-height:44px;color:#ffe1b0;border-bottom:1px solid #ffe0aa80;font-size:16px;text-shadow:inherit;letter-spacing:.05em}
.commit:hover{color:#fff9ec;border-color:currentColor}
.commit svg{width:18px;flex:none}
.sound{position:absolute;bottom:max(12px,env(safe-area-inset-bottom),3.4dvh);left:var(--margin);width:42px;height:42px;justify-content:center;z-index:2}
.sound svg{width:20px;height:20px}
@media(hover:hover){
 .prop:not([aria-pressed=true]):hover .pin span{color:#302215;background:#ffedcc;text-shadow:none}
 .prop:hover .pin:before{border-width:2px}
}
@media(prefers-reduced-motion:no-preference){
 .pin:before{animation:glint 3.6s ease-in-out calc(-1s * var(--i)) infinite}
 .pin span{transition:background .2s,color .2s,translate .25s}
 .prop:hover .pin span{translate:0 -3px}
 .reaction p,.lit{animation:appear .4s ease-out}
 @keyframes glint{50%{scale:1.26;opacity:.54}}
 @keyframes appear{from{opacity:0}}
}
@media(max-aspect-ratio:6/5){
 .object-room{--width:100vw;--edges:86px;gap:clamp(4px,2dvh,26px)}
 .plate{
   --width:max(100vw,min(164vw,(100dvh - 354px)*1.77,(100vw - var(--edges))/var(--spread)));
   --extra:calc((var(--width) - 100vw)/2);
   left:clamp(-1 * var(--extra),var(--width) * var(--offset),var(--extra));
   margin:0
 }
 .plate>.photo{mask-image:linear-gradient(transparent,#000 14%,#000 86%,transparent)}
 .object-room:after{background:linear-gradient(#16140f50,transparent 32%,transparent 63%,#16140f65)}
 .reaction{min-height:135px;gap:13px}
 .game .object-room h1{font-size:clamp(19px,5.3vw,30px);letter-spacing:.035em}
 .reaction .invitation{font-size:15px}
}
@media(min-width:701px) and (max-aspect-ratio:6/5){
 .object-room{--edges:118px;padding-top:max(96px,9dvh)}
 .plate{--width:max(100vw,min(152vw,(100dvh - 438px)*1.77,(100vw - var(--edges))/var(--spread)))}
}
@media(max-width:700px){
 .pin span{font-size:12px;padding:4px 8px;bottom:21px;letter-spacing:.02em}
 .pin span.edge{right:-14px}
 .pin span.west{left:-14px}
 .pin{width:8px;height:8px}
 .pin:before{inset:-6px}
 .commit{font-size:14px;gap:6px}
 .reaction p{font-size:17px}
 .sound{left:2.5vw}
 .extra-choices button,.undo-extra{font-size:12px}
 .reaction:has(.undo-extra){gap:0}
 .undo-extra{position:static;min-height:32px}
}
@media(max-height:740px){
 .sound{bottom:max(6px,env(safe-area-inset-bottom))}
}
@media(min-aspect-ratio:6/5){
 .pin span.low{bottom:auto;top:24px}
 .pin span.book{top:-10px;right:24px}
}
@media(max-height:560px) and (min-aspect-ratio:6/5){
 .object-room{--width:min(100vw,(100dvh - 165px)*2.6);padding:43px 0 44px}
 .game .object-room h1{font-size:18px}
 .game .object-room h1.long{font-size:15px}
 .plate{margin-top:calc(var(--width)*-.116);margin-bottom:calc(var(--width)*-.065)}
 .pin span{bottom:18px;font-size:12px;padding:3px 8px}
 .pin span.low:not(.book){top:19px}
 .reaction{min-height:48px;flex-direction:row;gap:18px}
 .reaction p,.reaction .invitation,.commit{font-size:13px;line-height:1.35}
 .commit{gap:7px;padding:3px;min-height:36px}
 .extra-choices button,.undo-extra{position:static;white-space:nowrap;font-size:12px}
 .reaction:has(.undo-extra){gap:8px}
 .sound{bottom:1px}
}
</style>
