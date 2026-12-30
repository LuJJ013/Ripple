<script setup lang="ts">
import type {Spot} from './sceneObjects'
import PlaceGesture from './PlaceGesture.vue'
defineProps<{spot:Spot;position:number}>()
</script>

<template>
  <svg class="touch" :data-effect="spot.effect" viewBox="0 0 836 470.5" preserveAspectRatio="none" aria-hidden="true">
    <g :transform="spot.at?'translate('+spot.at.join(' ')+')':undefined">
      <g v-if="spot.effect==='pencil'" class="pencil" transform="translate(253 337) skewX(-16) rotate(-5)">
        <path class="trace" pathLength="1" d="M48 -9C7 -24 -86 -16 -76 4S92 18 82 -2Q77 -16 31 -13"/>
        <path class="trace second" pathLength="1" d="M-80 33Q-47 30 32 34"/>
      </g>
      <g v-else-if="spot.effect==='bookmark'" transform="translate(681 280) skewX(25) rotate(-2)" class="shadow">
        <g class="drop">
          <path fill="#973d29" d="M-13 0h29v65L2 53l-15 13Z"/>
          <path fill="none" stroke="#e29969" stroke-width="1.4" d="M-10 0v58L2 48l11 10V0"/>
          <path fill="#fff0c1" opacity=".75" d="M-3 17 1 8l4 9-4 8Z"/>
        </g>
      </g>
      <g v-else-if="spot.effect==='keyboard'">
        <path fill="#ffde98" opacity=".46" d="M462 320 309 290 477 251Z" style="filter:blur(12px)"/>
        <g transform="translate(403 299) skewX(-32) rotate(10)" fill="#fff3cf">
          <rect v-for="n in 3" :key="n" class="key" :x="15*n-20" :y="n===2?-4:4" rx="2" width="13" height="6"
            :style="{'animation-delay':(n-1)*.16+'s'}"/>
        </g>
        <g transform="translate(575 193) skewX(-12)" class="glow">
          <path stroke="#fff2cf" stroke-width="4" stroke-linecap="round" d="m-19 -7 10 9-10 9"/>
          <path stroke="#fff2cf" stroke-width="3" class="cursor" d="M-3 10h20"/>
        </g>
      </g>
      <g v-else-if="spot.effect==='notes'" transform="matrix(1 .2 -.74 .49 390 400)" class="graphite">
        <path class="trace" pathLength="1" d="M-28 -12h53M-27 0h24l3 3 6-4 14 2M-27 13h26"/>
      </g>
      <g v-else-if="spot.effect==='file'" transform="matrix(.89 -.37 .65 .4 290 373)">
        <g class="drop shadow">
          <path fill="#f5e9cd" d="M-59 -105H53l14 14V6H-59Z"/>
          <path fill="#cfbd9a" d="M53 -105v14h14"/>
          <path stroke="#69604e" stroke-width="4" d="M-44 -83h47"/>
          <path stroke="#968875" stroke-width="2" d="M-44 -66h89M-44 -56h81M-44 -46h64M-44 -36h78M-44 -26h52"/>
          <path class="pencil trace second" pathLength="1" d="M-44 -32h53"/>
        </g>
      </g>
      <g v-else-if="spot.effect==='route'" class="glow">
        <path class="trace" stroke-dasharray="1" pathLength="1" fill="none" stroke="#ffe0a1" stroke-width="3"
          d="M437 228Q454 198 491 205T552 171Q568 148 613 161T666 127"/>
        <g fill="#fff1ce" stroke="#8e602f" stroke-width="1.5"><circle cx="437" cy="228" r="6"/><circle cx="666" cy="127" r="6"/></g>
      </g>
      <g v-else-if="spot.effect==='leaf'" class="fall shadow">
        <path fill="#77742e" d="M0 0Q-36 -9 -41 -47Q0 -45 0 0"/>
        <path fill="#968737" d="M0 0Q-5 -34 -41 -47Q2 -46 0 0"/>
        <path d="M5 10Q-8 -20 -37 -44" stroke="#d5b46e" fill="none" stroke-width="1.6"/>
      </g>
      <g v-else-if="spot.effect==='tag'" transform="translate(635 238) rotate(13)">
        <g class="swing shadow">
          <path fill="#c29252" stroke="#81562e" d="M-21 44 -10 33H10L21 44V99H-21Z"/>
          <rect x="-17" y="51" width="34" height="41" fill="#f6e6c5"/>
          <path d="M-12 61h23M-12 71h17M-12 82h23" stroke="#bb9971"/>
          <circle cy="41" r="4" fill="#39291d" stroke="#f5ca7e" stroke-width="2"/>
          <path d="M0 41Q-11 -4 -2 -7T0 41" fill="none" stroke="#dfc28b" stroke-width="2"/>
        </g>
      </g>
      <g v-else-if="spot.effect==='checklist'||spot.effect==='calendar'" class="shadow" transform="rotate(-5)">
        <g class="drop">
          <path fill="#f7e6b8" d="M-36 -20H36V38L25 49H-36Z"/>
          <path fill="#ceaf79" d="M25 49V38H36Z"/>
          <path stroke="#edce95" stroke-width="13" opacity=".78" d="M-17 -20H18"/>
          <g v-if="spot.effect==='calendar'" stroke="#ad9568" fill="none" transform="translate(-26 0)">
            <path d="M0 0H52V32H0ZM0 10H52M0 21H52M13 0V32M26 0V32M39 0V32"/>
            <path class="trace pencil" pathLength="1" d="M41 9C15 4 21 29 38 22S39 4 32 7"/>
          </g>
          <g v-else stroke="#ab8d61" fill="none">
            <path d="M-23 -3h8v8h-8ZM-23 11h8v8h-8ZM-23 25h8v8h-8ZM-9 1h30M-9 15h25M-9 29h27"/>
            <path class="trace pencil" pathLength="1" d="M-24 1l4 4 9-12"/>
          </g>
        </g>
      </g>
      <g v-else-if="spot.effect==='chopsticks'" transform="translate(447 407) rotate(2)">
        <g class="drop shadow">
          <path v-for="i in 2" :key="i" :transform="'translate(0 '+(i-1)*10+')'" fill="#b77842" stroke="#6e4328" stroke-width="1.4"
            d="M-111 -2Q-115 0 -111 2L110 4Q114 0 110 -4Z"/>
          <path stroke="#ffdfa8" opacity=".55" stroke-width="1.5" d="M-103 -1H108M-103 9H108"/>
        </g>
      </g>
      <g v-else-if="spot.effect==='ink'" class="graphite" transform="skewX(-18) rotate(-5)">
        <path class="trace" pathLength="1" d="M-29 -7q7 -6 10 1t8 -3l6 4 9-3 8 1 6-4 9 3M-29 2l6 -1 4 2 5-6 5 5 9-2 9 2 6-3 10 3M-29 10q16 -3 34 0"/>
      </g>
      <g v-else-if="spot.effect==='sun'" class="sunlight">
        <path fill="#ffeaab" opacity=".46" d="M-123 42 92 -108 111 295 -348 352Z"/>
        <ellipse fill="#fff7da" rx="123" ry="104" opacity=".5"/>
      </g>
      <PlaceGesture v-else :effect="spot.effect" :position="position"/>
    </g>
    <g v-if="spot.effect==='flask'">
      <path fill="#c8b9a3" stroke="#6b6559" d="M90 146 91 118Q120 109 159 119L161 147Q120 155 90 146Z"/>
      <ellipse cx="125" cy="118" rx="34" ry="7" fill="#453b30" stroke="#e7dfcf" stroke-width="5"/>
      <g transform="translate(90 121) rotate(-56)" class="shadow">
        <path fill="#d3c3a8" d="M0 1V-9Q0 -18 18 -20L58 -17Q71 -16 71 -7V4Z"/>
        <ellipse cx="36" cy="3" rx="36" ry="10" fill="#7a6d5c" stroke="#e2d7bd" stroke-width="3"/>
        <ellipse cx="36" cy="4" rx="23" ry="7" fill="#e5dac5"/>
      </g>
    </g>
    <g v-if="spot.effect==='steam'||spot.effect==='flask'" :transform="spot.at?'translate('+spot.at.join(' ')+')':'translate(125 116)'">
      <path v-for="n in 3" :key="n" class="steam" :style="{'animation-delay':(-n*1.24)+'s'}"
        :transform="'translate('+(n-2)*16+' 0) scale(1 '+(.68+n*.085)+')'"
        d="M0 0C28 -27 -22 -50 0 -79Q12 -96 0 -107"/>
    </g>
  </svg>
</template>

<style scoped>
.touch{position:absolute;inset:0;width:100%;height:100%;pointer-events:none}
.shadow{filter:drop-shadow(1px 3px 2px #1b100788)}
.glow{filter:drop-shadow(0 0 4px #b17325) drop-shadow(0 0 12px #ffe49b)}
.pencil,.graphite{fill:none;stroke:#aa4225;stroke-width:2.6;stroke-linecap:round;stroke-linejoin:round;opacity:.85}
.graphite{stroke:#50412f;stroke-width:1.8}
.steam{fill:none;stroke:#fff9e8;opacity:.55;stroke-width:6;filter:blur(3.5px)}
.sunlight{filter:blur(28px)}
.fall{translate:-103px 172px;rotate:-38deg}
@media(prefers-reduced-motion:no-preference){
 .touch{animation:touch-in .23s ease-out}
 .trace{stroke-dasharray:1;animation:write .72s ease-out backwards}
 .second{animation-delay:.45s}
 .key{animation:press .45s ease-in-out backwards}
 .cursor{animation:blink 1.1s steps(2) infinite}
 .drop{animation:place .49s cubic-bezier(.24,.76,.43,1.16)}
 .swing{animation:swing 1.4s ease-out}
 .fall{animation:fall 1.9s ease-in-out}
 .steam{animation:steam 4.3s ease-in-out infinite}
 .sunlight{animation:warm 5.8s ease-in-out infinite alternate}
 @keyframes touch-in{from{opacity:0}}
 @keyframes write{from{stroke-dashoffset:1}to{stroke-dashoffset:0}}
 @keyframes press{from{opacity:0}50%{translate:0 2px}}
 @keyframes blink{50%{opacity:0}}
 @keyframes place{from{translate:0 -23px;opacity:.2}}
 @keyframes swing{from{rotate:-46deg}30%{rotate:22deg}58%{rotate:-10deg}80%{rotate:4deg}}
 @keyframes fall{from{translate:0 0;rotate:57deg}40%{translate:-88px 69px;rotate:-27deg}63%{translate:-61px 107px;rotate:61deg}}
 @keyframes steam{0%,100%{opacity:0}35%{opacity:.62}to{translate:-14px -36px}}
 @keyframes warm{from{opacity:.9}to{opacity:.48;translate:-12px 0}}
}
</style>
