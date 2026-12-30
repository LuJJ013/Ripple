<script setup lang="ts">
import {defineAsyncComponent,nextTick,ref} from 'vue'
import {ArrowRight} from '@lucide/vue'

const Evening=defineAsyncComponent(()=>import('./PianoEvening.vue'))
defineProps<{busy:boolean}>()
const emit=defineEmits<{answer:[id:string]}>()
const viewer=ref<HTMLDialogElement>()
const entered=ref(false)
async function enter(){
  entered.value=true
  await nextTick()
  viewer.value?.showModal()
}
function choose(id:string){
  viewer.value?.close()
  emit('answer',id)
}
</script>

<template>
  <button class="enter-room" :disabled="busy" @click="enter" aria-haspopup="dialog">走到琴边 <ArrowRight/></button>
  <Teleport to="body">
    <dialog v-if="entered" ref="viewer" class="piano-room" aria-label="那两小节" @close="entered=false">
      <Evening story @answer="choose" @leave="viewer?.close()"/>
    </dialog>
  </Teleport>
</template>

<style scoped>
.enter-room{margin-top:14px;font-weight:500;gap:18px;color:var(--gold)}
.chat-conversation .enter-room{margin-left:auto;padding:12px 22px;background:#345f4e;border-radius:28px;color:white}
.chat-conversation .enter-room:hover:enabled{background:#294c40;color:white}
.piano-room{width:100%;height:100%;max-width:none;max-height:none;background:#151411;border:none;padding:0;overscroll-behavior:contain}
.piano-room::backdrop{background:#151411}
</style>
