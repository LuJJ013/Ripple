<script setup lang="ts">
import {computed} from 'vue'
import type {Effect} from './sceneObjects'

const props=defineProps<{effect:Effect;position:number}>()
const string=computed(()=>Math.min(5,Math.floor(props.position*6)))
const tint=computed(()=>['#cf9316','#983b2a','#476638','#365778','#48353f'][Math.min(4,Math.floor(props.position*5))])
</script>

<template>
  <g v-if="effect==='paint'" class="wash" transform="translate(541 268) rotate(-22)">
    <path fill="#718338" d="M-2 6Q-9 -51 -66 -49Q-48 7 -2 6"/>
    <path fill="#476735" d="M-2 6Q16 -42 45 -24Q34 2 -2 6"/>
    <path stroke="#675136" fill="none" d="M-60 -45Q-7 -1 -2 6L22 68M-2 6Q21 -21 41 -21"/>
    <path stroke="#b5c469" fill="none" opacity=".75" d="M-30 -20L-52 -27M-22 -14L-26 -28M16 -10L30 -8"/>
  </g>
  <g v-else-if="effect==='swatch'" :stroke="tint" fill="none" stroke-linecap="round" transform="translate(496 174) rotate(6)">
    <path v-for="n in 3" :key="n" class="line" pathLength="1" :opacity="1-n*.21" :stroke-width="12-n"
      :transform="'translate('+((n-1)*29)+' 0)'" d="M-2 0L-8 26 4 1 1 18"/>
  </g>
  <g v-else-if="effect==='steps'" fill="#fff0c5" opacity=".68">
    <g v-for="i in 6" :key="i" :transform="'translate('+((i%2?10:-13)-5*i)+' '+(-i*22+26)+') scale('+(1.16-.115*i)+')'">
      <path class="track" :style="{'animation-delay':i*.13+'s'}" d="M-7 1Q-16 -18 -2 -20Q8 -21 7 -9L5 1ZM-6 5h11V13Q-4 18 -6 13Z"/>
    </g>
  </g>
  <g v-else-if="effect==='flag'" class="unfurl">
    <path d="M0 0v-57" stroke="#775437" stroke-width="3"/>
    <path d="M1 -56q19 -9 42 0l-12 10 9 12q-20 -6 -39 0Z" fill="#bb532d" stroke="#ffe0ac"/>
    <circle r="5" fill="#ffebc1"/>
  </g>
  <g v-else-if="effect==='string'" :transform="'translate('+(313+8.4*string)+' 136)'">
    <path d="M0 0L19 156" stroke="#fff3c8" stroke-width="2.3" class="vibrate"/>
    <path class="ring" d="M-8 36Q-19 48 -7 59M25 36Q38 49 28 57" stroke="#fff6cf" stroke-width="2" fill="none"/>
  </g>
  <g v-else-if="effect==='score'" fill="none" stroke="#973d25" stroke-width="2.3" stroke-linecap="round">
    <path class="line" pathLength="1" d="M25 -10C11 -18 -37 -15 -35 3S41 12 36 -5Q32 -15 11 -11"/>
  </g>
  <g v-else-if="effect==='sail'" class="drift">
    <path fill="#f4ead3" d="M-17 0H17L10 6h-22ZM-10 -3 1 -28V-3ZM4 -22 14 -3H4Z"/>
    <path stroke="#fcf6df" d="M-60 8L-4 6M-45 11H-16" opacity=".7"/>
    <path stroke="#644c35" d="M2 1V-30"/>
  </g>
  <g v-else-if="effect==='bell'" class="ring" stroke="#fff5d8" stroke-linecap="round" stroke-width="2.7" fill="none">
    <path d="M-17 -8Q-22 -1 -18 9M-26 -17Q-37 -4 -28 14M17 -8Q22 -1 18 9M26 -17Q37 -4 28 14"/>
  </g>
  <g v-else-if="effect==='water'" fill="none" stroke="#f0ffff">
    <ellipse rx="39" ry="5" fill="#a8c1be" opacity=".65"/>
    <ellipse class="ripple" rx="29" ry="4.5" stroke-width="2"/>
    <ellipse class="ripple" rx="16" ry="2.5" stroke-width="1.6"/>
    <path class="splash" fill="#c2dad5" d="M0 -36Q-10 -23 0 -22Q10 -23 0 -36"/>
  </g>
  <path v-else-if="effect==='clock'" class="second-hand" d="M-3 3L18 -15" stroke="#9d3c27" stroke-width="2"/>
  <path v-else-if="effect==='shade'" d="M0 0H836V470.5H0Z" fill="#0b152be0" opacity=".78"/>
  <g v-else-if="effect==='silence'" transform="skewX(15) rotate(17)" stroke="#fcf0d1" fill="none" stroke-width="3.5" stroke-linecap="round">
    <path class="line" pathLength="1" d="M-17 8H18Q13 4 13 -7Q10 -24 -3 -21M-13 -15Q-13 5 -17 8M-5 14Q0 21 6 14M-23 -21 22 18"/>
  </g>
  <g v-else-if="effect==='orange'" transform="translate(-72 41) rotate(-12)" class="segment">
    <path fill="#e28b28" stroke="#ffe0a4" stroke-width="3" d="M-28 -7Q-23 22 6 18Q25 15 30 -5Q21 -15 -28 -7Z"/>
    <path stroke="#ffd99d" fill="none" d="M-23 -4Q-12 17 4 14M-21 -6Q-5 14 22 2M-12 -7Q1 6 20 8"/>
  </g>
  <path v-else-if="effect==='key'" :transform="'translate('+(289+position*349)+' 285)'" fill="#ffebb1" class="strike-key" d="M-4 0H4L5 11H-5Z"/>
</template>

<style scoped>
.wash{opacity:.78}
.ring,.strike-key{filter:drop-shadow(0 1px 3px #844727)}
.segment,.unfurl{filter:drop-shadow(0 2px 2px #3016087a)}
@media(prefers-reduced-motion:no-preference){
 .wash,.unfurl,.segment{animation:bloom .86s cubic-bezier(.23,.82,.18,1)}
 .line{stroke-dasharray:1;animation:mark .6s ease-out}
 .track{animation:step .26s ease-out backwards}
 .vibrate{animation:tremble .085s 8 alternate ease-in-out;transform-box:fill-box;transform-origin:50% 50%}
 .ring{animation:ring .85s ease-out}
 .drift{animation:sail 13s ease-in-out infinite alternate}
 .splash{animation:water .85s ease-in-out infinite}
 .ripple{animation:ring .85s ease-out infinite}
 .second-hand{animation:second 6s steps(12) infinite}
 .strike-key{animation:step .2s ease-out}
 @keyframes mark{from{stroke-dashoffset:1}}
 @keyframes bloom{from{scale:.44;opacity:0}}
 @keyframes step{from{translate:0 -9px;opacity:0}}
 @keyframes tremble{from{translate:0 0}50%{translate:4px 0;rotate:1deg}to{translate:-3px 0}}
 @keyframes ring{from{scale:.35;opacity:.2}65%{scale:1.25;opacity:1}}
 @keyframes sail{to{translate:60px -2px}}
 @keyframes water{from{translate:0 -4px;opacity:0}40%{opacity:1}to{translate:0 25px;opacity:0}}
 @keyframes second{to{rotate:1turn}}
}
</style>
