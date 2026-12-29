const $ = id => document.getElementById(id)
const room = $('room')
const camera = $('camera')
const audio = new Ambience()
const reduced = matchMedia('(prefers-reduced-motion: reduce)')
const dayMinutes = 24*60
const hour = $('hour')
const stops = [...document.querySelectorAll('[data-minute]')]
const wrap = m => (m+dayMinutes)%dayMinutes
// Keep the evening, midnight and early hours contiguous on the slider.
const onTrack = m => m<Number(hour.min) ? m+dayMinutes : m
const skies = {
  clear: {cloud:0,rain:0},
  cloud: {cloud:.63,rain:0},
  rain: {cloud:1,rain:1}
}
const weatherButtons = [...document.querySelectorAll('[data-weather]')]
let weather = weatherButtons[Math.floor(Math.random()*weatherButtons.length)].dataset.weather
const scene = new RoomScene($('view'))
const state = {
  minute:980, lamp:0, ...skies[weather], windX:0, windY:0, heat:0, zoom:0, opening:0
}
let lampOn = false
let closeUp = false
let windowOpen = false
let windowDrag = null
let playing = true
let scrubbing = false
let simmer = 0
let seek = null
let hintTimer = 0
let px = 0, py = 0
let posX = 0, posY = 0
let viewWidth, viewHeight, sceneWidth, sceneHeight, sceneTop
let elapsed = 0, last = 0, request = 0

function notify(text) {
  clearTimeout(hintTimer)
  $('tip').textContent = text
  hintTimer = setTimeout(()=>$('tip').textContent='',2400)
}

function pressed(button,value) {
  button.setAttribute('aria-pressed',String(value))
}

function size() {
  viewWidth = room.clientWidth
  viewHeight = room.clientHeight
  const aspect = 1672/941
  // In portrait, keep the outermost objects (30% and 67.5%) in thumb reach.
  // Reserve space below the desk for the time slider.
  const narrow = (viewWidth<=800 || viewWidth<=viewHeight) && !(viewHeight<=520 && viewWidth>viewHeight)
  const footer = narrow ? 140 : Math.min(106,viewHeight*.15)
  const available = viewHeight-footer
  sceneWidth = Math.min(viewWidth*1.93, viewHeight*2.23, Math.max(viewWidth*1.03,aspect*available*1.14))
  sceneHeight = sceneWidth/aspect
  sceneTop = Math.min((available-sceneHeight)*.5+footer*.21,available-.88*sceneHeight)
  if (sceneHeight<available) sceneTop = (available-sceneHeight)*.58
  camera.style.width = sceneWidth+'px'
  camera.style.height = sceneHeight+'px'
  camera.style.maskImage = sceneTop>8 ? 'linear-gradient(transparent,black 9%,black 90%,transparent)' :
    sceneWidth<viewWidth ? 'linear-gradient(90deg,transparent,black 6%,black 94%,transparent)' : ''
  frameCamera()
}

function frameCamera() {
  const z = state.zoom
  const scale = 1+z*Math.max(1.45,viewHeight/sceneHeight*1.7-1)
  const x = (viewWidth-sceneWidth*scale)/2 - .176*z*sceneWidth*scale
  const y = sceneTop*(1-z) + z*(viewHeight*.48-.29*sceneHeight*scale)
  const depth = 1+z*2
  camera.style.transform = 'translate3d('+(x-posX*sceneWidth*.009*depth)+'px,'+
    (y-posY*sceneHeight*.01*depth)+'px,0) scale('+scale+')'
  state.windX = -posX*12
  state.windY = -posY*9
}

function showTime() {
  const m = Math.floor(state.minute)
  const clock = [Math.floor(m/60),m%60].map(n=>String(n).padStart(2,'0')).join(':')
  const period = m<300?'深夜':m<480?'清晨':m<690?'上午':m<810?'正午':
    m<1020?'午后':m<1150?'傍晚':'夜晚'
  $('period').textContent = period
  $('clock').textContent = clock
  hour.value = onTrack(m)
  hour.setAttribute('aria-valuetext',period+' '+clock)
  hour.parentElement.style.setProperty('--progress',trackPercent(m))
}

function trackPercent(m) {
  return (onTrack(m)-Number(hour.min))/(hour.max-hour.min)*100+'%'
}

function setPlay(value) {
  playing = value
  pressed($('play'),playing)
  $('play').title = playing?'暂停时间':'播放时间'
  $('play').setAttribute('aria-label',$('play').title)
}

function look(value) {
  closeUp = value
  windowDrag = null
  px = py = 0
  $('objects').hidden = value
  $('windowTools').hidden = !value
  room.classList.toggle('near',value)
  if (value) $('slide').focus({preventScroll:true})
  else $('window').focus({preventScroll:true})
}

function slide(open) {
  windowDrag = null
  windowOpen = open
  $('slide').querySelector('span').textContent = open?'关上窗户':'拉开窗户'
  $('slide').classList.toggle('open',open)
  audio.tap(420,.16,.32)
}

function bindWindow() {
  const view = $('view')
  $('slide').onclick = ()=>slide(!windowOpen)
  view.onpointerdown = e=>{
    if (!closeUp || !e.isPrimary || e.button!==0 || room.classList.contains('clean')) return
    view.setPointerCapture(e.pointerId)
    windowDrag = {id:e.pointerId, x:e.clientX, start:state.opening}
  }
  view.onpointermove = e=>{
    if (windowDrag?.id!==e.pointerId) return
    const travel = Math.min(viewWidth*.5, view.getBoundingClientRect().width*RoomScene.travel/1672)
    state.opening = Math.max(0,Math.min(1,windowDrag.start+(windowDrag.x-e.clientX)/travel))
  }
  view.onlostpointercapture = e=>{
    if (windowDrag?.id===e.pointerId) slide(state.opening>=.5)
  }
}

function selectSky(value) {
  weather = value
  for (const b of weatherButtons) pressed(b,b.dataset.weather===weather)
}

function toggleControls() {
  const clean = room.classList.toggle('clean')
  pressed($('quiet'),clean)
  $('quiet').title = clean?'显示界面':'隐藏界面'
  $('quiet').setAttribute('aria-label',$('quiet').title)
  if (!clean) $('quiet').focus({preventScroll:true})
}

function interact() {
  // A drag or note temporarily suspends the clock, without losing play/pause.
  let startX = 0
  hour.onpointerdown = e=>{
    if (!e.isPrimary || e.button!==0) return
    startX = e.clientX
    scrubbing = true
    seek = null
    hour.setPointerCapture(e.pointerId)
  }
  // The range stays above the dots so dragging can start on any marker.
  // A tap, unlike a drag, lands on the exact preset minute.
  hour.onpointerup = e=>{
    if (!scrubbing || !e.isPrimary || Math.abs(e.clientX-startX)>4) return
    const stop = stops.find(b=>{
      const {left,width} = b.getBoundingClientRect()
      return Math.abs(e.clientX-left-width/2)<=8
    })
    if (stop) {
      state.minute = Number(stop.dataset.minute)
      showTime()
    }
  }
  hour.onlostpointercapture = ()=>{scrubbing = false}
  hour.oninput = ()=>{
    seek = null
    state.minute = wrap(Number(hour.value))
    showTime()
  }
  hour.onkeydown = e=>{
    const next = e.key==='ArrowRight' || e.key==='ArrowUp'
    const prev = e.key==='ArrowLeft' || e.key==='ArrowDown'
    if ((next && hour.value===hour.max) || (prev && hour.value===hour.min)) {
      e.preventDefault()
      hour.value = next?hour.min:hour.max
      hour.oninput()
    }
  }
  $('play').onclick = ()=>setPlay(!playing)
  for (const b of stops) {
    b.style.left = trackPercent(Number(b.dataset.minute))
    b.onclick = ()=>{seek = Number(b.dataset.minute)}
  }
  selectSky(weather)
  for (const b of weatherButtons) b.onclick = ()=>selectSky(b.dataset.weather)
  bindWindow()
  $('lamp').onclick = ()=>{
    lampOn = !lampOn
    pressed($('lamp'),lampOn)
    $('lamp').querySelector('span').textContent = lampOn?'关灯':'开灯'
    audio.tap(1750,.42,.08)
    audio.tap(650,.32,.09,.045)
  }
  $('window').onclick = ()=>look(true)
  $('return').onclick = ()=>look(false)
  $('tea').onclick = ()=>{
    if (simmer>18.8) return
    simmer = 20
    notify('添了热茶。歇一会儿吧。')
    audio.pour()
  }
  $('book').onclick = ()=>{
    seek = null
    $('stamp').textContent = $('clock').textContent+'　·　'+
      document.querySelector('[data-weather][aria-pressed=true]').ariaLabel
    $('journal').showModal()
    audio.tap(2100,.1,.38)
  }
  $('journal').onclick = e=>{
    if (e.target===$('journal')) $('journal').close()
  }
  $('quiet').onclick = toggleControls
  $('sound').onclick = async ()=>{
    try {
      $('sound').disabled = true
      pressed($('sound'),await audio.toggle())
      notify(audio.enabled?'环境音已开启':'已静音')
    } catch {
      notify('当前浏览器无法开启环境音')
    } finally {
      $('sound').disabled = false
    }
  }
  room.onpointermove = e=>{
    if (windowDrag || scrubbing) return
    px = e.clientX/viewWidth*2-1
    py = e.clientY/viewHeight*2-1
  }
  room.onpointerleave = ()=>{px = py = 0}
  room.onpointerup = e=>{if(e.pointerType==='touch') px = py = 0}
  room.onclick = e=>{
    if (room.classList.contains('clean') && !e.target.closest('button')) toggleControls()
  }
  document.addEventListener('keydown',e=>{
    if ($('journal').open || e.key!=='Escape') return
    if (room.classList.contains('clean')) toggleControls()
    else if (closeUp) look(false)
  })
  window.addEventListener('resize',size)
  document.addEventListener('visibilitychange',()=>{
    if (document.hidden) {
      cancelAnimationFrame(request)
      if (audio.enabled) audio.ctx.suspend()
    } else {
      last = 0
      if (audio.enabled) audio.ctx.resume()
      request = requestAnimationFrame(render)
    }
  })
}

function render(now) {
  request = requestAnimationFrame(render)
  if (last && now-last<1000/35) return
  const dt = last ? Math.min(.12,(now-last)/1000) : 0
  last = now
  const still = reduced.matches
  const approach = (value,target,speed) => {
    if (still || Math.abs(value-target)<.001) return target
    return value+(target-value)*(1-Math.exp(-speed*dt))
  }
  if (!scrubbing && !$('journal').open && (playing || seek!==null)) {
    if (seek!==null) {
      // Signed shortest distance on the clock, including the midnight seam.
      const distance = wrap(seek-state.minute+720)-720
      state.minute = wrap(state.minute+approach(0,distance,9))
      if (still || Math.abs(distance)<.45) {
        state.minute = seek
        seek = null
      }
    } else state.minute = wrap(state.minute+dt*15)
    showTime()
  }
  posX = still?0:approach(posX,px,6)
  posY = still?0:approach(posY,py,6)
  state.zoom = approach(state.zoom,closeUp?1:0,6)
  if (!windowDrag) state.opening = approach(state.opening,windowOpen?1:0,6)
  state.lamp = approach(state.lamp,lampOn?1:0,14)
  state.cloud = approach(state.cloud,skies[weather].cloud,2)
  state.rain = approach(state.rain,skies[weather].rain,2.2)
  simmer = Math.max(0,simmer-dt)
  state.heat = approach(state.heat,Math.min(1,simmer/14),3)
  frameCamera()
  if (!still) elapsed += dt
  scene.draw(state,still?0:dt,elapsed)
  audio.update(state)
}

scene.load().then(()=>{
  size()
  showTime()
  interact()
  render(performance.now())
  $('loading').hidden = true
}).catch(()=>{
  $('loading').textContent = '房间未加载。请将 room.html 和 room 文件夹放在一起后刷新。'
})
