import {onMounted,onUnmounted,ref,shallowRef,watch} from 'vue'
import type {Result} from './path'

const key='whatif:message-sound'
function preference(){
  try{return localStorage.getItem(key)!=='off'}catch{return true}
}

// A short glassy pop, synthesized only when new messages arrive.
function pop(context:AudioContext){
  const t=context.currentTime
  const gain=context.createGain()
  const voice=context.createOscillator()
  voice.setPeriodicWave(context.createPeriodicWave(new Float32Array(4),new Float32Array([0,1,.16,.055])))
  voice.frequency.setValueAtTime(585,t)
  voice.frequency.exponentialRampToValueAtTime(1100,t+.055)
  voice.frequency.exponentialRampToValueAtTime(1030,t+.19)
  gain.gain.setValueAtTime(0,t)
  gain.gain.linearRampToValueAtTime(.085,t+.009)
  gain.gain.exponentialRampToValueAtTime(.0001,t+.25)
  voice.connect(gain).connect(context.destination)
  voice.start(t)
  voice.stop(t+.26)
}

type Delivery={data:Result;busy:boolean;playing:boolean;greet?:boolean;delay?:number}

// Only presentation waits. The simulation persists the result as soon as it arrives.
export function useChatDelivery(props:Delivery){
  const shown=shallowRef(props.data)
  const greeting=ref(!!props.greet)
  const typing=ref(greeting.value)
  const outgoing=ref('')
  const sound=ref(preference())
  const unavailable=ref(false)
  let timer:number|undefined
  let audio:AudioContext|undefined
  let lastPop=-Infinity
  let started=0
  let silent=false

  function unlock(){
    if(!sound.value || document.hidden) return
    try{
      audio??=new AudioContext()
      if(audio.state==='suspended') void audio.resume().catch(()=>{unavailable.value=true})
    }catch{unavailable.value=true}
  }
  function toggleSound(){
    sound.value=!sound.value
    unavailable.value=false
    try{localStorage.setItem(key,sound.value?'on':'off')}catch{ /* Per-tab preference. */ }
    if(sound.value) unlock()
  }
  function deliver(notify=false){
    window.clearTimeout(timer)
    timer=undefined
    shown.value=props.data
    greeting.value=false
    typing.value=false
    outgoing.value=''
    if(!notify || silent || !sound.value || document.hidden || document.querySelector('dialog[open]') || audio?.state!=='running') return
    const now=performance.now()
    if(props.playing && now-lastPop<2000) return
    lastPop=now
    pop(audio)
  }
  function begin(text=''){
    unlock()
    silent=document.hidden
    started=performance.now()
    outgoing.value=text
    typing.value=true
  }
  function schedule(){
    window.clearTimeout(timer)
    if(document.hidden || silent){deliver();return}
    const count=props.data.pending?.prompt.length ?? props.data.events.at(-1)?.text.length ?? 0
    const delay=props.playing ? Math.min(800,(props.delay ?? 1000)*.52) :
      greeting.value ? 950 : Math.min(1650,920+count*11)
    timer=window.setTimeout(()=>deliver(true),Math.max(0,delay-(performance.now()-started)))
  }
  watch(()=>props.data,(next,prev)=>{
    const advanced=next.events.length>prev.events.length || next.pending?.month!==prev.pending?.month
    if(!advanced){deliver();return}
    if(!typing.value) begin()
    schedule()
  })
  watch(()=>props.busy,busy=>{
    // A failed or cancelled request has no new snapshot. Allow the same answer again.
    if(!busy && typing.value && !greeting.value && props.data===shown.value) deliver()
  })
  function visibility(){
    if(!document.hidden) return
    silent=true
    if(timer!==undefined) deliver()
  }
  onMounted(()=>{
    document.addEventListener('visibilitychange',visibility)
    if(greeting.value){begin();schedule()}
  })
  onUnmounted(()=>{
    document.removeEventListener('visibilitychange',visibility)
    window.clearTimeout(timer)
    void audio?.close()
  })
  return {shown,typing,greeting,outgoing,sound,unavailable,toggleSound,begin,deliver}
}
