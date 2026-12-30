import type {Conditions, Origin, Save} from './archive'
import {backgroundLabels, preferenceLabels} from './profile'

export const scenarios = ['WORK','MUSIC','PROJECT','STUDY','MOVE','CARE','GENERAL'] as const
export type Scene = typeof scenarios[number]
export type Route = {name:string;pace:'FOCUSED'|'FLEXIBLE';tasks:string[];goals:string[]}
export type Directions={a:Route;b:Route}
export type Scenes = {suggested:Scene;directions:Record<Scene,Directions>; options:{id:Scene;name:string;description:string}[]}
export type Fork = {parent:string; month:number; reason:string}
export type LifeConfig={trial?:boolean;a:Scene;b:Scene;savings?:number;income?:number;expenses?:number;commute?:number;family?:boolean;reserveHours?:number;extraA?:number;extraB?:number}
export type LifeDetail={scene:Scene|null;phase:string;memory:string;memoryMonth:number;skill:number;stress:number;balance:number|null;familyHours:number;spareHours:number;income:number|null;usedHours:number;commuteHours:number;shortage:number;totalSpare:number;totalFamily:number;highStressMonths:number}
export type Path = {
  life?:LifeConfig
  id:string; name:string; version:4; interactiveFrom?:never; start:string; through:number; years:number; seed:number
  conditions:Conditions; scenario:Scene; answers:Record<number,string>; hours:Record<number,number>
  changes:Record<number,number>; directions?:Directions; awaiting:boolean; automatic:boolean; fork?:Fork
}
export interface Stats {
  life?:LifeDetail
  energy:number; preparation:number; hoursSpent:number; restMonths:number; completed:number
  setbacks:number; costs:number; meetings:number; weeklyHours:number; target:string;direction:string|null
}
export type Option = {id:string;label:string;tradeoff:string}
export type Decision = {month:number;context:string;prompt:string;options:Option[]}
export type Moment = {
  month:number;date:string;action:string;title:string;context:string;text:string;reason:string
  causeMonth:number;after:Stats;decision:Decision|null;selected:string|null;automatic:boolean
}
export type Result = {events:Moment[];horizon:number;pending:Decision|null;answers:Record<number,string>}
// Matches Living.begin before the month's number of available weeks is applied.
export function freeHours(weekly:number,life?:LifeConfig){
  return weekly-(life?.commute ?? 0)-(life?.reserveHours ?? 0)-(life?.family?1:0)
}
export const maxPaths = 12
export const chosen = (m:Moment) => m.decision?.options.find(o=>o.id===m.selected)?.label ?? m.title

function validEntries(entries:Record<number,unknown>, max:number, valid:(v:unknown)=>boolean){
  return entries && typeof entries==='object' && !Array.isArray(entries) &&
    Object.entries(entries).every(([k,v])=>/^[1-9]\d*$/.test(k) && +k>=2 && +k<=max && valid(v))
}
const between=(v:unknown,min:number,max:number)=>typeof v==='number' && Number.isInteger(v) && v>=min && v<=max
const seedOK=(v:unknown)=>between(v,0,0xffffffff)
const labelOK=(v:unknown,max:number)=>typeof v==='string' && v.trim().length>0 && v.length<=max
export function validDirections(d:Directions):boolean {
  return !!d && [d.a,d.b].every(route=>labelOK(route?.name,32) &&
    ['FOCUSED','FLEXIBLE'].includes(route.pace) && [route.goals,route.tasks].every(list=>
      Array.isArray(list) && list.length===3 && list.every(v=>labelOK(v,64)))) &&
    d.a.name.trim()!==d.b.name.trim()
}
export function validLife(c:LifeConfig):boolean {
  return !!c && scenarios.includes(c.a) && scenarios.includes(c.b) &&
    (c.trial===undefined || typeof c.trial==='boolean') &&
    (c.family===undefined || typeof c.family==='boolean') &&
    [c.commute,c.reserveHours].every(n=>n===undefined || between(n,0,40)) &&
    [c.savings,c.income,c.expenses,c.extraA,c.extraB].every(n=>n===undefined || between(n,0,10000000))
}
export function validPath(p:Path):boolean {
  const c=p?.conditions, f=p?.fork
  return p?.version===4 && (p.life===undefined || (validLife(p.life) && (!p.life.trial || !!p.directions))) && labelOK(p.id,50) && labelOK(p.name,40) &&
    /^\d{4}-(0[1-9]|1[0-2])$/.test(p.start) && between(+p.start.slice(0,4),1,9999-p.years) &&
    seedOK(p.seed) && between(p.years,1,10) && between(p.through,1,p.years*12) &&
    typeof p.automatic==='boolean' && typeof p.awaiting==='boolean' && (!p.awaiting || p.through<p.years*12) &&
    (p.directions===undefined || validDirections(p.directions)) && scenarios.includes(p.scenario) && between(c?.weeklyHours,1,40) &&
    typeof c.allowCosts==='boolean' && typeof c.allowContacts==='boolean' &&
    (c.background===undefined || Object.hasOwn(backgroundLabels,c.background)) &&
    (c.preference===undefined || Object.hasOwn(preferenceLabels,c.preference)) &&
    validEntries(p.answers,p.through,v=>typeof v==='string' && /^(A|B|AUTO|DO|PLAN|REST|TRY|WAIT|PAIR|TOOLS)$/.test(v)) &&
    validEntries(p.hours,p.through+Number(p.awaiting),v=>between(v,1,40)) &&
    validEntries(p.changes,p.through+Number(p.awaiting),seedOK) &&
    (f===undefined || (!!f && labelOK(f.parent,40) && between(f.month,1,p.through+1) && labelOK(f.reason,200)))
}

export function pathOf(save:Save):Path|undefined {
  return save.journey?.version===4 ? save.journey as Path : undefined
}
export function request(origin:Origin,p:Path,through:number,manual:boolean) {
  const {start,years,seed,scenario,conditions,answers,changes,hours,directions,life}=p
  return {journey:{origin,start,years,seed,through},plan:{scenario,conditions,answers,changes,hours,directions,life},manual}
}
export async function api<T>(endpoint:string,body:unknown,signal?:AbortSignal):Promise<T> {
  const res=await fetch('/api/simulation/v4/'+endpoint,{method:'POST',signal,
    headers:{'Content-Type':'application/json'},body:JSON.stringify(body)})
  if(!res.ok) throw new Error(res.status===400?'条件与已保存的选择不一致，已保留原进度。':'推演暂时不可用，请稍后重试。')
  return res.json()
}
export async function replay(origin:Origin,p:Path,through:number,manual:boolean,signal?:AbortSignal){
  const data=await api<Result>('play',request(origin,p,through,manual),signal)
  const n=data.pending?data.pending.month-1:through
  if(!Array.isArray(data.events) || n<1 || n>through || n<p.through || data.events.length!==n ||
    data.horizon!==p.years*12 || !data.events.every((e,i)=>e.month===i+1 && e.after && e.date) ||
    (data.pending && !data.pending.options.length)) throw new Error('时间线不完整，进度未更新。')
  const path={...p,through:n,answers:data.answers,awaiting:!!data.pending}
  if(!validPath(path)) throw new Error('时间线无法保存，请检查条件后重试。')
  return {path,data}
}
export function restorePath(origin:Origin,path:Path,signal?:AbortSignal) {
  return replay(origin,path,path.through+Number(path.awaiting),true,signal).then(({data})=>{
    if(data.events.length!==path.through || path.awaiting!==!!data.pending)
      throw new Error('重放结果与存档不一致，原进度未被修改。')
    return data
  })
}
export function message(error:unknown) {
  if(error instanceof DOMException && error.name==='QuotaExceededError') return '本机存储空间不足，原进度已保留。'
  return error instanceof TypeError ? '连接本机服务失败。请检查服务后重试。' :
    error instanceof Error ? error.message : '操作失败，原进度已保留。'
}
