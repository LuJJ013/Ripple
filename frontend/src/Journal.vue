<script setup lang="ts">
import {computed,ref} from 'vue'
import {ArrowRight,ArrowLeft,ChevronsLeftRight,RotateCcw} from '@lucide/vue'
import type {Film,Clue} from './game'
import {clock,places,describe} from './game'
import Still from './Still.vue'
import DialogPanel from './DialogPanel.vue'
const props=defineProps<{films:Film[];clues:Clue[];live:boolean;compare?:boolean}>()
const emit=defineEmits<{close:[];rewind:[steps:string[]];keep:[index:number]}>()
const index=ref(props.films.length-1)
const against=ref(Math.max(0,index.value-1))
const tab=ref<'roll'|'foot'|'day'|'compare'>(props.compare?'compare':'roll')
const roll=computed(()=>props.films[index.value])
const other=computed(()=>props.films[against.value])
const scene=ref<'shelter'|'metro'>('shelter')
const percent=ref(50)
function place(f:Film){
  return scene.value==='shelter'?f.reel.shelter:f.reel.caught?'train':'miss'
}
function line(f:Film){
  if(scene.value==='shelter')return f.reel.frames.find(s=>s.where.endsWith('站台'))?.line
  return clock(f.reel.platform)+' 抵达，'+(f.reel.caught?'赶上了末班地铁。':'列车已经离开。')
}
function choose(){
  if(index.value===against.value)against.value=index.value>0?index.value-1:1
}
function again(n:number){
  if(props.live&&!confirm('从这里重新走，当前还没发车的这一天会重置。相册中的星期一都会保留。'))return
  emit('rewind',roll.value.steps.slice(0,n))
}
const person=ref('')
const people=computed(()=>Array.from(new Set(roll.value?.reel.tracks.map(t=>t.person))))
</script>
<template>
<DialogPanel title="星期一的相册" wide @close="emit('close')">
  <nav class="tabs">
    <button :class="{selected:tab==='roll'}" @click="tab='roll'">相纸</button>
    <button v-if="films.length>1" :class="{selected:tab==='compare'}" @click="tab='compare'">重叠时间线</button>
    <button v-if="films.length" :class="{selected:tab==='foot'}" @click="tab='foot';person=''">人物足迹</button>
    <button :class="{selected:tab==='day'}" @click="tab='day'">行动与线索</button>
  </nav>
  <div v-if="roll&&tab==='compare'" class="compare">
    <div class="row spread">
      <select aria-label="左边的星期一" v-model="against">
        <option v-for="(_,i) in films" :key="i" :value="i" :disabled="index===i">第 {{i+1}} 次　{{clock(films[i].reel.depart)}}</option>
      </select>
      <select aria-label="右边的星期一" v-model="index" @change="choose">
        <option v-for="(_,i) in films" :key="i" :value="i" :disabled="against===i">第 {{i+1}} 次　{{clock(films[i].reel.depart)}}</option>
      </select>
    </div>
    <div class="wipe">
      <Still :scene="place(roll)"/>
      <Still :scene="place(other)" :style="{clipPath:'inset(0 '+(100-percent)+'% 0 0)'}"/>
      <div class="handle" :style="{left:percent+'%'}"><ChevronsLeftRight/></div>
      <input type="range" min="0" max="100" aria-label="拖动对照两次循环" v-model.number="percent"/>
    </div>
    <div class="row spread"><button class="line" @click="scene=scene==='shelter'?'metro':'shelter'">{{scene==='shelter'?'21:45　沿江路站台 · 切到地铁站':'21:56　江湾站 · 切到沿江路'}}</button><small>左右拖动</small></div>
    <div class="duo"><p>{{line(other)}}</p><p>{{line(roll)}}</p></div>
  </div>
  <template v-else-if="roll">
    <div class="row spread turn">
      <button aria-label="前一个星期一" :disabled="!index" @click="index--;choose();person=''"><ArrowLeft/></button>
      <span>第 {{index+1}} 个星期一　·　{{clock(roll.reel.depart)}} 发车</span>
      <button aria-label="后一个星期一" :disabled="index>=films.length-1" @click="index++;choose();person=''"><ArrowRight/></button>
    </div>
    <div v-if="tab==='roll'" class="spread album-spread">
      <div class="paper">
        <div class="portrait"><Still :scene="roll.reel.print"/></div>
        <span>{{roll.reel.caption}}</span>
      </div>
      <div>
        <p>{{roll.reel.frames.find(f=>f.where.endsWith('站台'))?.line}}</p>
        <p>{{roll.reel.frames.find(f=>f.where==='江湾地铁站')?.line}}</p>
        <button class="cta" @click="emit('keep',index)">把这天留到周二 <ArrowRight/></button>
        <button class="line" @click="again(roll.steps.indexOf('shift')+1)">回到发车前 <RotateCcw/></button>
      </div>
    </div>
    <section v-else-if="tab==='foot'">
      <div class="cast"><button :class="{selected:!person}" @click="person=''">所有人</button>
        <button v-for="p in people" :key="p" :class="{selected:person===p}" @click="person=p">{{p}}</button>
      </div>
      <p class="detail" v-for="(t,i) in roll.reel.tracks.filter(t=>!person||t.person===person)" :key="i">
        <time>{{clock(t.at)}}</time><b>{{t.person}}</b>{{t.line}}
      </p>
    </section>
    <section v-else>
      <p>从一次行动前重新出发，之前做过的事会重演。</p>
      <div class="cast"><button v-for="(s,i) in roll.steps" :key="i" @click="again(i)">{{i+1}}. {{describe(s)}} <RotateCcw/></button></div>
    </section>
  </template>
  <p v-else>发出第一趟末班车，今晚的照片会留在这里。</p>
  <section v-if="tab==='day'">
    <h3>这一轮发现的线索</h3>
    <p v-if="!clues.length">碰一碰身边的物件，线索会记在这里。</p>
    <p v-for="c in clues" :key="c.id" class="detail"><time>{{clock(c.at)}}</time><b>{{places[c.place]}}</b>{{c.text}}</p>
  </section>
</DialogPanel>
</template>
<style scoped>
.tabs,.cast{display:flex;gap:12px;flex-wrap:wrap;font-size:14px}
.tabs{border-bottom:1px solid #fff2;margin-bottom:12px;gap:0 22px}
.tabs button{color:#c9cfca;padding-bottom:12px}
.tabs .selected{border-bottom:1px solid var(--gold)}
.tabs .selected,.cast .selected,b{color:var(--gold)}
.turn{color:#bfcac7;font-size:13px}
.turn button{padding:10px}
.wipe{position:relative;aspect-ratio:2.07;overflow:hidden;margin:13px 0 3px}
.handle{width:1.5px;height:100%;background:#fff9ed;box-shadow:0 0 7px #0007;position:absolute}
.handle svg{position:absolute;top:50%;width:36px;height:36px;border-radius:50%;background:#f7efdb;color:#101b20;padding:6px;transform:translate(-50%,-50%)}
.wipe input{position:absolute;inset:0;margin:0;width:100%;height:100%;cursor:ew-resize;opacity:.01;touch-action:none}
.wipe:focus-within{outline:2px solid var(--gold)}
select{background:#253539;color:#fff6e3;padding:8px;border:0;border-radius:4px;font-size:13px}
.duo{display:grid;grid-template-columns:1fr 1fr;gap:18px;font-size:14px}
.duo p+p{border-left:1px solid #fff2;padding-left:18px}
.album-spread{display:grid;grid-template-columns:1fr 1fr;align-items:center;gap:7%;margin:16px 8px}
.portrait{aspect-ratio:1.46;position:relative}
.cast{gap:6px;margin:12px 0 20px}
.cast button{background:#e5e8ce0e;border-radius:4px;padding:9px;font-size:13px}
.cast svg{width:12px}
.detail{font-size:14px;border-bottom:1px solid #ffffff18;padding:8px 0;margin:4px 0}
.detail b,time{margin-right:12px}
time{font-family:Georgia,serif;color:#bbc9c4}
@media(max-width:610px){.album-spread{display:block}.paper{width:80%;margin:0 auto 24px}.tabs{gap:0 14px;font-size:13px}.wipe{aspect-ratio:1.56}select{font-size:12px;padding:6px}.duo p{font-size:13px}}
</style>
