<script setup lang="ts">
import {onMounted,ref} from 'vue'
import {X} from '@lucide/vue'
defineProps<{title:string;wide?:boolean}>()
defineEmits<{close:[]}>()
const box=ref<HTMLDialogElement>()
onMounted(()=>box.value?.showModal())
</script>
<template>
  <dialog ref="box" :class="{wide}" :aria-label="title" @cancel.prevent="$emit('close')" @click.self="$emit('close')">
    <section class="inside">
      <div class="row top"><h2>{{title}}</h2><button class="circle" aria-label="关闭" @click="$emit('close')"><X/></button></div>
      <slot/>
    </section>
  </dialog>
</template>
<style scoped>
dialog{margin:auto;border:none;padding:0;border-radius:4px;width:min(500px,92vw);max-width:none;max-height:92dvh;background:#182124;color:#faf4e6;box-shadow:0 24px 95px #0006;overscroll-behavior:contain}
dialog.wide{width:min(875px,94vw)}
dialog::backdrop{background:#050d10ab;backdrop-filter:blur(12px)}
.inside{padding:clamp(17px,3vw,36px)}
.top{justify-content:space-between;margin-bottom:20px}
h2{font:400 clamp(22px,2.1vw,30px)/1.3 var(--serif);letter-spacing:.08em;margin:0}
</style>
