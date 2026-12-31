import {ref} from 'vue'

export const muted=ref(true)
let ctx:AudioContext|undefined,master:GainNode,rain:GainNode
let wet=false
export function weather(active:boolean){
  wet=active
  if(ctx) rain.gain.setTargetAtTime(wet?.145:0,ctx.currentTime,.24)
}
function noise(len:number){
  const audio=ctx!
  const buffer=audio.createBuffer(1,Math.floor(audio.sampleRate*len),audio.sampleRate)
  const wave=buffer.getChannelData(0)
  for(let i=0;i<wave.length;i++) wave[i]=Math.random()*2-1
  const src=audio.createBufferSource()
  src.buffer=buffer
  return src
}
export function toggle(){
  try{
    if(!ctx){
      ctx=new AudioContext()
      master=ctx.createGain()
      master.gain.value=0
      master.connect(ctx.destination)
      rain=ctx.createGain()
      rain.gain.value=0
      rain.connect(master)
      const bed=noise(4)
      bed.loop=true
      const low=ctx.createBiquadFilter()
      low.type='lowpass';low.frequency.value=1050
      bed.connect(low).connect(rain)
      bed.start()
      weather(wet)
    }
    muted.value=!muted.value
    void ctx.resume().catch(()=>{muted.value=true})
    master.gain.setTargetAtTime(muted.value?0:.58,ctx.currentTime,.045)
    effect('paper')
  }catch{muted.value=true}
}
export function effect(kind:'paper'|'snap'|'door'|'wipe'|'flip'|'clock'){
  const audio=ctx
  if(!audio||muted.value)return
  const start=audio.currentTime
  function tap(delay:number,hz:number,duration:number,vol:number,to=hz){
    const a=audio!,t=start+delay
    const src=noise(duration)
    const filter=a.createBiquadFilter()
    filter.type='bandpass';filter.Q.value=1.1
    filter.frequency.setValueAtTime(hz,t)
    filter.frequency.exponentialRampToValueAtTime(to,t+duration)
    const gain=a.createGain()
    gain.gain.setValueAtTime(.0001,t)
    gain.gain.linearRampToValueAtTime(vol,t+duration*.12)
    gain.gain.exponentialRampToValueAtTime(.0001,t+duration)
    src.connect(filter).connect(gain).connect(master)
    src.start(t)
  }
  switch(kind){
    case 'snap':tap(0,1700,.08,.52);tap(.075,720,.17,.44);break
    case 'door':tap(0,3100,.64,.18,380);tap(.45,125,.39,1);tap(.51,350,.11,.4);break
    case 'wipe':tap(0,320,1,.38,950);tap(.42,860,.84,.29,250);break
    case 'flip':tap(0,230,1.5,.45,3100);tap(.5,1900,.78,.13,180);break
    case 'clock':tap(0,1700,.04,.36);break
    default:tap(0,940,.31,.18,2100)
  }
}
document.addEventListener('visibilitychange',()=>{
  if(!ctx||muted.value)return
  if(document.hidden)void ctx.suspend()
  else void ctx.resume().catch(()=>{muted.value=true})
})
