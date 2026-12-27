import {chosen,type Moment} from './path'

export const questions=['哪次选择改变了进展？','你为此付出了什么？','遇到挫折后，你怎么走下去？','现在可以先试什么？']
export type Letter={body:string;months:number[]}
const last=(list:Moment[],action:string)=>[...list].reverse().find(e=>e.action===action)

export function localLetter(events:Moment[],topic:number):Letter {
  const end=events.at(-1)!
  const stats=end.after
  const choice=events.find(e=>e.decision)
  const result=events.find(e=>e.action==='SUCCESS' || e.action==='SETBACK')
  const setback=last(events,'SETBACK')
  const first=choice ?? events[0]
  const cite=(body:string,...points:(Moment|undefined)[])=>({
    body,months:[...new Set(points.filter(Boolean).map(e=>e!.month))]
  })
  const direction=stats.direction ? '目前我走在「'+stats.direction+'」这条路上。' : ''
  if(topic===0){
    if(!choice) return cite('我还没遇到真正需要做决定的时刻。现在记得最清楚的，是开始时写下的那件事。',end)
    if(stats.life){
      const turn=events.find((e,i)=>i>0 && e.action==='DIRECTION' && events[i-1].after.direction &&
        events[i-1].after.direction!==e.after.direction)
      const outcome=events.find(e=>e.month>(turn?.month ?? 0) && (e.action==='SUCCESS'||e.action==='SETBACK'))
      if(turn){
        const previous=events[turn.month-2].after
        const switchText='第 '+turn.month+' 个月，我从「'+previous.direction+'」换到了「'+chosen(turn)+'」。'+
          '此前已经投了 '+previous.hoursSpent+' 小时，转向时从「'+turn.after.life!.phase+'」接着走。'
        return cite(switchText+(outcome?'第 '+outcome.month+' 个月，'+outcome.text:'这次转向还没有等到下一次检验。'),
          events[turn.month-2],turn,outcome)
      }
      if(outcome){
        const attempt=events[outcome.causeMonth-1]
        return cite('第 '+attempt.month+' 个月，我选择「'+chosen(attempt)+'」。当时的目标是「'+attempt.after.target+'」。'+
          '第 '+outcome.month+' 个月，'+outcome.text+'当时的压力是 '+attempt.after.life!.stress+'，日程和准备程度也影响了结果。',
          attempt,outcome)
      }
    }
    const change=events.find(e=>e.action==='DIRECTION' && e.after.direction!==first.after.direction)
    const start='我记得第 '+first.month+' 个月的选择，是「'+chosen(first)+'」。'
    if(change) return cite(start+'到了第 '+change.month+' 个月，我转向了「'+chosen(change)+'」。换方向时要重新积累准备，已经走过的那段路仍然算数。',first,change,end)
    if(!result) return cite(start+'到现在我还在准备，没看到这次选择的完整结果。',first,end)
    return cite(start+'第 '+result.month+' 个月，我第一次'+(result.action==='SUCCESS'?'完成了一个阶段':'没达到阶段目标')+
      '。回头看，那次选择只决定了开头，后来的日程和投入也影响了结果。',first,events[result.causeMonth-1],result)
  }
  if(topic===1){
    const costliest=events.reduce((best,e,i)=>{
      const delta=e.after.hoursSpent-(events[i-1]?.after.hoursSpent??0)
      return delta>best.delta?{event:e,delta}:best
    },{event:first,delta:0})
    const life=stats.life
    const impact=life?'我还留了 '+life.totalSpare+' 小时空闲'+(life.totalFamily?'和 '+life.totalFamily+' 小时陪伴时间':'')+
      '。'+(life.highStressMonths?'有 '+life.highStressMonths+' 个月的压力达到了 60。':''):''
    return cite(direction+'这 '+end.month+' 个月，我在计划上用了 '+stats.hoursSpent+' 小时。最忙的一次在第 '+costliest.event.month+
      ' 个月，单月投入 '+costliest.delta+' 小时。'+(stats.restMonths?'也有 '+stats.restMonths+' 个月，我休息了或临时被打断。':'这段时间还没有整月停下来。')+
      (stats.costs?'另外花了 '+stats.costs+' 点模拟预算。':'')+impact,costliest.event,last(events,'REST')??last(events,'INTERRUPTED'),end)
  }
  if(topic===2){
    if(!setback) return cite('这段路还没有一次没通过的阶段检验。我没法从这份记录里知道，真正受阻时自己会怎么做。',end)
    const after=events.find(e=>e.month>setback.month && e.decision)
    const win=events.find(e=>e.month>setback.month && e.action==='SUCCESS')
    return cite('第 '+setback.month+' 个月的尝试没能完成。'+(after?'再做决定时，我选了「'+chosen(after)+'」。':'之后还没走到下一个选择。')+
      (win?'后来第 '+win.month+' 个月，我完成了一步。':'后面还没看到新的阶段成果。'),setback,after,win)
  }
  const routine=[...events].reverse().find(e=>e.action==='ROUTINE' && e.after.direction===stats.direction &&
    e.after.life?.phase===stats.life?.phase)
  const trial=routine?.text.replace(/^.*?你(只留下一小段时间，|换了个时段，)?/,'').replace(/。$/,'')
  return cite(direction+(trial?'我会先试试「'+trial+'」，只给它一个短时段。':'我会先空出一段短时间，试试最小的一步。')+
    '做完记下花了多久、哪里最难，以及下周还愿不愿意继续。有了这些，再去考虑「'+stats.target+'」。',routine,end)
}

export function extracts(events:Moment[]) {
  const end=events.at(-1)!
  const picks=[events.find(e=>e.decision),last(events,'DIRECTION'),last(events,'REST'),last(events,'INTERRUPTED'),
    last(events,'ROUTINE'),last(events,'ATTEMPT'),last(events,'SETBACK'),last(events,'SUCCESS'),end]
  return [...new Set(picks.filter((e):e is Moment=>!!e))].sort((a,b)=>a.month-b.month).map(e=>{
    const s=e.after
    const detail=e.decision ? '选择「'+chosen(e)+'」' : e.action==='BEGIN' || e.action==='REVIEW' ? e.title : e.text
    return {month:e.month,text:(detail+' · '+e.context+'。累计投入 '+s.hoursSpent+' 小时，完成 '+s.completed+' 个阶段，停顿 '+s.restMonths+' 个月。').slice(0,320)}
  })
}

export function download(filename:string,content:string,type='text/plain'){
  const href=URL.createObjectURL(new Blob([content],{type:type+';charset=utf-8'}))
  const a=document.createElement('a')
  a.href=href
  a.download=filename
  a.click()
  window.setTimeout(()=>URL.revokeObjectURL(href),1000)
}
