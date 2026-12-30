import {computed,onMounted,onUnmounted,ref,watch} from 'vue'
import {duration,newJourney,writeSave,type Save,type Conditions} from './archive'
import {api,message,pathOf,replay,restorePath,validDirections,validLife,type Directions,type LifeConfig,type Path,type Result,type Scene,type Scenes} from './path'

type RouteDraft={soloExtra?:number;pair?:{directions:Directions}&Pick<LifeConfig,'a'|'b'|'extraA'|'extraB'>}
type SetupDraft={
  seed:number;start:string;scenario:Scene;dual:boolean;routes:Partial<Record<Scene,RouteDraft>>
  life:LifeConfig;conditions:Conditions;automatic:boolean;speed:number
}
// 仅用于在本页往返起点访谈。未确认的草稿不进存档，也不与试玩共享。
let draft:SetupDraft|undefined

// Keep two explicit short alternatives as editable labels in the generic template.
// A question with more context needs the user's own wording in the direction editor.
function namedAlternatives(question:string){
  const parts=question.trim().replace(/[？?]$/,'').split(/\s*[，,]?\s*还是\s*/)
  if(parts.length!==2) return
  const a=parts[0].replace(/^(?:我)?(?:最近)?(?:在犹豫|在纠结|犹豫|纠结|应该|该|想要|想|要不要|要)?/,'').trim()
  const b=parts[1].trim()
  if(a===b || [a,b].some(v=>v.length<2 || v.length>24 || /[，,。；;！？!?\n]|或者/.test(v))) return
  return {a,b}
}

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
  const life=ref<LifeConfig>({a:'GENERAL',b:'GENERAL'})
  let routes:SetupDraft['routes']={}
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

  function keepRoute(scene:Scene) {
    const entry=routes[scene] ??= {}
    const {a,b,extraA,extraB}=life.value
    if(directions.value) entry.pair={directions:directions.value,a,b,extraA,extraB}
    else entry.soloExtra=extraA
  }
  function loadRoute(scene:Scene,dual:boolean,reset=false){
    if(!scenes.value) return
    if(!dual){
      directions.value=undefined
      life.value={...life.value,a:scene,b:scene,extraA:routes[scene]?.soloExtra,extraB:undefined}
      return
    }
    // 对应本机 Directions.suggest 的固定模板。改名或采用 AI 草稿后仍以用户核对的类别为准。
    const focus=initial.origin.wish+' '+initial.origin.question
    const studyJob=(scene==='WORK'||scene==='STUDY') && /考研|读研|升学/.test(focus) && /工作|就业|求职/.test(focus)
    const saved=reset?undefined:routes[scene]?.pair
    directions.value=saved?.directions ?? JSON.parse(JSON.stringify(scenes.value.directions[scene]))
    if(scene==='GENERAL' && !saved && !reset && directions.value){
      const pair=namedAlternatives(initial.origin.question)
      if(pair){
        directions.value.a.name=pair.a
        directions.value.b.name=pair.b
      }
    }
    life.value.a=saved?.a ?? (studyJob?'STUDY':scene)
    life.value.b=saved?.b ?? (studyJob?'WORK':scene==='MOVE'||scene==='WORK'?'GENERAL':scene)
    life.value.extraA=routes[scene]?.pair?.extraA
    life.value.extraB=routes[scene]?.pair?.extraB
  }
  function toggleRoutes(reset=false){
    const scene=scenario.value
    if(!scene) return
    keepRoute(scene)
    loadRoute(scene,!directions.value || reset,reset)
  }
  watch(scenario,(next,prev)=>{
    if(!prev || !next || path.value) return
    keepRoute(prev)
    loadRoute(next,!!directions.value)
  })
  function rememberSetup(){
    if(preview || path.value || !scenario.value) return
    keepRoute(scenario.value)
    draft={seed:start.seed,start:start.start,scenario:scenario.value,dual:!!directions.value,routes,
      life:life.value,conditions:conditions.value,automatic:automatic.value,speed:speed.value}
  }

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
          const prior=!preview && draft?.seed===start.seed && draft.start===start.start ? draft : undefined
          if(!preview) draft=undefined
          scenario.value=prior?.scenario ?? info.suggested
          if(prior){
            routes=prior.routes
            life.value=prior.life
            conditions.value.allowCosts=prior.conditions.allowCosts
            conditions.value.allowContacts=prior.conditions.allowContacts
            conditions.value.weeklyHours=profile?.hours ?? prior.conditions.weeklyHours
            automatic.value=prior.automatic
            speed.value=prior.speed
          }
          loadRoute(scenario.value,prior?.dual ?? initial.origin.question.includes('还是'))
        }
      }
    })
  }
  function fresh():Path {
    if(!scenario.value) throw new Error('请选择推演情景。')
    if(directions.value && !validDirections(directions.value)) throw new Error('请填写两个不同的方向名称，检查是否有留空的活动或目标。')
    const config=directions.value ? {...life.value} : {...life.value,a:scenario.value,b:scenario.value,extraB:undefined}
    if(!validLife(config)) throw new Error('请检查生活条件。时间需为 0 到 40 的整数，金额需为 0 到 1000 万的整数。')
    return {directions:directions.value,life:config,id:crypto.randomUUID(),name:'最初的路',version:4,start:start.start,seed:start.seed,
      through:0,years:years.value,automatic:automatic.value,scenario:scenario.value,conditions:{...conditions.value},
      answers:{},changes:{},hours:{},awaiting:false}
  }
  function advance(target:number,answer?:string,hours?:number,autoOnce=false,span=years.value){
    return act(async signal=>{
      const before=read()
      const p=path.value ?? fresh()
      const entry={...p,answers:{...p.answers},hours:{...p.hours},automatic:automatic.value,years:span}
      if(answer && data.value?.pending) entry.answers[data.value.pending.month]=answer
      if(hours!==undefined) entry.hours[p.through+1]=hours
      const result=await replay(before.origin,entry,target,!entry.automatic && !autoOnce,signal)
      if(signal.aborted) return
      persist(before,{...before,journey:result.path})
      years.value=result.path.years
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
  return {path,data,directions,life,toggleRoutes,rememberSetup,years,scenario,scenes,conditions,speed,automatic,done,through,horizon,delay,
    playing,busy,error,act,setup,advance,play,pause,settings,persist}
}
