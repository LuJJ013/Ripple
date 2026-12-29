<script setup lang="ts">
import {computed,ref,watch} from 'vue'
import {photos,type Photo} from './scenery'

const props=defineProps<{photo:Photo}>()
const still=computed(()=>photos[props.photo])
const missing=ref(false)
watch(()=>still.value.src,()=>missing.value=false)
</script>

<template>
  <span class="photo" :data-photo="photo">
    <Transition name="dissolve">
      <img v-if="!missing" :key="photo" :src="still.src" :alt="still.alt" draggable="false"
        :class="{atlas:still.x!==50}"
        :style="{'--x':still.x+'%','--y':still.y+'%'}" @error="missing=true"/>
    </Transition>
  </span>
</template>

<style scoped>
.photo{position:absolute;inset:0;display:block;overflow:hidden;background:#35342c}
/* Align the center of a single tile with the frame, including on portrait screens. */
img{position:absolute;width:100%;height:100%;inset:0;object-fit:cover}
img.atlas{width:204%;height:204%;left:50%;top:50%;translate:calc(-1 * var(--x)) calc(-1 * var(--y));object-position:var(--x) var(--y)}
@media(prefers-reduced-motion:no-preference){
 .dissolve-enter-active{transition:opacity .42s ease}
 .dissolve-enter-from{opacity:0}
 .dissolve-leave-active{transition:opacity .24s .18s}
 .dissolve-leave-to{opacity:0}
}
</style>
