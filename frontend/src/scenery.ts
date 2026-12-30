import type {Origin} from './archive'
import type {Moment, Path, Scene} from './path'

// Each atlas is a 2 × 2 sheet. Keep the seams outside the visible area.
function still(sheet:string,tile:number,alt:string) {
  return {src:'/scenes/'+sheet+'.png',alt,x:tile%2 ? 75 : 25,y:tile<2 ? 25 : 75}
}
function room(time:string,alt:string) {
  return {src:'/room/'+time+'.png',alt,x:50,y:50}
}

export const photos={
  study:still('craft',0,'自习桌上的书和习题'),
  work:still('craft',1,'办公楼里的等候区'),
  project:still('craft',2,'摆着电脑和样稿的工作台'),
  piano:still('craft',3,'窗边的钢琴'),
  care:still('places',0,'家里的一桌饭菜'),
  move:still('places',1,'房间里的搬家纸箱'),
  coast:still('places',2,'从阳台望见的海面'),
  neighborhood:still('places',3,'树荫下的街坊小路'),
  rest:still('pause',0,'沙发旁的一杯茶'),
  plan:still('pause',1,'摊开的日程本'),
  cafe:still('pause',2,'小桌上的两杯咖啡'),
  tools:still('pause',3,'桌上备好的工具和资料'),
  hometown:still('paths',0,'老屋门前的院子'),
  running:still('paths',1,'晨光里的跑道'),
  painting:still('paths',2,'画笔和水彩本'),
  guitar:still('paths',3,'椅子上的吉他'),
  reading:still('quiet',0,'台灯下的自习笔记'),
  home:still('quiet',1,'餐桌上的手机和橘子'),
  sketch:still('quiet',2,'手绘的项目草图'),
  keys:still('quiet',3,'傍晚家中的钢琴'),
  marked:still('quiet',3,'琴架上摊着旧琴谱，换指处留着一个铅笔圈'),
  window:room('day','白天的窗边'),
  evening:room('lit','亮着灯的窗边')
}
export type Photo=keyof typeof photos
const defaults:Record<Scene,Photo>={
  WORK:'work',MUSIC:'piano',PROJECT:'project',STUDY:'study',MOVE:'move',CARE:'care',GENERAL:'window'
}
const flexible:Partial<Record<Scene,Photo>>={
  MUSIC:'keys',PROJECT:'sketch',STUDY:'reading',CARE:'home',GENERAL:'evening'
}

// Only refine the active route, never scan both choices or the generated narrative.
function detail(label:string,scene:Scene):Photo|undefined {
  if(/还是|或者/.test(label)) return
  const text=label.split(/[，,。；;！!\n]/).filter(s=>!/(不想|不要|不再|不去|不搬|不回|不练|不学|不打算|放弃|离开|拒绝|辞掉|取消|停止|暂缓|告别)/.test(s)).join(' ')
  if(!text) return
  if(/留在原|留在这|留下来|不挪窝|家附近|街坊|原来的地方/.test(text)) return 'neighborhood'
  if(/回老家|回到老家|回乡|回家乡|返乡|回村/.test(text)) return 'hometown'
  if(/海边|海滨|海岛|海岸/.test(text)) return 'coast'
  if(scene==='STUDY' && /考试|高考|中考|考研|备考|升学|读研/.test(text)) return 'study'
  if(scene==='PROJECT' && /编程|软件项目|做网站|开发软件/.test(text)) return 'project'
  if(/跑步|晨跑|夜跑|长跑|慢跑|马拉松|田径/.test(text)) return 'running'
  if(/画画|绘画|插画|水彩|油画|素描|美术|画一幅|学画/.test(text)) return 'painting'
  if(/吉他/.test(text)) return 'guitar'
  if(/钢琴|练琴|弹琴/.test(text)) return 'piano'
  if(/咖啡店|咖啡馆|咖啡厅/.test(text)) return 'cafe'
  if(/下厨|做饭|烹饪|学做菜|陪家人|陪父母/.test(text)) return 'care'
  if(/居家办公|在家办公|远程工作|远程办公/.test(text)) return 'project'
  if(scene!=='GENERAL') return
  if(/考研|备考|上学|读研|读书|自习|考证|复习|学习/.test(text)) return 'study'
  if(/找工作|求职|岗位|面试|就业|应聘|转行|跳槽|上班/.test(text)) return 'work'
  if(/创业|开源|编程|做网站|做项目|做产品|写代码|开发软件/.test(text)) return 'project'
  if(/搬家|搬到|搬去|换(?:一?[个座])?城市|换个地方生活|试住|租房/.test(text)) return 'move'
  if(/休息|休整|放松|休假/.test(text)) return 'rest'
  if(/陪伴|照顾/.test(text)) return 'care'
  if(/写作|写小说|写日记|写书/.test(text)) return 'plan'
}

type Setting=Pick<Path,'scenario'|'directions'|'life'> & Partial<Pick<Path,'answers'>>

export function isPianoStory(path:Setting,origin:Origin){
  if(path.directions || path.scenario!=='MUSIC' || path.life?.a!=='MUSIC') return false
  const subject=detail(origin.wish || origin.question || origin.present,'MUSIC')
  return !subject || subject==='piano'
}

export function photoFor(path:Setting,m:Moment|undefined,origin:Origin,preview?:string):Photo {
  // A submitted AUTO is resolved by Java to the actual selected option for that month.
  const action=preview ?? m?.selected ?? m?.action
  switch(action){
    case 'REST':case 'BLOCKED':return 'rest'
    case 'PLAN':return isPianoStory(path,origin) && (preview==='PLAN' || (m?.month===2 && !m.automatic))?'marked':'plan'
    case 'INTERRUPTED':return 'plan'
    case 'TOOLS':return 'tools'
    case 'PAIR':return 'cafe'
    case 'WAIT':return 'plan'
  }
  if(!path.directions){
    if(isPianoStory(path,origin)){
      if(!m || m.month===1) return preview==='DO'?'piano':'keys'
      if(m.month>=8 && path.answers?.[2]==='PLAN') return 'marked'
    }
    const scene=m?.after.life?.scene ?? path.scenario
    return detail(origin.wish || origin.question || origin.present,scene) ?? defaults[scene]
  }
  const route=path.directions
  const key=action==='A'?'a':action==='B'?'b':
    m?.after.direction===route.a.name.trim()?'a':m?.after.direction===route.b.name.trim()?'b':undefined
  if(!key) return 'window'
  const active=route[key]
  // A proposed switch belongs to the new route, even when the recorded month followed the other one.
  const scene=(preview===undefined ? m?.after.life?.scene : undefined) ?? path.life?.[key] ?? path.scenario
  const specific=detail(active.name,scene)
  if(specific && specific!==defaults[scene]) return specific
  if(scene==='GENERAL'){
    for(const step of [...active.tasks,...active.goals]){
      const photo=detail(step,scene)
      if(photo) return photo
    }
  }
  if(active.pace==='FLEXIBLE') return flexible[scene] ?? defaults[scene]
  return defaults[scene]
}

export function settingPhotos(path:Setting,origin:Origin,m?:Moment,preview?:string):Photo[]{
  if(path.directions && !preview && !m?.after.direction){
    const a=photoFor(path,m,origin,'A'),b=photoFor(path,m,origin,'B')
    return a===b?[a]:[a,b]
  }
  return [photoFor(path,m,origin,preview)]
}
