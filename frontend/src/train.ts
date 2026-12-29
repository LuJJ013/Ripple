// Coordinates are measured in the 1672 × 941 carriage plate.
const glass = new Path2D('M829 0Q733 16 730 123L742 621Q749 728 853 739L1672 805V0Z')

// Blend the overlap once. The moving panorama then wraps without an abrupt cut.
function strip(source:HTMLImageElement,height:number) {
  const tile=document.createElement('canvas')
  const width=Math.round(height*source.naturalWidth/source.naturalHeight)
  const overlap=80
  tile.width=width-overlap
  tile.height=height
  const ctx=tile.getContext('2d')!
  ctx.drawImage(source,0,0,width,height)
  const fade=ctx.createLinearGradient(0,0,overlap,0)
  fade.addColorStop(0,'transparent')
  fade.addColorStop(1,'black')
  ctx.globalCompositeOperation='destination-in'
  ctx.fillStyle=fade
  ctx.fillRect(0,0,tile.width,height)
  ctx.globalCompositeOperation='destination-over'
  ctx.drawImage(source,-tile.width,0,width,height)
  return tile
}

export async function prepareWindow(canvas:HTMLCanvasElement) {
  const load=async(name:string,height:number)=>{
    const img=new Image()
    img.src='/train/'+name+'.png'
    await img.decode()
    return strip(img,height)
  }
  const [river,bank]=await Promise.all([load('river',838),load('bank',432)])
  const ctx=canvas.getContext('2d')!
  ctx.clip(glass)
  const sheen=ctx.createLinearGradient(770,0,1610,500)
  sheen.addColorStop(0,'#4a372423')
  sheen.addColorStop(.46,'#fff2db16')
  sheen.addColorStop(.54,'#fff9df30')
  sheen.addColorStop(.6,'#fff8e522')
  sheen.addColorStop(1,'#372b1707')
  const post=ctx.createLinearGradient(-13,0,13,0)
  post.addColorStop(0,'#514c4000')
  post.addColorStop(.45,'#69685ed9')
  post.addColorStop(.65,'#c0b59dad')
  post.addColorStop(1,'#ded3bd00')

  return (seconds:number,eye:number)=>{
    // The foreground fence is much closer than the opposite river bank.
    const pass=(layer:HTMLCanvasElement,distance:number,y:number)=>{
      const offset=((distance%layer.width)+layer.width)%layer.width
      for(let x=720-offset;x<1672;x+=layer.width) ctx.drawImage(layer,x,y)
    }
    ctx.save()
    ctx.clearRect(720,0,952,810)
    pass(river,seconds*37+eye*15+196,-30)
    ctx.transform(1,.057,0,1,0,-41)
    pass(bank,seconds*485+eye*6+80,403)
    const rail=ctx.createLinearGradient(0,604,0,619)
    rail.addColorStop(0,'#ebe4d6b8')
    rail.addColorStop(.45,'#868474ce')
    rail.addColorStop(1,'#352e2470')
    for(let x=690-(seconds*880%354);x<1700;x+=354){
      ctx.save()
      ctx.translate(x,610)
      ctx.fillStyle=post
      ctx.fillRect(-13,0,26,216)
      ctx.restore()
    }
    ctx.fillStyle=rail
    ctx.fillRect(720,604,960,15)
    ctx.fillStyle='#c2bfa8a8'
    ctx.fillRect(720,660,960,4)
    ctx.fillRect(720,714,960,4)
    ctx.restore()
    ctx.fillStyle=sheen
    ctx.fillRect(720,0,960,810)
  }
}

// Quiet filtered wheel noise, with a pair of impacts at each rail joint.
export function carriageAudio() {
  const ctx=new AudioContext()
  const track=ctx.createBuffer(1,Math.round(ctx.sampleRate*8),ctx.sampleRate)
  const data=track.getChannelData(0)
  for(let i=0;i<data.length;i++){
    const t=i/ctx.sampleRate
    const phase=t%1.6
    const knock=Math.exp(-phase*22)+.68*Math.exp(-((phase+1.39)%1.6)*22)
    data[i]=(Math.random()*2-1)*(.21+.54*knock+.03*Math.sin(t*Math.PI/2))
  }
  const noise=ctx.createBufferSource()
  noise.buffer=track
  noise.loop=true
  const rumble=ctx.createBiquadFilter()
  rumble.type='lowpass'
  rumble.frequency.value=330
  const gain=ctx.createGain()
  gain.gain.value=0
  noise.connect(rumble).connect(gain).connect(ctx.destination)
  noise.start()
  return {
    async set(on:boolean) {
      if(on && ctx.state!=='running') await ctx.resume()
      gain.gain.setTargetAtTime(on?1.1:0,ctx.currentTime,.06)
    },
    close:()=>ctx.close()
  }
}
