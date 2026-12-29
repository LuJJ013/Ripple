<script setup lang="ts">
import {computed,ref,watch} from 'vue'
import {ArrowRight} from '@lucide/vue'
import type {Moment,Path} from './path'
import type {Alternative} from './branches'
import type {Origin} from './archive'
import {defaultDesign,preferredDesign,type Design} from './choiceDesign'
import ChoicePanel from './ChoicePanel.vue'

const props=defineProps<{path:Path;events:Moment[];origin:Origin;busy:boolean;full:boolean;month?:number;focus:string;preview?:boolean;design?:Design}>()
const savedDesign=preferredDesign() ?? defaultDesign
const design=computed(()=>props.design ?? savedDesign)
const emit=defineEmits<{fork:[choice:Alternative];manage:[]}>()
const points=computed(()=>props.events.filter(e=>e.decision))
const month=ref(props.month ?? points.value[0]?.month ?? 0)
const point=computed(()=>points.value.find(e=>e.month===month.value))
const options=computed(()=>point.value?.decision?.options.filter(o=>o.id!==point.value?.selected) ?? [])
const selection=ref<string>()
const answer=computed(()=>options.value.length===1 ? options.value[0].id : selection.value)
const compareFirst=computed(()=>props.preview && props.path.through===12 && month.value<12)
const more=ref(false)
watch(month,()=>{
  selection.value=undefined
  more.value=false
})
function branch(mode:'manual'|'matched'){
  if(point.value && answer.value && !props.busy && !props.full)
    emit('fork',{point:point.value,answer:answer.value,mode})
}
</script>

<template>
  <div v-if="!point" class="sheet">
    <h3>第一次选择还没发生</h3>
    <p>回到推演，做完一次决定，就能从这里走另一条路。</p>
  </div>
  <template v-else>
    <ChoicePanel :key="month" :design="design" :full="full" @manage="emit('manage')" :path="path" :origin="origin" :point="point" :points="points"
      :options="options" :focus="focus" :answer="answer" :busy="busy" :more="more" :compare="compareFirst"
      :demo="preview" :following="events[month]" :advanced="!!$slots.default && month<path.years*12"
      @select="selection=$event" @month="month=$event" @more="more=!more" @go="branch(compareFirst?'matched':'manual')"/>
    <div v-if="more && answer" class="other-ways">
      <template v-if="!full && path.through>month">
        <p>{{compareFirst?'想自己走下去？可以从这个月重新做决定。':'沿用原来的时间安排和外部际遇，让人物自动走到同一个月，再把两条路放在一起看。'}}</p>
        <button class="link" @click="branch(compareFirst?'manual':'matched')" :disabled="busy">
          {{compareFirst?'沿这条路继续':'对照到第 '+path.through+' 个月'}} <ArrowRight/>
        </button>
      </template>
      <slot :point="point" :answer="answer"/>
    </div>
  </template>
</template>

<style scoped>
.other-ways{border-top:1px solid var(--line);color:var(--muted);font-size:14px;padding-bottom:20px}
.other-ways p{margin:16px 0 2px}
</style>
