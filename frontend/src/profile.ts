export const backgroundLabels = {
  LOOKING:'还在了解岗位', TALKING:'正在沟通或面试', OFFER:'已有明确录用通知',
  BEGINNER:'刚开始接触', PRACTISED:'有过一些练习', EXPERIENCED:'已能独立完成'
}
export const preferenceLabels = {
  SECURITY:'更想保持稳定', EXPLORE:'愿意尝试新机会', BALANCE:'优先保留休息时间'
}
export type Profile = {
  background?:keyof typeof backgroundLabels
  preference?:keyof typeof preferenceLabels
  hours?:number
}
export const jobOptions=['LOOKING','TALKING','OFFER'] as const
export const skillOptions=['BEGINNER','PRACTISED','EXPERIENCED'] as const
export type Plan = {
  questions:{key:'job'|'skill'|'priority'|'hours';prompt:string;effect:string}[]
  statedHours:number|null
  ai:boolean
}
export function summary(profile:Profile){
  const items=[]
  if(profile.background) items.push(backgroundLabels[profile.background])
  if(profile.hours) items.push('每周 '+profile.hours+' 小时')
  if(profile.preference) items.push(preferenceLabels[profile.preference])
  return items.join(' · ')
}
