import {onUnmounted,ref} from 'vue'
import type {Effect} from './sceneObjects'

// Short, local sounds for physical input. No microphone, downloads or automatic playback.
const quiet=ref(false)
export function useTouchSound(){
  let audio:AudioContext|undefined
  let output:GainNode|undefined
  function stop(){
    output?.disconnect()
    output=undefined
  }
  function close(){
    stop()
    void audio?.close().catch(()=>{})
    audio=undefined
  }
  function toggle(){
    quiet.value=!quiet.value
    if(quiet.value) close()
  }
  function play(effect:Effect){
    stop()
    if(quiet.value) return
    try{
      const ctx=audio ??= new AudioContext()
      if(ctx.state==='suspended') void ctx.resume().catch(()=>{})
      const bus=output=ctx.createGain()
      bus.gain.value=.31
      bus.connect(ctx.destination)
      const at=ctx.currentTime
      function friction(start:number,length:number,hz:number,volume:number){
        const buf=ctx.createBuffer(1,Math.ceil(ctx.sampleRate*length),ctx.sampleRate)
        const wave=buf.getChannelData(0)
        for(let i=0;i<wave.length;i++) wave[i]=Math.random()*2-1
        const noise=ctx.createBufferSource()
        noise.buffer=buf
        const filter=ctx.createBiquadFilter()
        filter.type='bandpass'
        filter.frequency.setValueAtTime(hz,at+start)
        filter.frequency.exponentialRampToValueAtTime(hz*.55,at+start+length)
        const envelope=ctx.createGain()
        envelope.gain.setValueAtTime(.001,at+start)
        envelope.gain.linearRampToValueAtTime(volume,at+start+length*.23)
        envelope.gain.exponentialRampToValueAtTime(.001,at+start+length)
        noise.connect(filter).connect(envelope).connect(bus)
        noise.start(at+start)
      }
      function tap(start:number,hz:number,length:number){
        const ping=ctx.createOscillator()
        const envelope=ctx.createGain()
        ping.frequency.value=hz
        envelope.gain.setValueAtTime(0,at+start)
        envelope.gain.linearRampToValueAtTime(.18,at+start+.003)
        envelope.gain.exponentialRampToValueAtTime(.0001,at+start+length)
        ping.connect(envelope).connect(bus)
        ping.start(at+start)
        ping.stop(at+start+length)
      }
      switch(effect){
        case 'ink':case 'notes':case 'pencil':
          friction(0,.25,3800,.43)
          friction(.18,.25,4550,.45)
          friction(.44,.16,3200,.42)
          break
        case 'steam':
          tap(0,1415,.3)
          tap(.004,2163,.24)
          friction(.02,.23,480,.27)
          break
        case 'keyboard':case 'flask':case 'lamp':case 'chopsticks':
          for(const t of effect==='keyboard'?[0,.16,.32]:[0,.087]){
            friction(t,.065,1700,.7)
            tap(t,effect==='chopsticks'?840:480,.055)
          }
          break
        case 'sun':case 'leaf':
          friction(0,.89,985,.18)
          friction(.18,.87,1430,.14)
          break
        default:
          friction(0,.24,1360,.48)
          friction(.12,.29,3300,.27)
          friction(.31,.07,560,.65)
      }
    }catch{close()} // A browser without Web Audio can still explore and decide.
  }
  onUnmounted(close)
  return {quiet,toggle,stop,play}
}
