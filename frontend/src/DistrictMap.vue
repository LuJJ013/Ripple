<script setup lang="ts">
import {computed} from 'vue'
import {BusFront,Clock3,Footprints,ArrowRight} from '@lucide/vue'
import {clock,places,type World} from './game'
import DialogPanel from './DialogPanel.vue'
const props=defineProps<{world:World}>()
defineEmits<{go:[id:string];close:[]}>()
const locations=[['room',22,86],['print',22,68],['flower',22,50],['studio',22,32],['metro',22,14],
                 ['street',67,49],['park',67,19]] as const
const options=computed(()=>new Map(props.world.options.map(o=>[o.id,o])))
const travel=(id:string)=>options.value.get('go-'+id)
</script>
<template>
  <DialogPanel title="沿江路" wide @close="$emit('close')">
    <div class="route">
      <div class="map">
        <svg viewBox="0 0 500 420" preserveAspectRatio="none" aria-hidden="true">
          <path fill="#7ca6a3" d="M384 0 Q428 233 450 420H500V0Z"/>
          <path d="M210 0L240 420M320 0L352 420M0 158L410 138M0 302L437 278" stroke-width="10" stroke="#f7f2de" fill="none"/>
          <path d="M266 0L293 420" stroke-width="3" stroke="#987f68" stroke-dasharray="12 8" fill="none"/>
          <g stroke="#978e75" fill="none" stroke-width="2">
            <path d="M42 28H176V95H42ZM42 110H185V152H42ZM42 174H183V250H42ZM42 270H186V307H42ZM42 333H185V390H42Z"/>
          </g>
          <path d="M294 13L374 12L390 132L304 133Z" fill="#8ba077"/>
          <g fill="#95aa83"><circle v-for="i in 11" :key="i" :cx="346+2*i" :cy="148+i*23" :r="6+i%3"/></g>
        </svg>
        <button v-for="[id,x,y] in locations" :key="id" :style="{left:x+'%',top:y+'%'}"
          :disabled="world.place!==id&&!travel(id)" :class="{here:world.place===id}" :data-place="id" @click="$emit('go',id)">
          {{places[id]}}<small v-if="world.place===id">你在这里</small>
          <small v-else-if="travel(id)">{{clock(travel(id)!.until)}} 抵达</small>
        </button>
        <span>江　湾</span>
      </div>
      <div class="side">
        <p class="row"><Clock3/>星期一　{{clock(world.time)}}</p>
        <p class="instruction"><Footprints/>点地点可以直接走过去。也可以关掉地图，自己沿街走。</p>
        <div class="time">
          <button v-for="o in world.options.filter(a=>a.id.startsWith('skip-'))" :key="o.id"
            @click="$emit('go',o.id)">等到 {{clock(o.until)}}</button>
        </div>
        <button class="cta" @click="$emit('go','shift')"><BusFront/>去接末班车<ArrowRight/></button>
      </div>
    </div>
  </DialogPanel>
</template>
<style scoped>
.route{display:grid;grid-template-columns:1.55fr 1fr;gap:26px}
.map{position:relative;background:#e7ddc8;min-height:342px;aspect-ratio:1.24;width:100%;border:6px solid #eee6d5;overflow:hidden}
.map>svg{position:absolute;width:100%;height:100%}
.map button{position:absolute;translate:-50% -50%;min-height:45px;min-width:98px;padding:4px 6px;display:grid;justify-items:center;gap:1px;background:#f9f3e3;color:#323934;border:1px solid #88745155;box-shadow:0 4px 7px #48331918}
.map button.here,.map button:enabled:hover{color:#fff6de;background:#305854}
.map small{font:11px/1.2 var(--sans);opacity:.76}
.map span{position:absolute;right:2%;top:15%;color:#d6f3ec;writing-mode:vertical-rl}
.side{align-self:center}
.side>p:first-child{color:var(--gold);margin:0 0 12px}
.instruction{font-size:14px;line-height:1.9;color:#c4cdca}
.instruction svg{vertical-align:middle;margin-right:6px}
.time{display:flex;flex-wrap:wrap;gap:6px;margin:14px 0}
.time button{padding:8px;border:1px solid #ffffff36;font-size:13px;border-radius:4px}
@media(max-width:660px){.route{display:block}.map{aspect-ratio:1.14;min-height:290px;border-width:3px}.map button{min-width:82px;font-size:12px;gap:1px}.side{margin-top:15px}.instruction{display:none}.time{margin:10px 0}.time button{font-size:12px;padding:7px}}
</style>
