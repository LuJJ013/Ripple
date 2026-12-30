import type {Origin} from './archive'
import type {Decision,Moment,Path} from './path'
import {isPianoStory,photoFor} from './scenery'

export const objects={
  DO:{name:'按下琴键',line:'右手又在老地方停了。我放慢了些，只弹那两小节。',echo:'那晚，琴声断断续续，隔一会儿又响起来。'},
  PLAN:{name:'翻开琴谱',line:'铅笔还夹在谱子里。我在换指的地方，轻轻画了个圈。',echo:'还记得换指的地方吗？那一页的铅笔圈还在。'},
  REST:{name:'拉下灯绳',line:'啪嗒。屋里暗下来。今晚，就让手和琴都歇一歇。',echo:'我还记得那晚关灯时，灯绳轻轻弹回去的声音。'}
}
export type Action=keyof typeof objects

export function canEnterPiano(path:Path,origin:Origin,decision?:Decision|null){
  return decision?.month===2 && isPianoStory(path,origin) && decision.options.length===3 &&
    decision.options.every(option=>Object.hasOwn(objects,option.id))
}

// Derive both the night and the first return from this path's resolved events.
// No shared flag can leak the mark to a sibling branch or to an earlier month.
export function pianoMemory(path:Path,origin:Origin,events:Moment[]){
  const first=events[1]
  if(!first || first.automatic || !first.selected || !canEnterPiano(path,origin,first.decision)) return
  const words=objects[first.selected as Action]
  const back=events.find(e=>e.month>=8 && ['piano','marked'].includes(photoFor(path,e,origin)))
  return {night:words.line,echo:words.echo,month:back?.month}
}
