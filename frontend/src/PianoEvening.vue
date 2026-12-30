<script setup lang="ts">
import {computed,nextTick,onMounted,onUnmounted,ref} from 'vue'
import {ArrowRight,ChevronDown,RotateCcw,Volume2,VolumeX,X} from '@lucide/vue'
import {empty,newJourney} from './archive'
import {replay,type Moment,type Path} from './path'
import ScenePhoto from './ScenePhoto.vue'
import {usePianoKey} from './usePianoKey'
import PianoPage from './PianoPage.vue'
import {objects,type Action} from './pianoStory'

const props=defineProps<{story?:boolean;busy?:boolean;preview?:boolean}>()
const emit=defineEmits<{answer:[id:Action];leave:[];samples:[]}>()
// Only the standalone preview needs a new seed. Rewinding keeps the same external events.
const demoPath=computed<Path>(()=>{
  const {start,seed}=newJourney('')
  return {id:'evening',name:'那两小节',version:4,scenario:'MUSIC',start,seed,years:1,
    through:1,answers:{},automatic:true,awaiting:false,changes:{},hours:{},
    conditions:{weeklyHours:4,allowContacts:false,allowCosts:false},life:{a:'MUSIC',b:'MUSIC'}}
})
const action=ref<Action>()
const later=ref<Moment>()
const requesting=ref(false)
const busy=computed(()=>requesting.value || props.busy)
const error=ref(false)
const keyboard=ref<HTMLButtonElement>()
const rewind=ref<HTMLButtonElement>()
const {muted,toggle,strike}=usePianoKey()
const keyPosition=ref(.5)
const hit=ref(0)
const dark=computed(()=>!later.value && action.value==='REST')
const controller=new AbortController()
function leave(event:KeyboardEvent){
  if(event.key==='Escape' && props.story && !busy.value && !document.querySelector('dialog[open]')) emit('leave')
}
onMounted(()=>window.addEventListener('keydown',leave))
onUnmounted(()=>{controller.abort();window.removeEventListener('keydown',leave)})

function touch(id:Action,event:MouseEvent){
  if(busy.value || later.value) return
  error.value=false
  if(id==='DO'){
    const rect=keyboard.value!.getBoundingClientRect()
    const x=event.detail ? (event.clientX-rect.left)/rect.width : .5
    keyPosition.value=Math.min(.98,Math.max(.02,x))
    strike(keyPosition.value)
    hit.value++
  }
  action.value=id!=='DO' && action.value===id ? undefined : id
}
async function lookAhead(){
  if(!action.value || busy.value) return
  if(props.story){
    emit('answer',action.value)
    return
  }
  requesting.value=true
  error.value=false
  try{
    const origin={...empty(),wish:'我想重新学钢琴'}
    const run=await replay(origin,{...demoPath.value,answers:{2:action.value}},12,false,controller.signal)
    const events=run.data.events
    // Quote the actual outcome, including setbacks. Never substitute a preset ending.
    later.value=events.slice(2,-1).reverse().find(e=>e.action==='SUCCESS'||e.action==='SETBACK') ?? events[10]
    await nextTick()
    rewind.value?.focus({preventScroll:true})
  }catch{if(!controller.signal.aborted) error.value=true}
  finally{requesting.value=false}
}
function again(){
  later.value=undefined
  action.value=undefined
  hit.value=0
  nextTick(()=>keyboard.value?.focus({preventScroll:true}))
}
</script>

<template>
  <div class="evening" :class="{dark,after:later,'in-story':story}">
    <div class="frame">
      <div class="film">
        <div class="room">
          <ScenePhoto :photo="later?(action==='PLAN'?'marked':'piano'):'keys'" @unavailable="story && emit('leave')"/>
          <div class="dusk"></div>
          <template v-if="!later">
            <PianoPage v-if="action==='PLAN'" drawing/>
            <button ref="keyboard" class="point keyboard" aria-label="按下琴键" :disabled="busy"
              :aria-pressed="action==='DO'" @click="touch('DO',$event)">
              <i v-if="action==='DO'" :key="hit" class="strike" :style="{left:keyPosition*100+'%'}"></i>
              <span class="bead"><span>{{objects.DO.name}}</span></span>
            </button>
            <button class="point book" aria-label="翻开琴谱" :aria-pressed="action==='PLAN'" :disabled="busy"
              @click="touch('PLAN',$event)">
              <span class="bead"><span>{{action==='PLAN'?'合上琴谱':objects.PLAN.name}}</span></span>
            </button>
            <button class="point lamp" aria-label="拉下灯绳" :aria-pressed="dark" :disabled="busy"
              @click="touch('REST',$event)">
              <span class="bead"><span>{{dark?'重新开灯':objects.REST.name}}</span></span>
            </button>
          </template>
        </div>
      </div>
      <div class="mast">
        <span v-if="story" class="logo"><img src="/fork.svg" alt="">WhatIf</span>
        <a v-else href="/" class="logo" aria-label="回到 WhatIf"><img src="/fork.svg" alt="">WhatIf</a>
        <button v-if="preview" class="switch-sample" :disabled="busy" aria-haspopup="dialog"
          @click="emit('samples')">换个场景<ChevronDown/></button>
        <h1 v-else>那两小节</h1>
        <button :aria-label="muted?'打开琴声':'关闭琴声'" @click="toggle"><VolumeX v-if="muted"/><Volume2 v-else/></button>
        <button v-if="story" aria-label="查看其他选择" title="查看其他选择" :disabled="busy" @click="emit('leave')"><X/></button>
        <a v-else href="/" aria-label="退出试玩"><X/></a>
      </div>
      <div class="voice" aria-live="polite">
        <template v-if="later && action">
          <small>{{later.month-2}} 个月后 · 未来的我</small>
          <p>{{objects[action].echo}}<br>{{later.text.replace('你','我')}}</p>
          <button ref="rewind" @click="again"><RotateCcw/>回到那晚</button>
        </template>
        <template v-else-if="action">
          <p :key="action">{{objects[action].line}}</p>
          <small v-if="error" role="alert">暂时没连上推演服务。今晚的选择还在。</small>
          <button :disabled="busy" @click="lookAhead">{{preview?'看看一年之后':story?'今晚就这样过':busy?'日子慢慢过去…':error?'再试一次':'后来呢？'}}<ArrowRight/></button>
        </template>
        <template v-else>
          <p>好久没坐在这里了。手还记得那两小节吗？</p>
          <small>碰一碰房间里发亮的地方</small>
        </template>
      </div>
    </div>
  </div>
</template>

<style scoped>
.evening{padding:0;background:#151411;display:grid;place-items:center;min-height:100dvh;color:#fff9ec;overflow:hidden}
.frame{position:relative;width:min(100vw,177.77dvh);aspect-ratio:16/9;isolation:isolate}
.film{position:absolute;inset:0;overflow:clip;z-index:-1}
/* The click targets share the photograph's coordinate system, including on narrow screens. */
.room{position:absolute;height:100%;aspect-ratio:16/9;left:50%;translate:-50% 0}
.film:after{content:"";position:absolute;inset:0;background:linear-gradient(#110f0c7a,transparent 18%,transparent 64%,#100e0bdd 96%);pointer-events:none}
.dusk{position:absolute;inset:0;background:linear-gradient(107deg,#548abc52 9%,#294b79e3 26%,#131e36 66%,#131725 82%);mix-blend-mode:multiply;opacity:0;transition:opacity .25s}
.dark .dusk{opacity:.94}
.mast{position:absolute;top:4.5%;left:4%;right:4%;display:flex;align-items:center;gap:15px;text-shadow:0 2px 5px #19151180}
.mast h1{margin-right:auto;font:400 15px/1.5 STSong,SimSun,serif;letter-spacing:.2em;border-left:1px solid #fff6;padding-left:17px}
.mast a{color:inherit;text-decoration:none;display:flex;align-items:center;justify-content:center}
.mast .logo{font-size:26px;gap:6px}
.mast img{width:25px}
.mast svg{width:20px;height:20px;filter:drop-shadow(0 2px 2px #0006)}
.mast button,.mast a:last-child{width:40px;height:40px;justify-content:center}
.mast .switch-sample{width:auto;margin-right:auto}
.evening :is(a,button):focus-visible{outline:2px solid #ffdaa0;outline-offset:3px}
.point{position:absolute;display:grid;place-items:center;touch-action:manipulation;padding:0;min-height:44px;border-radius:7px}
.point.keyboard{left:34%;top:61.7%;width:44%;height:9%;translate:0 -50%}
.point.book{left:39%;top:27%;width:13%;height:12%;translate:0 -50%}
.point.lamp{left:76%;top:13%;width:10.5%;height:22%}
.lamp .bead{top:74%;position:absolute}
.bead{display:grid;place-items:center;width:10px;height:10px;border-radius:50%;background:#fff3d4;box-shadow:0 0 8px #ffe5a8,0 0 16px #402501;position:relative;pointer-events:none}
.bead:before{content:"";position:absolute;inset:-8px;border-radius:50%;border:1px solid #fff7dfc9;box-shadow:0 0 4px #35241099}
.bead span{position:absolute;bottom:24px;white-space:nowrap;background:#191610c7;border-radius:6px;color:#fff8ea;padding:4px 10px;font-size:13px;opacity:0}
.lamp .bead span{bottom:auto;top:24px;right:-16px}
.point:focus-visible .bead span{opacity:1}
.in-story .point:not([aria-pressed=true]) .bead span{opacity:1;pointer-events:auto;cursor:pointer}
.point[aria-pressed=true]:not(.lamp) .bead{opacity:0}
@media(hover:hover){.point:hover .bead span,.point[aria-pressed=true]:hover .bead{opacity:1}}
.strike{position:absolute;top:35%;height:32%;width:2.1%;translate:-50% 0;background:#fff5cf;box-shadow:0 0 18px 6px #ffe3a0;border-radius:25%;opacity:0}
.voice{position:absolute;bottom:5%;left:5%;width:90%;display:flex;align-items:center;flex-direction:column;gap:10px;text-align:center;text-shadow:0 2px 7px #130c07b3}
.voice p{margin:0;max-width:34em;text-wrap:balance;font:400 clamp(19px,1.9vw,30px)/1.7 STSong,SimSun,serif;letter-spacing:.045em}
.voice button,.voice small{font-size:14px;letter-spacing:.1em;min-height:36px;display:flex;align-items:center}
.voice small{color:#e4ddcf}
.voice button{color:#ffdfad;border-bottom:1px solid #ffdfad66;padding:4px 6px}
.voice button:hover{color:white}
.after .film:after{background:linear-gradient(#110f0c99,transparent 21%,transparent 40%,#100e0bf5)}
@media(prefers-reduced-motion:no-preference){
  .bead:before{animation:glimmer 3.4s ease-in-out infinite}
  .book .bead:before{animation-delay:-1.2s}
  .lamp .bead:before{animation-delay:-2.2s}
  .dark .lamp .bead{animation:pull .46s ease-out}
  .strike{animation:sound .72s ease-out}
  .voice p{animation:appear .45s ease-out}
  @keyframes appear{from{opacity:0;translate:0 5px}}
  @keyframes sound{0%{opacity:1}100%{opacity:0}}
  @keyframes glimmer{50%{scale:1.3;opacity:.4}}
  @keyframes pull{40%{translate:0 14px}}
}
@media(max-aspect-ratio:6/5){
  .frame{aspect-ratio:auto;display:flex;flex-direction:column;min-height:100dvh;justify-content:center}
  .mast{position:relative;inset:auto;order:-1;padding:14px 5%;gap:8px}
  .mast h1{padding-left:12px;font-size:14px}
  .film{position:relative;inset:auto;height:clamp(57vw,60dvh,91vw)}
  .room{left:clamp(41%,100% - 53dvh,50%)}
  .film:after,.after .film:after{background:linear-gradient(#151411,transparent 12%,transparent 80%,#151411)}
  .voice{position:relative;inset:auto;min-height:185px;margin:0 auto;padding:21px 0;gap:16px}
  .voice p{font-size:clamp(18px,4vw,23px)}
  .lamp .bead span{right:-10px}
}
@media(max-width:360px){
  .mast .logo{font-size:21px}
  .mast img{width:19px}
  .mast h1{font-size:13px;letter-spacing:.1em;white-space:nowrap;padding-left:8px}
  .mast{gap:4px}
}
@media(max-height:560px) and (min-aspect-ratio:6/5){
  .voice{gap:3px;bottom:2%}
  .voice p{font-size:16px;line-height:1.45}
  .mast{top:1%}
  .voice button,.voice small{min-height:28px;font-size:12px}
}
</style>
