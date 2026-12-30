<script setup lang="ts">
import {computed,ref} from 'vue'
import {ArrowRight} from '@lucide/vue'
import type {Origin} from './archive'
import type {Decision,Moment,Path} from './path'
import {photoFor,type Photo} from './scenery'
import ScenePhoto from './ScenePhoto.vue'

const props=defineProps<{path:Path;origin:Origin;previous:Moment;decision:Decision;busy:boolean;preview?:boolean}>()
const emit=defineEmits<{answer:[id:string]}>()
const hovered=ref<string>()
const routes=computed(()=>props.decision.options[0].id==='A')
const picture=(id:string)=>photoFor(props.path,props.previous,props.origin,id)
const options=computed(()=>props.decision.options.map(o=>({...o,photo:picture(o.id)})))
const divided=computed(()=>routes.value && options.value[0].photo!==options.value[1].photo)
const scene=computed(()=>options.value[0].photo)
const prompts:Partial<Record<Photo,string>>={
  study:'书翻开了，先从哪儿开始？',project:'坐到电脑前，先做哪一步？',
  work:'换一份工作前，想先试试什么？',care:'这周，怎么给陪伴留点时间？',
  move:'换个地方生活，想先试试什么？',piano:'琴灯还亮着。今晚，想怎么过？',
  painting:'摊开画本，今天想怎么开始？',running:'到了跑道边，怎么安排这段时间？'
}
const prompt=computed(()=>{
  if(props.decision.month!==2) return props.decision.prompt
  if(props.preview) return '这一年，你想住在哪里？'
  return routes.value ? props.decision.prompt : prompts[scene.value] ?? props.decision.prompt
})

// Anchors on the full photograph, in percent. The CSS uses the same cover crop as ScenePhoto.
type Spots=Record<'DO'|'PLAN'|'REST',[number,number]>
const anchors:Partial<Record<Photo,Spots>>={
  study:{DO:[55,72],PLAN:[80,57],REST:[16,48]},
  project:{DO:[62,53],PLAN:[40,77],REST:[89,62]},
  work:{DO:[39,81],PLAN:[73,49],REST:[17,55]},
  move:{DO:[69,53],PLAN:[35,54],REST:[54,78]},
  care:{DO:[49,68],PLAN:[79,46],REST:[20,53]}
}
const spots=computed(()=>props.decision.month===2 && !routes.value ? anchors[scene.value]:undefined)
const background=computed(()=>!spots.value && hovered.value ? picture(hovered.value) : scene.value)
function placement(id:string,i:number){
  const spot=spots.value?.[id as keyof Spots]
  return {'--i':i,'--dx':spot?(spot[0]-50)/100:0,'--dy':spot?(spot[1]-50)/100:0}
}
function extra(id:string){
  const c=props.path.life
  if(!c || c.income==null || c.expenses==null || c.savings==null || !(c.extraA||c.extraB) || !['A','B'].includes(id)) return ''
  const net=c.income-c.expenses-((id==='A'?c.extraA:c.extraB)??0)
  return ' · 月结余 '+(net>0?'+':'')+net.toLocaleString('zh-CN')+' 元'
}
</script>

<template>
  <div class="scene-choice" :class="{divided,anchored:spots,shared:routes && !divided}" role="group" aria-labelledby="choice-question">
    <ScenePhoto v-if="!divided" :photo="background"/>
    <div class="question-line">
      <h1 id="choice-question">{{prompt}}</h1>
      <p v-if="preview">选一次，看看一年之后。还可以回来改选。</p>
    </div>
    <div class="scene-actions">
      <div v-for="(o,i) in options" :key="o.id" class="action-place" :class="{lit:hovered===o.id}"
        :style="placement(o.id,i)">
        <ScenePhoto v-if="divided" :photo="o.photo"/>
        <button class="scene-option" :data-option="o.id" :disabled="busy" :aria-label="o.label"
          :aria-description="o.tradeoff+extra(o.id)" @click="emit('answer',o.id)"
          @pointerenter="$event.pointerType==='mouse' && (hovered=o.id)" @pointerleave="hovered=undefined"
          @focus="hovered=o.id" @blur="hovered=undefined">
          <span class="spark-point" aria-hidden="true"></span>
          <span class="verb">{{o.label}}<ArrowRight v-if="divided"/></span>
          <span v-if="routes" class="consequence">{{o.tradeoff}}{{extra(o.id)}}</span>
        </button>
      </div>
    </div>
    <div v-if="!routes" class="hint-line">{{options.find(o=>o.id===hovered)?.tradeoff}}</div>
  </div>
</template>

<style scoped>
.scene-choice{position:relative;display:flex;flex-direction:column;align-items:center;isolation:isolate;min-height:100dvh;background:#322f28;color:#fffaf1;--pad:clamp(84px,14dvh,166px);--ground:clamp(78px,12dvh,134px)}
.scene-choice>.photo{z-index:-2}
.scene-choice:before{content:"";position:absolute;inset:0;pointer-events:none;z-index:-1;background:linear-gradient(#100e0bb5,transparent 39%,transparent 68%,#15110da8)}
.question-line{text-align:center;width:min(92%,940px);margin:var(--pad) auto 0;text-shadow:0 2px 9px #17120ac2,0 1px 28px #17130cd6;text-wrap:balance;z-index:1;pointer-events:none}
.game .question-line h1{font:400 clamp(25px,2.75vw,44px)/1.5 STSong,SimSun,serif;letter-spacing:.065em}
.question-line p{margin:10px 0 0;font-size:15px;letter-spacing:.05em}
.scene-actions{position:relative;margin:auto;padding:48px 0 18px;display:flex;flex-direction:column;align-items:center;gap:clamp(12px,2.3dvh,26px);width:min(92%,600px)}
.action-place{max-width:100%}
.scene-option{position:relative;max-width:100%;display:flex;padding:13px 26px 13px 20px;gap:16px;align-items:center;justify-content:center;text-align:left;color:#fffaf1;background:#201c16ac;backdrop-filter:blur(14px);border:1px solid #fff6db69;border-radius:30px;box-shadow:0 3px 18px #19130b21;touch-action:manipulation}
.verb{font:400 clamp(17px,1.5vw,23px)/1.5 STSong,SimSun,serif;letter-spacing:.05em;text-wrap:balance}
.spark-point{display:block;position:relative;flex:none;width:8px;height:8px;border-radius:50%;background:#fff1ce;box-shadow:0 0 9px 2px #ffdb9782}
.spark-point:before{content:"";position:absolute;inset:-5px;border:1px solid #fff2d39a;border-radius:inherit}
.hint-line{position:relative;height:var(--ground);text-align:center;padding:0 14px;font-size:14px;text-shadow:0 1px 5px black;pointer-events:none}
.lit .scene-option{background:#2c2319d6;color:#ffe3af;border-color:#ffdda7}
/* Two directions share the screen. Only the labels accept a decision. */
.divided .question-line{position:absolute;inset:0 0 auto}
.divided .scene-actions{display:grid;grid-template-columns:1fr 1fr;width:100%;gap:1px;min-height:100dvh;background:#e6dac5a3;align-items:stretch;padding:0}
.divided .action-place{position:relative;isolation:isolate;min-width:0;overflow:hidden;display:flex;justify-content:center;align-items:flex-end;padding:calc(var(--pad) + 190px) 5% var(--ground)}
.divided .action-place>.photo{z-index:-2}
.divided .action-place:before{content:"";position:absolute;inset:0;z-index:-1;background:linear-gradient(#0b0c09ab,#11100c33 32%,transparent 47%,#100d0b27 57%,#15110cdc)}
.divided .scene-option{padding:18px 12px;flex-direction:column;color:#fffaf1;text-align:center;align-items:center;gap:10px;text-shadow:0 2px 9px #150f08a8,0 1px 30px #13100b;box-shadow:none;border:0;background:none;backdrop-filter:none;border-radius:8px}
.divided .spark-point{margin-bottom:13px}
.divided .verb{display:flex;align-items:center;gap:16px;font-size:clamp(24px,2.35vw,38px)}
.verb svg{flex:none;width:.88em;height:.88em}
.consequence{font-size:14px;letter-spacing:.045em;line-height:1.65;text-wrap:balance}
.shared .scene-option{display:grid;grid-template-columns:auto 1fr;gap:3px 16px}
.shared .spark-point{grid-row:span 2}
.shared .consequence{font-size:13px;text-align:left}
.divided .lit .scene-option{color:#ffe7b9}
@media(min-width:1020px) and (min-height:600px) and (min-aspect-ratio:3/2) and (max-aspect-ratio:2/1){
 .anchored .scene-actions{position:absolute;inset:0;width:100%;padding:0;container-type:size}
 .anchored .action-place{position:absolute;left:clamp(14%,50% + var(--dx) * max(102cqw,181.24cqh),86%);top:calc(50% + var(--dy) * max(57.41cqw,102cqh));translate:-50% -100%;max-width:26%;width:max-content;margin-top:-42px}
 .anchored .scene-option{padding:11px 20px;text-align:center}
 .anchored .spark-point{position:absolute;left:50%;bottom:-42px;translate:-50% 50%;box-shadow:0 0 9px 3px #ffdb9782,0 0 3px #15100c}
 .anchored .spark-point:after{content:"";position:absolute;inset:auto 50% 15px;width:1px;height:31px;background:#fff8e7c9;box-shadow:0 0 3px #292211aa}
 .anchored .spark-point:before{inset:-8px;border-color:#fff6e4e6;box-shadow:0 0 5px #25181166}
 .anchored .hint-line{margin-top:auto}
}
@media(max-width:760px) and (orientation:portrait){
 .scene-choice{--pad:clamp(76px,11dvh,106px);--ground:77px}
 .game .question-line h1{font-size:clamp(21px,5.8vw,29px);letter-spacing:.03em}
 .question-line p{font-size:12px;margin-top:5px}
 .scene-actions{gap:19px}
 .divided .scene-actions{grid-template-columns:1fr;grid-template-rows:1fr 1fr}
 .divided .action-place{padding:50px 4% var(--ground)}
 .divided .action-place:first-child{padding:calc(var(--pad) + 95px) 4% 11px}
 .divided .action-place:before{background:linear-gradient(#13120daf,transparent 47%,#17150fba)}
 .divided .action-place:last-child:before{background:linear-gradient(transparent 30%,#17150fc9)}
 .divided .scene-option{padding:12px 5px;gap:6px}
 .divided .spark-point{margin-bottom:6px}
 .divided .verb{font-size:23px;gap:10px}
 .consequence{font-size:12px;letter-spacing:0}
}
@media(max-width:760px) and (orientation:portrait) and (max-height:740px){
 .scene-choice{--pad:max(58px,10dvh);--ground:68px}
 .game .question-line h1{font-size:19px}
 .scene-choice:not(.divided) .scene-actions{padding:16px 0 12px;gap:9px}
 .scene-choice:not(.divided) .scene-option{padding:9px 17px;min-height:46px}
 .verb{font-size:16px;letter-spacing:.02em}
 .divided .action-place:first-child{padding:calc(var(--pad) + 63px) 4% 6px}
 .divided .action-place:last-child{padding-bottom:56px}
 .divided .scene-option{gap:4px;padding:9px 3px}
 .divided .verb{font-size:20px}
 .hint-line{font-size:12px}
}
@media(max-height:560px){
 .scene-choice{--pad:54px;--ground:65px}
 .scene-actions{gap:8px;padding:15px 0 0}
 .scene-option{padding:8px 16px 8px 18px}
 .divided .action-place{padding:calc(var(--pad) + 108px) 2% var(--ground)}
 .divided .scene-option{gap:5px;padding:10px 5px}
 .divided .verb,.game .question-line h1{font-size:21px}
 .question-line p,.consequence,.hint-line{font-size:12px;margin-top:4px}
}
@media(prefers-reduced-motion:no-preference){
 .scene-option{animation:emerge .46s ease-out calc(.08s + var(--i) * .08s) backwards;transition:background .25s,color .25s,translate .25s}
 .lit .scene-option{translate:0 -3px}
 .divided .action-place>.photo{transition:scale .9s cubic-bezier(.2,.65,.3,1)}
 .divided .lit>.photo{scale:1.035}
 .spark-point:before{animation:breathe 3s ease-in-out infinite}
 @keyframes emerge{from{opacity:0;transform:translateY(10px)}}
 @keyframes breathe{50%{scale:1.18;opacity:.55}}
}
</style>
