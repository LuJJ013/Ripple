<script setup lang="ts">
import {computed,ref,watch} from 'vue'
import {source,tile} from './game'
const props=defineProps<{scene:string}>()
const part=computed(()=>tile[props.scene]?.[1])
const failed=ref(false)
watch(()=>props.scene,()=>failed.value=false)
</script>
<template>
  <span class="still" aria-hidden="true" :data-photo="scene">
    <img v-if="!failed" :src="source(scene)" alt="" draggable="false" @error="failed=true"
      :style="part===undefined?{}:{'--x':part%2?'75%':'25%','--y':part>1?'75%':'25%'}" :class="{tile:part!==undefined}">
    <span v-if="scene==='waiting'" class="florist standing"></span>
  </span>
</template>
<style scoped>
.still{position:absolute;display:block;overflow:hidden;inset:0;background:linear-gradient(145deg,#263c40,#483625);pointer-events:none}
img{position:absolute;inset:0;width:100%;height:100%;object-fit:cover;user-select:none}
img.tile{width:202%;height:202%;left:50%;top:50%;translate:calc(var(--x) * -1) calc(var(--y) * -1);object-position:var(--x) var(--y)}
.standing{height:44%;bottom:21%;left:52%}
</style>
