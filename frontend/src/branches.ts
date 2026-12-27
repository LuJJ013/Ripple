import type {Save} from './archive'
import {chosen,maxPaths,pathOf,type Moment,type Path} from './path'

export type Alternative = {
  point:Moment
  answer:string
  mode:'manual'|'matched'|'sample'|'trial'
  seed?:number
}
export const upto = <T>(log:Record<number,T>,at:number):Record<number,T> =>
  Object.fromEntries(Object.entries(log).filter(([m])=>+m<=at))

export function prefix(p:Path,at:number):Path {
  return {...p,through:at,answers:upto(p.answers,at),hours:upto(p.hours,at),
    changes:upto(p.changes,at),awaiting:false}
}
export function paths(save:Save) {
  const current=pathOf(save)
  return current ? [current,...save.others ?? []] : []
}
export function activate(save:Save,path:Path):Save {
  const others=paths(save).filter(p=>p.id!==path.id)
  if(others.length>=maxPaths) throw new Error('已保留 12 条时间线，请先整理一条再继续。')
  return {...save,journey:path,others}
}

export function fork(save:Save,choice:Alternative) {
  const source=pathOf(save)!
  const {point,answer,mode,seed}=choice
  const at=point.month
  const option=point.decision?.options.find(o=>o.id===answer)
  if(!option || (answer===point.selected && mode!=='sample')) throw new Error('请选择另一种行动。')
  const trial=mode==='trial'
  const sample=mode==='sample'||trial
  const target=sample ? source.years*12 : mode==='matched' ? source.through : at
  const p=prefix(source,at)
  // 同期对照保留原有外部安排。手动改选只走到决定当月，样本则从次月换一组际遇。
  if(mode==='matched'){
    p.hours=upto(source.hours,target)
    p.changes=upto(source.changes,target)
  }
  if(sample){
    if(seed===undefined || at>=target) throw new Error('这个样本无法继续重放。')
    p.changes[at+1]=seed
  }
  if(trial){
    if(at!==2 || !p.directions || !p.life || p.life.trial) throw new Error('请选择最初的双方向决定。')
    p.life={...p.life,trial:true}
    p.answers[4]=answer
  }else if(point.selected!==answer) p.answers[at]=answer
  const label=trial?'先试两个月':sample?'另一种际遇':'另一种选择'
  const all=paths(save)
  let number=1
  while(all.some(p=>p.name===label+' '+number)) number++
  p.id=crypto.randomUUID()
  p.name=label+' '+number
  p.automatic=false
  p.fork={parent:source.name,month:at,reason:trial?
    '先走「'+chosen(point)+'」，第 4 个月换到「'+option.label+'」 · 另抽际遇':(sample?'另抽际遇 · ':'')+
    (point.selected===answer?'仍然选择「'+chosen(point)+'」':'改为「'+option.label+'」')}
  return {path:p,target}
}

export function firstDifference(a:Moment[],b:Moment[]) {
  const common=Math.min(a.length,b.length)
  for(let i=0;i<common;i++){
    const left=a[i],right=b[i]
    if(left.selected!==right.selected || left.action!==right.action || left.context!==right.context ||
      left.text!==right.text || left.reason!==right.reason || JSON.stringify(left.after)!==JSON.stringify(right.after)) return i+1
  }
  return 0
}
