import {onUnmounted,ref} from 'vue'

// One key per physical press. No sequence, timer or automatic playback.
export function usePianoKey(){
  const muted=ref(false)
  let audio:AudioContext|undefined
  function toggle(){
    muted.value=!muted.value
    if(muted.value){
      void audio?.close()
      audio=undefined
    }
  }
  function strike(position:number){
    if(muted.value) return
    try{
      const ctx=audio ??= new AudioContext()
      if(ctx.state==='suspended') void ctx.resume().catch(()=>muted.value=true)
      const at=ctx.currentTime
      const frequency=440*2**((Math.floor(position*25)-14)/12)
      for(const [partial,weight,decay] of [[1,.10,1.55],[2,.045,.9],[3.003,.026,.63],[4.01,.012,.31]]){
        const voice=ctx.createOscillator()
        const tone=ctx.createGain()
        voice.frequency.value=frequency*partial
        tone.gain.setValueAtTime(0,at)
        tone.gain.linearRampToValueAtTime(weight,at+.007)
        tone.gain.exponentialRampToValueAtTime(.0001,at+decay)
        voice.connect(tone).connect(ctx.destination)
        voice.start(at)
        voice.stop(at+decay)
      }
    }catch{muted.value=true}
  }
  onUnmounted(()=>{void audio?.close()})
  return {muted,toggle,strike}
}
