<script setup lang="ts">
import {useId} from 'vue'
defineProps<{warm:boolean;study?:boolean}>()
const id=useId()
</script>

<template>
  <svg class="art" viewBox="0 0 600 154" preserveAspectRatio="xMidYMid slice" aria-hidden="true">
    <defs>
      <linearGradient :id="id" x2="0" y2="1">
        <stop :stop-color="warm?'#36334c':'#0c2138'"/>
        <stop offset=".8" :stop-color="warm?'#db9370':'#385777'"/>
      </linearGradient>
      <radialGradient :id="id+'g'"><stop stop-color="#ffc16a" stop-opacity=".55"/><stop offset="1" stop-color="#ffb24d" stop-opacity="0"/></radialGradient>
      <pattern :id="id+'w'" width="9" height="10" patternUnits="userSpaceOnUse">
        <path fill="#ffd295" opacity=".42" d="M2 1h3v3H2z"/>
        <path fill="#abcbff" opacity=".25" d="M6 6h2v3H6z"/>
      </pattern>
    </defs>
    <path :fill="'url(#'+id+')'" d="M0 0h600v154H0z"/>
    <g v-for="n in 29" :key="n" :transform="'translate('+((n-1)*22-12)+' '+(85+n*37%41)+')'">
      <path fill="#192439" d="M0 0h26v70H0z"/><path :fill="'url(#'+id+'w)'" d="M3 4h20v52H3z"/>
    </g>
    <path stroke="#121d2c" stroke-width="6" d="M0 90h600M68 0v150M174 0v150M280 0v150M386 0v150M492 0v150"/>
    <path stroke="#ffffff24" d="M72 0v150M178 0v150M284 0v150M390 0v150M496 0v150"/>
    <g v-if="study">
      <path fill="#141d32" d="M400 14h165v130H400z"/>
      <g v-for="j in 2" :key="j">
        <rect v-for="n in 14" :key="n" :x="396+n*11" :y="j*60-n%4*4-24" width="9" :height="30+n%4*4" :fill="['#706070','#796052','#364565','#445979'][n%4]"/>
      </g>
      <path stroke="#182032" stroke-width="8" fill="none" d="M115 142 84 70l100-39 14 19"/>
      <circle cx="212" cy="93" r="78" :fill="'url(#'+id+'g)'"/>
      <path fill="#253147" d="M183 37h26l32 26-68 17z"/>
      <path fill="#ffe2a8" d="m173 80 68-17q-18 17-68 17M181 123q46-7 91 10 52-21 100-9l8 14H176z"/>
      <path fill="#ddaa81" d="M176 138h204v4H176z"/>
    </g>
    <g v-else-if="warm">
      <g v-for="x in [142,311,493]" :key="x" :transform="'translate('+x+' 0)'">
        <circle cy="65" r="65" :fill="'url(#'+id+'g)'"/>
        <path stroke="#101722" d="M0 0v42"/><path fill="#372c30" d="M-8 39h16l15 20h-46z"/>
        <ellipse cy="59" rx="21" ry="2" fill="#ffdc97"/>
        <g :transform="'translate(0 '+(x%13)+')'" fill="#152031">
          <circle cy="78" r="14"/><path d="M-6 86h12v7q22 4 23 18l5 35h-65l5-35q1-15 20-18z"/>
        </g>
        <path fill="#1e2534" d="M32 110h53l-6 31H38z"/><path stroke="#748090" d="M32 110h53"/>
      </g>
    </g>
    <g v-else>
      <g v-for="(x,k) in [79,239,399]" :key="x" :transform="'translate('+x+' 42)'">
        <path fill="#111c29" d="M52 70h16v23h18v5H35v-5h17z"/>
        <rect width="128" height="77" rx="5" fill="#0e1625"/>
        <rect x="5" y="5" width="118" height="65" :fill="k===1?'#345371':'#1e344d'"/>
        <rect v-for="n in 11" :key="n" :x="13+(n%4)*5" :y="6+n*5" :width="11+(n*19+k)%44" height="1.5" :fill="['#89babd','#ac936b','#558095'][n%3]"/>
      </g>
      <path fill="#39465c" d="M360 113h20v22h-20z"/><circle cx="381" cy="124" r="6" stroke="#39465c" fill="none" stroke-width="3"/>
      <path fill="#101928" d="M199 154v-30q0-21 21-21h56q21 0 21 21v30z"/>
    </g>
    <path fill="#111a28" d="M0 139h600v15H0z"/>
  </svg>
</template>
<style scoped>.art{width:100%;height:auto;display:block;aspect-ratio:600/154}</style>