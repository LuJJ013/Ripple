<script setup lang="ts">
defineProps<{drawing?:boolean}>()
</script>

<template>
  <span class="paper" :class="{drawing}" aria-hidden="true">
    <svg v-for="side in 2" :key="side" class="page" viewBox="0 0 100 106" preserveAspectRatio="none">
      <g v-for="i in 3" :key="i" :transform="'translate(8 '+(i*31-20)+')'">
        <path class="staff" d="M0 0H84M0 2H84M0 4H84M0 6H84M0 8H84M0 14H84M0 16H84M0 18H84M0 20H84M0 22H84M0 0V22M42 0V22M84 0V22"/>
        <path class="ink" :stroke-dashoffset="i*7+side*3" d="M2 4Q24 2 41 5T82 4M2 18Q22 21 41 18T82 19"/>
        <path class="ink" stroke-width="1.2" :stroke-dashoffset="i*2+side" d="M2 6H82M2 16H82"/>
      </g>
    </svg>
    <svg class="circle" viewBox="0 0 60 48"><path d="M41 6C19 -1 0 13 7 31S60 44 54 18C51 6 32 4 22 9"/></svg>
  </span>
</template>

<style scoped>
.paper{display:flex;position:absolute;left:48%;width:17%;height:16%;top:36.5%;filter:drop-shadow(0 4px 3px #1e0d0577);transform:perspective(400px) rotateX(12deg)}
.page{width:50%;height:100%;fill:none;stroke:#503f32;box-shadow:0 2px 0 #ae9570,inset 0 -2px 5px #4e31152b;background:linear-gradient(94deg,#c8af87,#e9d3a9 28%,#e0caa2 74%,#bca279 94%,#816444);border-radius:1% 42% 4% 0 / 1% 3% 2% 0;transform:rotate(1deg);transform-origin:right bottom}
.page+.page{background:linear-gradient(94deg,#a18560,#e5ceaa 9%,#f4e2bd 62%,#e0c59c);border-radius:42% 1% 0 4% / 3% 1% 0 2%;transform:rotate(-1deg);transform-origin:left bottom}
.staff{stroke-width:.45;opacity:.6}
.ink{stroke-width:2;stroke-dasharray:1 1 2 5 1 2 1 4 3 1 1 3 2 6;opacity:.76}
.circle{position:absolute;left:57%;width:29%;height:43%;top:27%;fill:none;stroke:#934026;stroke-width:2.7;stroke-linecap:round}
@media(prefers-reduced-motion:no-preference){
  .drawing{animation:open-page .45s ease-out}
  .drawing .circle path{stroke-dasharray:170;animation:pencil .9s ease-out}
  @keyframes pencil{from{stroke-dashoffset:170}to{stroke-dashoffset:0}}
  @keyframes open-page{from{opacity:0;translate:0 5px}}
}
</style>
