<script setup lang="ts">
import ScenePhoto from './ScenePhoto.vue'
import type {Photo} from './scenery'

defineProps<{photos:Photo[];inline?:boolean}>()
</script>

<template>
  <div aria-hidden="true" :class="[inline?'scene-setting':'story-backdrop',{paired:photos.length>1}]">
    <ScenePhoto v-for="(photo,i) in photos" :key="i" :photo="photo"/>
  </div>
</template>

<style scoped>
.story-backdrop,.scene-setting{position:fixed;inset:0;pointer-events:none;z-index:-1;overflow:hidden;background:#25251e}
.scene-setting{position:absolute;z-index:0}
.paired{background:#e3ded0}
.paired .photo:first-child{right:50%}
.paired .photo:last-child{left:calc(50% + 1px)}
@media(min-width:901px){
  .scene-setting.paired .photo:first-child{right:0;bottom:50%}
  .scene-setting.paired .photo:last-child{left:0;top:calc(50% + 1px)}
}
.story-backdrop:after{content:"";position:absolute;inset:0;background:linear-gradient(100deg,#141411dd 4%,#181713a8 48%,#16151159 90%),linear-gradient(#11120e55,transparent 32%,#12120e19 64%,#10110dc4)}
@media(max-width:750px){
  .story-backdrop:after{background:linear-gradient(165deg,#14130fe3,#16171282 62%,#10100ddb)}
}
</style>
