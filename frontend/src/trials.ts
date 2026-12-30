import {empty,newJourney,type Save} from './archive'
import {api,type Path,type Scene,type Scenes} from './path'
import type {Photo} from './scenery'

// Only these built-in stories can be opened by URL. A link never carries a personal draft.
type Trial={id:string;name:string;wish:string;scenario:Scene;photo:Photo}
export const trials=[
  {id:'painting',name:'调一抹水彩',wish:'我想画画。',scenario:'GENERAL',photo:'painting'},
  {id:'guitar',name:'拨响吉他',wish:'我想学吉他。',scenario:'GENERAL',photo:'guitar'},
  {id:'keys',name:'再坐到琴边',wish:'我想重新学钢琴。',scenario:'MUSIC',photo:'keys'},
  {id:'running',name:'去晨跑',wish:'我想去跑步。',scenario:'GENERAL',photo:'running'},
  {id:'care',name:'陪家人吃饭',wish:'我想多陪陪家人。',scenario:'CARE',photo:'care'},
  {id:'rest',name:'给自己放假',wish:'我想休息。',scenario:'GENERAL',photo:'rest'},
  {id:'study',name:'重回自习室',wish:'我想准备考试。',scenario:'STUDY',photo:'study'},
  {id:'work',name:'换一份工作',wish:'我想转行。',scenario:'WORK',photo:'work'},
  {id:'project',name:'做开源项目',wish:'我想做开源项目。',scenario:'PROJECT',photo:'project'},
  {id:'writing',name:'写一本小说',wish:'我想写小说。',scenario:'GENERAL',photo:'plan'},
  {id:'cafe',name:'开间咖啡馆',wish:'我想开一家咖啡馆。',scenario:'GENERAL',photo:'cafe'},
  {id:'local',name:'留在老街',wish:'我想留在原来的地方。',scenario:'GENERAL',photo:'neighborhood'},
  {id:'home',name:'回老家住',wish:'我想回老家。',scenario:'MOVE',photo:'hometown'},
  {id:'move',name:'搬到新城市',wish:'我想换个城市生活。',scenario:'MOVE',photo:'move'},
  {id:'coast',name:'海边的一年',wish:'想去海边生活一年',scenario:'MOVE',photo:'coast'}
] as const satisfies readonly Trial[]
export type TrialId=typeof trials[number]['id']

export async function trialSave(id:TrialId,date:string,signal?:AbortSignal):Promise<Save>{
  const {name,wish,scenario}=trials.find(t=>t.id===id)!
  const origin={...empty(),wish}
  const {start,seed}=newJourney(date)
  const journey:Path={version:4,id:crypto.randomUUID(),name,scenario,years:1,life:{a:scenario,b:scenario},
    start,seed,through:1,answers:{},hours:{},changes:{},awaiting:true,automatic:false,
    conditions:{weeklyHours:5,allowContacts:false,allowCosts:false}}
  if(id==='coast'){
    origin.question='搬到海边，还是把现在的生活过得不一样？'
    const {directions:{MOVE:move}}=await api<Scenes>('scenarios',origin,signal)
    journey.life={a:'MOVE',b:'GENERAL'}
    journey.directions={a:{...move.a,name:'去海边试住'},b:{...move.b,name:'留下来，换种过法'}}
  }
  return {text:'',origin,date,journey}
}
