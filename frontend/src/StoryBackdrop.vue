<script setup lang="ts">
import ScenePhoto from './ScenePhoto.vue'
import type {Photo} from './scenery'

defineProps<{photos:Photo[]}>()
</script>

<template>
  <div aria-hidden="true" class="story-backdrop" :class="{paired:photos.length>1}">
    <ScenePhoto v-for="(photo,i) in photos" :key="i" :photo="photo"/>
  </div>
</template>

<style scoped>
.story-backdrop{position:fixed;inset:0;pointer-events:none;z-index:-1;overflow:hidden;background:#25251e}
.paired{background:#e3ded0}
.paired .photo:first-child{right:50%}
.paired .photo:last-child{left:calc(50% + 1px)}
.story-backdrop:after{content:"";position:absolute;inset:0;background:linear-gradient(100deg,#141411dd 4%,#181713a8 48%,#16151159 90%),linear-gradient(#11120e55,transparent 32%,#12120e19 64%,#10110dc4)}
@media(max-width:750px){
  .story-backdrop:after{background:linear-gradient(165deg,#14130fe3,#16171282 62%,#10100ddb)}
}
</style>
