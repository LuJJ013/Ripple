import type {Origin} from './archive'
import {chosen,type Moment,type Path} from './path'
import {objectsFor} from './sceneObjects'
import {pianoMemory} from './pianoStory'
import {photoFor,photos,type Photo} from './scenery'

export type Print = {
  month:number;date:string;heading:string;caption:string;photo:Photo;choiceMonth?:number
  zoom:number;x:number;y:number
}

// Establish the detail in the first frame, a different angle in the second and the full room last.
// Coordinates are fractions of the original tile. The print and the download share this crop.
function crop(photo:Photo,index:number,focus?:number[]){
  if(index>=2) return {zoom:1,x:.5,y:.5}
  const subject=focus ? [focus[0]/836,focus[1]/470.5] : undefined
  const views:Partial<Record<Photo,number[]>>={
    study:[.6,.77,.18,.43],reading:[.52,.76,.78,.31],move:[.71,.65,.39,.36],
    project:[.59,.48,.23,.6],work:[.38,.81,.72,.22],care:[.36,.72,.55,.49],
    guitar:[.41,.44,.8,.52],painting:[.72,.62,.26,.46],running:[.58,.74,.21,.4],
    neighborhood:[.33,.74,.76,.47],coast:[.7,.46,.2,.57],hometown:[.43,.52,.69,.45],
    keys:[.55,.63,.76,.2],marked:[.56,.45,.79,.22],piano:[.64,.58,.3,.41],
    window:[.5,.76,.27,.43],evening:[.52,.76,.27,.43],rest:[.74,.59,.24,.43]
  }
  const anchors=views[photo] ?? [.35,.65,.74,.44]
  const [cx,cy]=subject ?? anchors.slice(2*index)
  const zoom=index===0?1.85:1.48
  const offset=(v:number)=>Math.min(1,Math.max(0,(v*zoom-.5)/(zoom-1)))
  return {zoom,x:offset(cx),y:offset(cy)}
}

// Pick real months from this path, with a preference for a change of direction or a setback.
// A very quiet year is allowed to have neither. Never draw a new outcome for the album.
export function makeAlbum(path:Path,events:Moment[],origin:Origin):Print[]{
  const end=events.at(-1)!
  const first=events.find(e=>!!e.decision) ?? events[0]
  const last=end.action==='REVIEW' && end.causeMonth>first.month+1 ? events[end.causeMonth-1] : end
  const interval=events.slice(first.month,last.month-1)
  const different=interval.filter(e=>e.text!==last.text && e.text!==first.text)
  const between=different.length?different:interval
  const turn=between.find(e=>e.action==='DIRECTION' && e.title==='换个方向') ??
    between.find(e=>e.action==='SETBACK') ?? between.find(e=>e.action==='SUCCESS') ??
    between.find(e=>e.decision && !e.automatic) ?? between[Math.floor(between.length/2)]
  const memory=pianoMemory(path,origin,events)
  const moments=[first,turn,last].filter((e,i,list)=>e && list.indexOf(e)===i)
  return moments.map((e,index)=>{
    const result=['SUCCESS','SETBACK'].includes(e.action)
    const cause=result && e.causeMonth ? events[e.causeMonth-1] : undefined
    const decision=e.decision?e:cause?.decision?cause:undefined
    const room=e.decision && !e.automatic ? objectsFor(path,events[e.month-2],origin,e.decision) : undefined
    const spot=room?.points.find(p=>p.option.id===e.selected)
    let heading=e.title
    let caption=e.text
    if(e.decision){
      heading=e.automatic?'人物代选':e===first?'那次选择':e.action==='DIRECTION'?'换条路走':'我的决定'
      caption=chosen(e)
      if(!e.automatic && e.month===2 && memory) caption=memory.night
      else if(spot) caption=spot.line
      else if(e.action==='DIRECTION') caption='「'+chosen(e)+'」'
    }else if(result){
      const phase=cause?.after.life?.phase
      heading=phase || (e.action==='SETBACK'?'没能如愿':'迈出一步')
    }else if(e===first) heading='起点'
    else if(e===last) heading='走到这里'
    // Both the displayed print and the optional download use the same edited caption.
    const chars=Array.from(caption.replace(/\s+/g,' ').trim())
    caption=chars.length>68?chars.slice(0,67).join('')+'…':chars.join('')
    const photo=spot && room?room.photo:photoFor(path,e,origin)
    return {month:e.month,date:e.date,heading,caption,choiceMonth:decision?.month,
      photo,...crop(photo,e===last?2:index,spot?.rect)}
  })
}

function writeLines(ctx:CanvasRenderingContext2D,text:string,x:number,y:number,width:number){
  let line=''
  for(const ch of text){
    if(line && ctx.measureText(line+ch).width>width){
      ctx.fillText(line,x,y)
      y+=50
      line=''
    }
    line+=ch
  }
  if(line) ctx.fillText(line,x,y)
}

// The piano sheet is a separate layer on top of the photograph. Keep its pencil mark on the print.
function drawPage(ctx:CanvasRenderingContext2D,x:number,y:number,w:number,h:number){
  ctx.translate(x,y)
  ctx.scale(w,h)
  for(const side of [0,1]){
    const left=.48+side*.085
    ctx.fillStyle=side?'#ead2a7':'#d7bb93'
    ctx.fillRect(left,.365,.085,.16)
    ctx.fillStyle='#846e54'
    for(let group=0;group<3;group++){
      for(let i=0;i<5;i++) ctx.fillRect(left+.007,.386+group*.046+i*.004,.071,.0013)
    }
  }
  ctx.strokeStyle='#933d24'
  ctx.lineWidth=.0027
  ctx.beginPath()
  ctx.ellipse(.601,.441,.021,.028,-.1,0,Math.PI*2)
  ctx.stroke()
}

// Draw only the visible captions and local scene tiles. Never serialize the save or account data.
export async function albumImage(prints:Print[],years:number):Promise<Blob>{
  const canvas=document.createElement('canvas')
  canvas.width=1080
  canvas.height=244+prints.length*786
  const ctx=canvas.getContext('2d')
  if(!ctx) throw new Error()
  ctx.fillStyle='#f8f3e8'
  ctx.fillRect(0,0,canvas.width,canvas.height)
  ctx.fillStyle='#25241e'
  ctx.font='bold italic 58px Georgia,serif'
  ctx.fillText('WhatIf',66,98)
  ctx.font='34px SimSun,serif'
  ctx.textAlign='right'
  ctx.fillText('这一路  /  '+years+' 年',1014,96)
  ctx.textAlign='left'
  for(const [i,item] of prints.entries()){
    const tile=photos[item.photo]
    const picture=new Image()
    picture.src=tile.src
    await picture.decode()
    const w=picture.naturalWidth/(tile.x===50?1:2)
    const h=picture.naturalHeight/(tile.x===50?1:2)
    const y=154+i*786
    const scale=tile.x===50?1:1.02
    const width=w/(item.zoom*scale), height=h/(item.zoom*scale)
    const x0=(tile.x===75?w:0)+(w-w/scale)/2+item.x*(w/scale-width)
    const y0=(tile.y===75?h:0)+(h-h/scale)/2+item.y*(h/scale-height)
    ctx.drawImage(picture,x0,y0,width,height,66,y,948,534)
    if(item.photo==='marked'){
      const fw=948*item.zoom*scale,fh=534*item.zoom*scale
      // Move the clipping rectangle with the output row, independently of the crop.
      ctx.save()
      ctx.beginPath()
      ctx.rect(66,y,948,534)
      ctx.clip()
      drawPage(ctx,66-(x0-w)*948/width,y-(y0-h)*534/height,fw,fh)
      ctx.restore()
    }
    ctx.fillStyle='#8c6238'
    ctx.font='29px "Microsoft YaHei",sans-serif'
    ctx.fillText(item.date+'   /   '+item.heading,66,y+585)
    ctx.fillStyle='#25241e'
    ctx.font='36px SimSun,serif'
    writeLines(ctx,item.caption,66,y+643,946)
  }
  ctx.fillStyle='#746851'
  ctx.font='26px "Microsoft YaHei",sans-serif'
  ctx.fillText('WhatIf   ·   一段虚构的人生推演',66,canvas.height-53)
  return new Promise((resolve,reject)=>canvas.toBlob(blob=>blob?resolve(blob):reject(new Error()),'image/png'))
}
