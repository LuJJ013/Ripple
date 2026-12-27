import {computed,onMounted,onUnmounted,ref,watch} from 'vue'
import {duration,newJourney,writeSave,type Save,type Conditions} from './archive'
import {api,message,pathOf,replay,restorePath,validDirections,type Directions,type Path,type Result,type Scene,type Scenes} from './path'

export function usePlay(read:()=>Save, update:(s:Save)=>void,preview=false) {
  const path=computed(()=>pathOf(read()))
  const initial=read()
  const start=initial.journey ?? newJourney(initial.date)
  const profile=initial.profile
  const scenes=ref<Scenes>()
  const scenario=ref<Scene|undefined>(path.value?.scenario)
  const conditions=ref<Conditions>({weeklyHours:profile?.hours ?? 4,allowCosts:false,allowContacts:false,
    background:profile?.background,preference:profile?.preference})
  const directions=ref<Directions>()
  const data=ref<Result>()
  const years=ref(duration(start))
  const automatic=ref(path.value?.automatic ?? false)
  const speed=ref(2)
  const error=ref('')
  const playing=ref(false)
  const busy=ref(false)
  const horizon=computed(()=>years.value*12)
  const through=computed(()=>path.value?.through ?? 0)
  const done=computed(()=>through.value===horizon.value)
  const delay=computed(()=>5000/speed.value)
  let timer:number|undefined
  let controller:AbortController|undefined

  function pause(){
    playing.value=false
    window.clearTimeout(timer)
    controller?.abort()
  }
  function schedule(){
    window.clearTimeout(timer)
    if(playing.value && !busy.value) timer=window.setTimeout(()=>advance(through.value+1),delay.value)
  }
  watch(speed,schedule)
  function persist(previous:Save,next:Save) {
    if(!preview) writeSave(previous,next)
    update(next)
  }
  async function act(work:(signal:AbortSignal)=>Promise<void>) {
    if(busy.value) return
    error.value=''
    busy.value=true
    controller=new AbortController()
    const signal=controller.signal
    try { await work(signal) }
    catch(e) {
      playing.value=false
      if(!signal.aborted) error.value=message(e)
    } finally {
      busy.value=false
      controller=undefined
      schedule()
    }
  }
  function setup(){
    return act(async signal=>{
      if(path.value){
        const restored=await restorePath(initial.origin,path.value,signal)
        if(!signal.aborted) data.value=restored
      }else{
        const info=await api<Scenes>('scenarios',initial.origin,signal)
        if(!signal.aborted){
          scenes.value=info
          scenario.value=info.suggested
        }
      }
    })
  }
  function fresh():Path {
    if(!scenario.value) throw new Error('请选择推演情景。')
    if(directions.value && !validDirections(directions.value)) throw new Error('请填写两个不同的方向名称，检查是否有留空的活动或目标。')
    return {directions:directions.value,id:crypto.randomUUID(),name:'最初的路',version:4,start:start.start,seed:start.seed,
      through:0,years:years.value,automatic:automatic.value,scenario:scenario.value,conditions:{...conditions.value},
      answers:{},changes:{},hours:{},awaiting:false}
  }
  function advance(target:number,answer?:string,hours?:number,autoOnce=false){
    return act(async signal=>{
      const before=read()
      const p=path.value ?? fresh()
      const entry={...p,answers:{...p.answers},hours:{...p.hours},automatic:automatic.value,years:years.value}
      if(answer && data.value?.pending) entry.answers[data.value.pending.month]=answer
      if(hours!==undefined) entry.hours[p.through+1]=hours
      const result=await replay(before.origin,entry,target,!entry.automatic && !autoOnce,signal)
      if(signal.aborted) return
      persist(before,{...before,journey:result.path})
      data.value=result.data
      if(result.path.through===result.data.horizon || result.data.pending) playing.value=false
    })
  }
  function play(){
    if(playing.value) return pause()
    if(busy.value || done.value || data.value?.pending) return
    playing.value=true
    return advance(through.value+1)
  }
  function settings(event:Event,field:'years'|'automatic'){
    const el=event.target as HTMLSelectElement
    const changed={years:years.value,automatic:automatic.value}
    if(field==='years') changed.years=Number(el.value)
    else changed.automatic=el.value==='true'
    const before=read()
    try{
      if(path.value){
        const next={...path.value,...changed}
        persist(before,{...before,journey:next})
        if(data.value) data.value={...data.value,horizon:changed.years*12}
      }else if(field==='years'){
        persist(before,{...before,journey:{...start,years:changed.years}})
      }
      years.value=changed.years
      automatic.value=changed.automatic
      error.value=''
    }catch(e){
      el.value=String(field==='years'?years.value:automatic.value)
      error.value=message(e)
    }
  }
  function visibility(){
    if(document.hidden && playing.value) pause()
  }
  onMounted(()=>{
    setup()
    document.addEventListener('visibilitychange',visibility)
  })
  onUnmounted(()=>{
    pause()
    document.removeEventListener('visibilitychange',visibility)
  })
  return {path,data,directions,years,scenario,scenes,conditions,speed,automatic,done,through,horizon,delay,
    playing,busy,error,act,setup,advance,play,pause,settings,persist}
}
