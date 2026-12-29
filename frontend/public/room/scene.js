// All geometry uses the camera's 1672 × 941 coordinate system.
class RoomScene {
  static travel = 316
  constructor(canvas) {
    this.ctx = canvas.getContext('2d', {alpha: false})
    this.base = document.createElement('canvas')
    this.base.width = canvas.width
    this.base.height = canvas.height
    this.light = this.base.getContext('2d', {alpha: false})
    // Keep rain behind the sash, the lamp, its arm, and the plant.
    this.left = new Path2D('M345 0H869L866 511H546L582 491Q554 448 506 438L478 386Q465 379 446 389Q414 410 430 439L360 465Z M361 480L444 452L451 462L449 511H365Z')
    this.right = new Path2D('M909 0H1410L1409 442L1384 456L1391 475L1355 485L1332 503L1290 514H908Z')
    this.glass = new Path2D(this.left)
    this.glass.addPath(this.right)
    this.reset()
  }

  reset() {
    this.drops = Array.from({length:220},()=>({
      x:345+Math.random()*1065, y:Math.random()*510,
      radius:.8+Math.random()*2.7, speed:0, wait:Math.random()*9
    }))
    this.streaks = Array.from({length:100},()=>({
      x:345+Math.random()*1080, y:Math.random()*540,
      speed:440+Math.random()*550
    }))
    this.dust = Array.from({length:48},()=>({
      x:200+Math.random()*1270, y:330+Math.random()*490, phase:Math.random()*6.28
    }))
  }

  async load() {
    const image = async name => {
      const img = new Image()
      img.src = 'room/'+name+'.png'
      await img.decode()
      return img
    }
    ;[this.day,this.night,this.lit] = await Promise.all(['day','night','lit'].map(image))
  }

  // Dusk, clouds and the desk lamp are independent light sources. Only
  // rebuild the full-size lighting buffer when the light actually changes.
  expose(minute,cloud,lamp) {
    const key = [Math.round(minute),cloud.toFixed(2),lamp.toFixed(2)].join('/')
    if (this.key===key) return
    this.key = key
    const ease = x => (1-Math.cos(Math.PI*Math.max(0,Math.min(1,x))))/2
    const sun = ease((minute-290)/170)*ease((1210-minute)/170)
    const gold = Math.max(0,1-Math.abs(minute-1080)/120,1-Math.abs(minute-390)/105)
    const c = this.light
    c.save()
    c.drawImage(this.night,0,0,1672,941)
    c.globalAlpha = sun
    c.drawImage(this.day,0,0,1672,941)
    c.globalCompositeOperation = 'multiply'
    c.globalAlpha = cloud*(.17+.48*sun)
    c.fillStyle = '#8898a8'
    c.fillRect(0,0,1672,941)
    c.globalAlpha = gold*(1-cloud*.85)*.72
    c.fillStyle = '#ffbe88'
    c.fillRect(0,0,1672,941)
    // Ambient daylight moves across the desk, independently of the window.
    const x = 450+(minute-350)*1.15
    c.globalCompositeOperation = 'screen'
    const wash = c.createRadialGradient(x,790,12,x,790,550)
    wash.addColorStop(0,'#ffeec6')
    wash.addColorStop(1,'rgba(255,235,188,0)')
    c.fillStyle = wash
    c.globalAlpha = sun*(1-cloud)*.17
    c.fillRect(0,546,1672,395)
    if (lamp>0) {
      c.globalCompositeOperation = 'lighten'
      c.globalAlpha = lamp
      c.drawImage(this.lit,0,0,1672,941)
    }
    c.restore()
    this.sun = sun
  }

  draw(state,dt,time) {
    const {minute,cloud,lamp,rain,windX,windY,heat,opening} = state
    this.expose(minute,cloud,lamp)
    const c = this.ctx
    c.drawImage(this.base,0,0)
    // Show a little less of the exterior than the photograph contains, so
    // the eye can move without bringing the window frame into the distance.
    c.save()
    c.clip(this.left)
    // The source must stay above the lamp's cable (y=378) at both extremes.
    c.drawImage(this.base,407+windX,15+windY,361,349,340,0,532,514)
    c.restore()
    c.save()
    c.clip(this.right)
    c.drawImage(this.base,933+windX,22+windY,445,443,904,0,510,520)
    c.restore()
    const offset = RoomScene.travel*opening
    if (rain>.001) this.rain(c,dt,rain,offset)
    if (offset>0) this.sash(c,offset)
    if (this.sun>.03 && cloud<.95) {
      c.save()
      c.fillStyle = '#fffad5'
      for (const p of this.dust) {
        const wave = Math.sin(time*.55+p.phase)
        c.globalAlpha = (.22+.16*wave)*this.sun*(1-cloud)
        c.beginPath()
        c.arc(p.x+19*wave,p.y+15*Math.cos(time*.28+p.phase),1.4,0,Math.PI*2)
        c.fill()
      }
      c.restore()
    }
    if (heat>.01) this.steam(c,time,heat)
  }

  // A sliding sash passes behind the fixed left pane. The view outside and
  // the original centre post stay put. Sample the frame in the current light.
  sash(c,offset) {
    c.save()
    c.clip(this.glass)
    const edge = 1410-offset
    const rear = 886-offset
    c.fillStyle = 'rgba(23,32,34,.17)'
    c.fillRect(rear,0,909-rear,516)
    const reflection = c.createLinearGradient(rear,0,edge,220)
    reflection.addColorStop(0,'rgba(203,222,227,.12)')
    reflection.addColorStop(.5,'rgba(203,222,227,0)')
    reflection.addColorStop(1,'rgba(234,237,228,.06)')
    c.fillStyle = reflection
    c.fillRect(rear,0,edge-rear,516)
    // The outer lip casts a narrow shadow along the glass.
    for (const x of [rear,edge]) {
      c.fillStyle = 'rgba(11,15,15,.24)'
      c.fillRect(x-5,0,33,516)
      c.drawImage(this.base,872,0,23,514,x,0,23,516)
      c.fillStyle = 'rgba(252,238,203,.22)'
      c.fillRect(x+21,0,1.5,516)
    }
    c.restore()
  }

  rain(c,dt,amount,offset) {
    c.save()
    c.clip(this.glass)
    c.globalAlpha = amount*.07
    c.fillStyle = '#a7b7c9'
    c.fillRect(340,0,1080,520)
    c.globalAlpha = amount*.44
    c.strokeStyle = '#f0f6fa'
    c.lineWidth = 1.2
    c.beginPath()
    for (const p of this.streaks) {
      p.y += dt*p.speed
      p.x -= dt*p.speed*.14
      if (p.y>540 || p.x<343) {p.y = -20; p.x = 345+Math.random()*1140}
      const length = p.speed/37
      c.moveTo(p.x,p.y)
      c.lineTo(p.x-.14*length,p.y+length)
    }
    c.stroke()

    // Rain outside remains visible through the opening. Condensation and
    // beads travel with their glass, never hanging in the open air.
    c.globalAlpha = amount*.08
    c.fillRect(340,0,529,520)
    c.fillRect(908-offset,0,502,520)
    for (const d of this.drops) {
      d.wait -= dt
      if (d.wait<0) {
        d.speed = Math.min(d.speed+dt*47,14*d.radius)
        d.y += dt*d.speed
        d.x += dt*Math.sin(d.y*.15)*4
        if (d.y>525) {
          d.y = -3
          d.x = 345+Math.random()*1065
          d.speed = 0
          d.wait = 0
        } else if (Math.random()<dt*.68) {
          d.speed = 0
          d.wait = 1+Math.random()*4
        }
      }
      if (d.x>868 && d.x<908) continue
      const {y,radius:r,speed} = d
      const x = d.x>=908 ? d.x-offset : d.x
      c.globalAlpha = amount*.26
      if (speed) {
        c.lineWidth = 1
        c.strokeStyle = '#ebf5ff'
        c.beginPath()
        c.moveTo(x,y)
        c.lineTo(x,y-speed*.6)
        c.stroke()
      }
      c.fillStyle = '#111e29'
      c.beginPath()
      c.ellipse(x,y,r,r*1.32+speed*.04,0,0,Math.PI*2)
      c.fill()
      c.globalAlpha = amount*(.42+.22*this.sun)
      c.strokeStyle = '#cbdde4'
      c.lineWidth = .7
      c.beginPath()
      c.ellipse(x,y,r,r*1.32+speed*.04,0,.3,2.7)
      c.stroke()
      c.fillStyle = '#f1f8ff'
      c.beginPath()
      c.arc(x-.23*r,y+.51*r,r*.36,0,Math.PI*2)
      c.fill()
    }
    c.restore()
  }

  steam(c,t,amount) {
    c.save()
    c.globalCompositeOperation = 'screen'
    const fade = c.createLinearGradient(0,663,0,500)
    fade.addColorStop(0,'rgba(245,246,249,.55)')
    fade.addColorStop(1,'rgba(245,246,249,0)')
    c.strokeStyle = fade
    c.globalAlpha = amount*.115
    for (let i=0;i<13;i++) {
      c.beginPath()
      c.lineWidth = 5+i*.4
      for (let j=0;j<=32;j++) {
        const rise = j/32
        const x = 1107+i*3 + rise*(24*Math.sin(t*1.8-rise*7+i*.25)+19*Math.sin(2.1*t-3*rise+i*.35))
        c.lineTo(x,663-rise*163)
      }
      c.stroke()
    }
    c.restore()
  }
}
