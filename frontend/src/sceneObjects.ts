import type {Decision, Moment, Path} from './path'
import type {Origin} from './archive'
import {photoFor, type Photo} from './scenery'

// Measurements are in the original tile's coordinates (836 × 470.5), not the viewport.
// The clickable object and the animation share this plane, even when the photo is resized.
export type Effect = 'pencil'|'bookmark'|'flask'|'keyboard'|'notes'|'steam'|'file'|'route'|'leaf'
  |'tag'|'checklist'|'sun'|'chopsticks'|'calendar'|'ink'|'lamp'
  |'paint'|'swatch'|'steps'|'flag'|'string'|'score'|'sail'|'bell'|'water'|'clock'|'shade'|'silence'|'orange'|'key'|'page'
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
  },
  painting:{
    question:'画还没干，想再添一笔吗？',
    DO:spot('添一片叶子',[615,295,315,261],'paint','笔尖沿着叶脉走了一遍。一点深绿慢慢洇开。'),
    PLAN:spot('试试颜色',[225,228,253,174],'swatch','纸边还空着。调一点水，先看看颜色干了是什么样。'),
    REST:spot('搁下笔',[359,364,97,190],'sun','把笔搁在窗边。剩下的，留给下一次。',[425,82])
  },
  running:{
    question:'风从弯道吹来，要出发吗？',
    DO:spot('踏上跑道',[442,358,302,157],'steps','脚尖越过白线，耳边只剩鞋底落地的声音。',[451,403]),
    PLAN:spot('找折返点',[717,238,171,119],'flag','就到那边的球门。先看看这段路怎么跑更舒服。',[700,235]),
    REST:spot('到树下歇脚',[127,238,168,210],'leaf','我走到树荫里，等呼吸慢慢平下来。',[181,124])
  },
  guitar:{
    question:'吉他还靠在椅子上。试一声吗？',
    DO:spot('拨一下弦',[340,205,130,197],'string','指腹轻轻擦过琴弦。等它安静下来，再试一遍。'),
    PLAN:spot('圈一小段',[734,278,169,114],'score','纸上有几处没想明白。先圈出最容易停下来的地方。',[750,287]),
    REST:spot('靠窗坐坐',[77,197,131,244],'sun','窗纱拂了一下。今天让手指也放个假。',[48,158])
  },
  coast:{
    question:'海风吹进来了。今天去哪里？',
    DO:spot('看远处的船',[612,232,296,105],'sail','一条白线划过海面。我想走下楼，看看这里普通的一天。',[603,227]),
    PLAN:spot('倚着栏杆',[387,323,224,91],'flag','从这里往下看，买菜、出门，哪条路最近？',[406,318]),
    REST:spot('摸摸叶子',[144,237,216,185],'leaf','叶片轻轻擦过手背。先在这里吹会儿风。',[190,203])
  },
  neighborhood:{
    question:'巷口的树影动了。往哪儿走？',
    DO:spot('按响车铃',[282,348,177,166],'bell','车铃清脆地响了一声。今天，想换条路走走。',[277,268]),
    PLAN:spot('认一认路',[640,294,232,146],'steps','巷子尽头还有一条小路。走之前，先看清拐弯的地方。',[640,356]),
    REST:spot('站在树下',[144,165,153,138],'leaf','一片叶子打着转，落在车轮边。这里很安静。',[209,179])
  },
  hometown:{
    question:'院子里有风。想先做什么？',
    DO:spot('走进院子',[390,279,159,161],'steps','门外的路有些陌生。先从脚下这段走起。',[413,395]),
    PLAN:spot('扣一扣门环',[132,254,121,183],'bell','门环轻轻碰了两下。我想了想，回来生活要准备些什么。',[129,265]),
    REST:spot('掬一捧水',[538,360,133,88],'water','水面漾开几圈波纹，手心凉了下来。',[528,357])
  },
  cafe:{
    question:'窗边有张空桌。坐下来做点什么？',
    DO:spot('画出想法',[393,358,290,120],'ink','在空白处落下第一笔，好像就知道下一步了。',[404,369]),
    PLAN:spot('留个位置',[144,202,145,115],'calendar','先把要想清楚的事写下，给它留一点时间。',[137,173]),
    REST:spot('喝口咖啡',[568,250,115,98],'steam','杯沿还烫。我靠着椅背，等它凉一点。',[568,213])
  },
  plan:{
    question:'摊开这一页，想把时间留给什么？',
    DO:spot('拿笔写下',[485,290,244,120],'ink','第一行总是写得最慢。好在这一页还很长。',[497,331]),
    PLAN:spot('圈个日子',[213,234,193,167],'score','翻了几页，终于找到一段不用赶时间的空档。',[237,258]),
    REST:spot('看看表',[725,261,89,151],'clock','秒针走了一圈。我把这段时间留给自己。',[724,266])
  },
  rest:{
    question:'下午还长，想怎么过？',
    DO:spot('倒一杯茶',[619,289,113,128],'steam','茶叶一点点舒展开来。我也想动手做件小事。',[617,246]),
    PLAN:spot('靠着抱枕',[209,216,201,170],'sun','靠着坐一会儿，想想有什么可以晚点再做。',[276,95]),
    REST:spot('盖好毯子',[366,365,224,124],'shade','毯子是暖的。就这样，闭一会儿眼睛。')
  },
  reading:{
    question:'台灯还亮着。再做一题吗？',
    DO:spot('动笔试试',[470,386,270,96],'ink','我把手边的提示盖住，自己写下第一步。',[507,390]),
    PLAN:spot('翻翻旧书',[88,306,156,122],'checklist','我把还没弄懂的地方记在书页边。',[106,281]),
    REST:spot('关灯',[656,141,155,144],'shade','把灯关上，窗外的蓝色慢慢显出来。')
  },
  sketch:{
    question:'草稿摊了一桌。先看哪里？',
    DO:spot('试画一遍',[577,312,289,181],'ink','把手头的想法连起来，看看哪一步走不通。',[443,324]),
    PLAN:spot('勾一条便签',[162,357,170,115],'score','把最担心出错的地方圈出来，回头再试。',[148,345]),
    REST:spot('把笔放回去',[130,146,116,146],'shade','笔尖落进笔筒。今天就到这里吧。')
  },
  home:{
    question:'橘子剥好了。还有一点时间。',
    DO:spot('让手机静音',[240,365,194,104],'silence','手机安静下来。这段空档终于可以完整地留下。',[238,370]),
    PLAN:spot('留个位置',[268,191,215,105],'calendar','如果临时有事，哪一天还能一起坐下来？',[255,181]),
    REST:spot('剥一瓣橘子',[539,350,163,125],'orange','指尖沾了点橘子皮的清香。慢一点吃。',[532,352])
  },
  evening:{
    question:'天色暗了下来。还想试试吗？',
    DO:spot('接着写',[399,391,182,79],'ink','纸上留着一点空白，刚好能写下这次的打算。',[362,389]),
    PLAN:spot('翻开旧书',[133,353,103,86],'checklist','先核对一下，哪里还需要补一补。',[138,340]),
    REST:spot('关上灯',[245,242,115,124],'shade','灯暗了，今天就先到这里。')
  },
  keys:{
    question:'琴还在窗边。今天想怎么过？',
    DO:spot('试一颗键',[465,293,362,55],'key','指尖落下，琴声在房间里停了一会儿。'),
    PLAN:spot('翻开琴谱',[402,158,132,97],'page','我把琴谱摊在手边，想再看清那一处指法。'),
    REST:spot('拉下灯绳',[680,126,83,133],'shade','灯暗下来了。今晚，让琴也安静一会儿。')
  }
}

export function objectsFor(path:Path,previous:Moment,origin:Origin,decision?:Decision|null){
  if(!decision) return
  const first=decision.month===2
  const ids=first?['DO','PLAN','REST']:['TRY','WAIT','REST']
  const extras=decision.options.filter(o=>!first && ['PAIR','TOOLS'].includes(o.id))
  if(decision.options.length!==3+extras.length || !ids.every(id=>decision.options.some(o=>o.id===id))) return
  const base=photoFor(path,previous,origin,ids[0])
  // Return to a more intimate setting on later visits. The active route still determines the subject.
  const later:Partial<Record<Photo,Photo>>={study:'reading',project:'sketch',care:'home',window:'evening',piano:'keys',marked:'keys'}
  const photo=(!first && later[base]) || base
  const room=rooms[photo]
  if(!room) return
  const points=(['DO','PLAN','REST'] as const).map((key,i)=>({
    ...room[key],option:decision.options.find(o=>o.id===ids[i])!
  }))
  const question=first?room.question:'这次，要不要'+points[0].option.label+'？'
  return {photo,question,points,extras,marked:base==='marked'}
}

export type ObjectRoom=NonNullable<ReturnType<typeof objectsFor>>
