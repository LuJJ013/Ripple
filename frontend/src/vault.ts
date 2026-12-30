import {duration,parseSave,readSave,writeSave,type Save} from './archive'
import {paths} from './branches'
import {chosen,restorePath,type Moment} from './path'

const prefix='whatif:snapshot:v1:'
export const maxBytes=1024*1024
export type Snapshot={id:string;title:string;when:string}

export function title(save:Save) {
  const o=save.origin
  const focus=Array.from(o.wish || o.question || o.present || '未命名起点')
  const name=focus.slice(0,32).join('')+(focus.length>32?'…':'')
  const count=1+(save.others?.length??0)
  return name+' · '+(save.journey?.through ?? 0)+' 个月'+(count>1?' · '+count+' 条路':'')
}

export function snapshots() {
  const result:Snapshot[]=[]
  for(let i=0;i<localStorage.length;i++){
    const id=localStorage.key(i)
    if(!id?.startsWith(prefix)) continue
    const timestamp=Number(id.slice(prefix.length).split(':')[0])
    const when=new Date(timestamp).toLocaleString('zh-CN')
    try{
      const save=parseSave(localStorage.getItem(id)!)
      result.push({id,title:title(save),when})
    }catch{
      result.push({id,title:'无法识别的副本，请先下载再检查',when})
    }
  }
  return result.sort((a,b)=>b.id.localeCompare(a.id))
}

function storeCopy(save:Save){
  const body=JSON.stringify(save)
  if(snapshots().some(row=>localStorage.getItem(row.id)===body)) return
  localStorage.setItem(prefix+Date.now()+':'+crypto.randomUUID(),body)
}

export function replaceCurrent(before:Save|undefined,next?:Save) {
  if(JSON.stringify(readSave())!==JSON.stringify(before))
    throw new Error('档案已在另一个标签页更新，请刷新后再试。')
  if(before) storeCopy(before)
  writeSave(before,next)
}

export function startNewStory(current:Save){
  if(!confirm('把当前起点和所有时间线保留在这台浏览器，再开始一个新起点？')) return
  replaceCurrent(current)
  location.reload()
}

export async function verify(raw:string) {
  let saved:Save
  try{
    saved=parseSave(raw)
    const o=saved.origin
    if(!saved.date || saved.date.length>48 || saved.text.length>600 ||
      [o.age,o.present,o.wish,o.question].some(v=>v.length>600) ||
      ![o.age,o.present,o.wish,o.question].some(v=>v.trim()) ||
      (o.age && (!/^\d{1,3}$/.test(o.age) || +o.age>125))) throw new Error()
  }catch{throw new Error('这份文件不是可识别的 WhatIf 档案，当前进度未变。')}
  const j=saved.journey
  if(j?.through){
    if(j.version===4){
      // 所有分支都能在本机重放后，才允许替换当前档案。
      for(const path of paths(saved)) await restorePath(saved.origin,path)
    }else{
      const through=j.through+Number(!!j.awaiting)
      const journey={origin:saved.origin,start:j.start,years:duration(j),through,seed:j.seed}
      const interactive=j.version===3 && j.interactiveFrom && j.interactiveFrom<=through
      const payload=interactive?{journey,manual:true,interactiveFrom:j.interactiveFrom,
        answers:j.answers??{},conditions:j.conditions}:journey
      const res=await fetch('/api/simulation/v'+j.version+(interactive?'/play':'/replay'),{
        method:'POST',headers:{'Content-Type':'application/json'},body:JSON.stringify(payload)})
      if(!res.ok) throw new Error('旧时间线重放失败，原档案未变。')
      const data=await res.json()
      if(data.events?.length!==j.through || !!data.pending!==!!j.awaiting) throw new Error('旧档案缺少记录，无法恢复。')
    }
  }
  return saved
}

export function journal(saved:Save,events:Moment[]) {
  const p=paths(saved)[0]
  const end=events.at(-1)!.after
  const lines=['WhatIf · '+p.name,'这是一份虚构推演记录，不能预测真实结果。',title(saved),
    '推演起点 · '+p.start+'　计划 '+p.years+' 年',
    '每周起始时间 '+p.conditions.weeklyHours+' 小时 · '+(p.conditions.allowCosts?'允许使用模拟工具点数':'不使用模拟工具点数')+
      ' · '+(p.conditions.allowContacts?'可遇见虚构同伴':'不新增同伴')]
  if(p.fork) lines.push('从「'+p.fork.parent+'」第 '+p.fork.month+' 个月分出，'+p.fork.reason)
  lines.push('','完成 '+end.completed+' 个阶段 · 投入 '+end.hoursSpent+' 小时 · 停顿 '+end.restMonths+
    ' 个月 · 受阻 '+end.setbacks+' 次','下一步 · '+end.target,'','—— 每月记录 ——')
  for(const e of events){
    lines.push('',e.date+' · 第 '+e.month+' 个月 · '+e.title,e.context)
    if(e.decision) lines.push((e.automatic?'人物决定':'我的选择')+' · '+chosen(e))
    lines.push(e.text,e.reason)
    const life=e.after.life
    if(life) lines.push('所处阶段 · '+life.phase+'　压力 '+life.stress+' / 100　熟练度 '+life.skill+' / 100',
      '本月投入 '+life.usedHours+' 小时 · 空闲 '+life.spareHours+' 小时 · 通勤 '+life.commuteHours+' 小时'+
      (p.life?.family?' · 陪伴 '+life.familyHours+' 小时':''))
    if(e.causeMonth) lines.push('关联 · 第 '+e.causeMonth+' 个月')
  }
  if(p.awaiting) lines.push('','下一次决定尚未作出。')
  return lines.join('\n')
}
