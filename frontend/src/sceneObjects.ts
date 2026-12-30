import type {Decision, Moment, Path} from './path'
import type {Origin} from './archive'
import {photoFor, type Photo} from './scenery'

// Measurements are in the original tile's coordinates (836 × 470.5), not the viewport.
// The clickable object and the animation share this plane, even when the photo is resized.
export type Effect = 'pencil'|'bookmark'|'flask'|'keyboard'|'notes'|'steam'|'file'|'route'|'leaf'
  |'tag'|'checklist'|'sun'|'chopsticks'|'calendar'|'ink'|'lamp'
export type Spot = {
  name:string
  rect:[x:number,y:number,width:number,height:number]
  effect:Effect
  line:string
  at?:[x:number,y:number]
}
type Objects = {question:string;DO:Spot;PLAN:Spot;REST:Spot}
function spot(name:string,rect:Spot['rect'],effect:Effect,line:string,at?:Spot['at']):Spot{
  return {name,rect,effect,line,at}
}

const rooms:Partial<Record<Photo,Objects>>={
  study:{
    question:'书翻开了，先从哪儿开始？',
    DO:spot('拿起铅笔',[412,355,414,154],'pencil','笔尖在第一题旁停了一下。我圈住题目，试着往下写。'),
    PLAN:spot('夹张书签',[676,283,257,132],'bookmark','那一章好像没读懂。先夹张书签，回头从这里看。'),
    REST:spot('打开保温杯',[130,203,110,207],'flask','杯盖轻轻一响。水还是热的，先喝一口吧。')
  },
  project:{
    question:'坐到工作台前，先做点什么？',
    DO:spot('敲键盘',[505,214,337,249],'keyboard','光标闪了两下。我想先让最小的那一部分跑起来。'),
    PLAN:spot('写张便签',[387,384,296,90],'notes','要是第一次用，第一步会点哪里？我把它写了下来。'),
    REST:spot('捧杯子',[768,285,113,132],'steam','手心慢慢暖起来。刚才那个问题，过一会儿再想。',[773,228])
  },
  work:{
    question:'在等候区坐下，想先做什么？',
    DO:spot('打开文件袋',[314,387,214,93],'file','纸角被捏出了折痕。把准备好的东西拿出来试试吧。'),
    PLAN:spot('望向窗边',[592,155,210,130],'route','从家到这扇窗，每天会在路上花多久？'),
    REST:spot('坐一会儿',[116,280,178,159],'leaf','我往椅背靠了靠，恰好看见一片叶子落下来。',[279,144])
  },
  move:{
    question:'东西还没收完，今天先做什么？',
    DO:spot('系上行李牌',[612,298,229,151],'tag','把行李牌系好，地址先空着。去过一天，再做决定。'),
    PLAN:spot('贴张清单',[356,191,251,165],'checklist','哪些东西到了新地方也不能少？我先写下第一件。',[402,148]),
    REST:spot('晒晒太阳',[727,133,165,167],'sun','阳光一点点挪到地板上。今天就收到这里吧。',[732,139])
  },
  care:{
    question:'饭菜刚端上桌，这段时间想怎么过？',
    DO:spot('摆好筷子',[262,375,138,111],'chopsticks','我多摆了一双筷子。这顿饭，想留出时间慢慢吃。'),
    PLAN:spot('留个位置',[256,191,223,108],'calendar','椅子空着。我想了想，最近哪几天总是赶不上饭点？',[246,165]),
    REST:spot('等一等',[513,282,266,156],'steam','热气从碗边飘上来。先安安静静吃顿饭。',[491,240])
  },
  window:{
    question:'窗边正好有一会儿空闲。想做点什么？',
    DO:spot('写一笔',[399,392,188,76],'ink','翻到空白的地方，我写下今天就能试的一小步。',[362,388]),
    PLAN:spot('拧亮台灯',[245,242,115,124],'lamp','灯光落在纸上。我把还拿不准的那一点记了下来。'),
    REST:spot('捧起热茶',[570,353,93,87],'steam','先捧着杯子，看一会儿窗外的树。',[563,331])
  }
}

export function objectsFor(path:Path,previous:Moment,origin:Origin,decision?:Decision|null){
  if(!decision || decision.month!==2 || decision.options.length!==3) return
  const photo=photoFor(path,previous,origin,'DO')
  const room=rooms[photo]
  if(!room) return
  const points=[]
  for(const id of ['DO','PLAN','REST'] as const){
    const option=decision.options.find(o=>o.id===id)
    if(!option) return
    points.push({...room[id],option})
  }
  return {photo,question:room.question,points}
}

export type ObjectRoom=NonNullable<ReturnType<typeof objectsFor>>
