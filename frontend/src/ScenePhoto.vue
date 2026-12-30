<script setup lang="ts">
import {computed,ref,watch} from 'vue'
import {photos,type Photo} from './scenery'
import PianoPage from './PianoPage.vue'

const props=defineProps<{photo:Photo}>()
const emit=defineEmits<{unavailable:[]}>()
const still=computed(()=>photos[props.photo])
const missing=ref(false)
watch(()=>still.value.src,()=>missing.value=false)
</script>

<template>
  <span class="photo" :data-photo="photo">
    <Transition name="dissolve">
      <img v-if="!missing" :key="photo" :src="still.src" :alt="still.alt" draggable="false"
        :class="{atlas:still.x!==50}"
        :style="{'--x':still.x+'%','--y':still.y+'%'}" @error="missing=true;emit('unavailable')"/>
    </Transition>
    <span v-if="photo==='marked' && !missing" class="piano-frame"><PianoPage/></span>
  </span>
</template>

<style scoped>
.photo{position:absolute;inset:0;display:block;overflow:hidden;background:#35342c}
.photo[data-photo=marked]{container-type:size}
/* Keep the pencil circle on the stand as the same atlas tile is cropped for different displays. */
.piano-frame{position:absolute;left:50%;top:50%;translate:-50% -50%;aspect-ratio:1672/941;pointer-events:none}
/* Expand the image box to the whole atlas before shifting the photo and page together. */
.photo[data-photo=marked] :is(.piano-frame,img.atlas){
  --tile:max(102cqw,102cqh * 1672 / 941);
  width:var(--tile);margin-left:clamp(-.065 * var(--tile),50cqw - var(--tile) / 2,0px)
}
.photo[data-photo=marked] img.atlas{width:calc(2 * var(--tile))}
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
