import {validPath,maxPaths,type Path} from './path'
import {backgroundLabels, preferenceLabels, type Profile} from './profile'
export type Origin = {age:string; present:string; wish:string; question:string}
export const defaultYears=5
export const maxYears=10
export type Conditions = Omit<Profile,'hours'> & {weeklyHours:number;allowCosts:boolean;allowContacts:boolean}
export type Journey = {version:1|2|3|4; years?:number; start:string; seed:number; through:number
  conditions?:Conditions; interactiveFrom?:number; answers?:Record<number,string>; awaiting?:boolean; automatic?:boolean
}
export type Save = {text:string; origin:Origin; date:string; profile?:Profile; journey?:Journey|Path; others?:Path[]}
const key='whatif:origin:v1'

export const empty=():Origin=>({age:'',present:'',wish:'',question:''})

export function newJourney(date:string):Journey {
  const parts=date.match(/^(\d{4})[年/-](\d{1,2})/)
  const now=new Date()
  const year=parts?.[1] ?? now.getFullYear()
  const month=parts?.[2] ?? String(now.getMonth()+1)
  return {version:3,start:year+'-'+month.padStart(2,'0'),
    seed:crypto.getRandomValues(new Uint32Array(1))[0],through:0}
}

// 老存档已开始的维持一年，未开始的按新默认值处理。读取时不改写旧数据。
export function duration(run?:Journey) {
  return run?.years ?? (run?.through ? 1 : defaultYears)
}

export function readSave(): Save | undefined {
  const raw=localStorage.getItem(key)
  if (!raw) return
  return parseSave(raw)
}
export function parseSave(raw:string):Save {
  const data=JSON.parse(raw)
  const run=data?.journey
  const profile=data?.profile
  if(run?.version===4){
    if(data.others!==undefined && !Array.isArray(data.others)) throw new Error('时间线列表格式不正确')
    const all=[run,...(data.others ?? [])]
    if(all.length>maxPaths ||
        !all.every(p=>validPath(p) && p.start===run.start) || new Set(all.map(p=>p.id)).size!==all.length)
      throw new Error('无法识别平行时间线')
  }else if(data?.others!==undefined) throw new Error('缺少主时间线')
  if(profile!==undefined && (!profile || typeof profile!=='object' ||
    (profile.background!==undefined && !Object.hasOwn(backgroundLabels,profile.background)) ||
    (profile.preference!==undefined && !Object.hasOwn(preferenceLabels,profile.preference)) ||
    (profile.hours!==undefined && (!Number.isInteger(profile.hours) || profile.hours<1 || profile.hours>40)))) {
    throw new Error('无法识别补充信息')
  }
  if (typeof data?.text!=='string' || typeof data.date!=='string' ||
      !Object.keys(empty()).every(k=>typeof data.origin?.[k]==='string') ||
      (run!==undefined && (![1,2,3,4].includes(run?.version) || !Number.isInteger(run.seed) ||
        !Number.isInteger(run.through) || run.through<0 || run.through>duration(run)*12 ||
        (run.years!==undefined && (!Number.isInteger(run.years) || run.years<1 || run.years>maxYears)) ||
        !/^\d{4}-(0[1-9]|1[0-2])$/.test(run.start)))) {
    throw new Error('无法识别档案版本')
  }
  return data
}

export function writeSave(previous:Save|undefined, next?:Save){
  const current=readSave()
  if(JSON.stringify(current)!==JSON.stringify(previous)){
    throw new Error('另一个标签页已经更新了档案，请刷新页面。')
  }
  if(next) localStorage.setItem(key,JSON.stringify(next))
  else localStorage.removeItem(key)
}
