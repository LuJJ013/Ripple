<script setup lang="ts">
import {onMounted,onUnmounted,ref,watch} from 'vue'
const props=defineProps<{cab?:boolean;sweep?:number;reverse?:boolean}>()
const canvas=ref<HTMLCanvasElement>()
let id=0
let wiped=-12000
watch(()=>props.sweep,()=>wiped=performance.now())
let observer:ResizeObserver|undefined
let stop=()=>{}
onMounted(()=>{
  const el=canvas.value!,ctx=el.getContext('2d')
  if(!ctx)return
  const motion=matchMedia('(prefers-reduced-motion: reduce)')
  let w=0,h=0,last=0,t=0
  const drops=Array.from({length:props.cab?440:310},()=>({x:Math.random(),y:Math.random(),k:.25+Math.random()*.75}))
  function draw(now:number){
    const delta=Math.min(50,now-last)/1000
    last=now
    t+=delta*(props.reverse?-3.7:1)
    ctx!.clearRect(0,0,w,h)
    const age=now-wiped
    const clearing=age>0&&age<720 ? Math.sin(Math.PI*age/720) : 0
    const fade=age<5500?Math.max(.02,(age-1800)/3700):1
    for(const d of drops){
      const speed=props.cab?.016:.64
      const y=((d.y+(t*speed*d.k)%1+1)%1)*h
      const x=((d.x+.15-(props.cab?0:y/h*.12))%1)*w
      const angle=Math.atan2(h*.99-y,w*.59-x)
      const alpha=props.cab?(angle<.38+clearing*2.48||age>360?fade:1):1
      if(props.cab){
        ctx!.beginPath()
        ctx!.ellipse(x,y,d.k*w/950,1.6*d.k*w/950,.14,0,Math.PI*2)
        ctx!.fillStyle='rgba(210,228,228,'+(.40*d.k*alpha)+')'
        ctx!.fill()
      }else{
        ctx!.beginPath();ctx!.moveTo(x,y)
        ctx!.lineTo(x+d.k*2,y-d.k*19)
        ctx!.strokeStyle='rgba(210,226,233,'+(.27*d.k)+')';ctx!.stroke()
      }
    }
    if(props.cab&&clearing>0&&!motion.matches){
      ctx!.save()
      ctx!.translate(w*.59,h*.99);ctx!.rotate(.38+clearing*2.48)
      ctx!.fillStyle='#121617';ctx!.fillRect(-w*.48,-4,w*.34,9)
      ctx!.fillRect(-w*.27,-2,w*.29,5);ctx!.restore()
    }
  }
  function frame(now:number){
    if(now-last>28)draw(now)
    id=requestAnimationFrame(frame)
  }
  function start(){
    cancelAnimationFrame(id)
    w=el.width=Math.round(el.clientWidth);h=el.height=Math.round(el.clientHeight)
    if(document.hidden)return
    if(motion.matches)draw(performance.now())
    else id=requestAnimationFrame(frame)
  }
  observer=new ResizeObserver(start);observer.observe(el)
  motion.addEventListener('change',start)
  document.addEventListener('visibilitychange',start)
  stop=()=>{motion.removeEventListener('change',start);document.removeEventListener('visibilitychange',start)}
  start()
})
onUnmounted(()=>{stop();observer?.disconnect();cancelAnimationFrame(id)})
</script>
<template><canvas class="rain" ref="canvas" aria-hidden="true"/></template>
<style scoped>
.rain{position:absolute;inset:0;width:100%;height:100%;pointer-events:none}
</style>
