import test, {after,before} from 'node:test'
import assert from 'node:assert/strict'
import {chromium} from 'playwright-core'

// Open like a user double-clicking the prototype. No backend, network or profile.
const room = new URL('../../frontend/public/room.html',import.meta.url).href
let browser
before(async()=>{
  browser=await chromium.launch({channel:process.env.WHATIF_TEST_BROWSER || 'chrome'})
})
after(()=>browser?.close())

async function open(t,width,height,reducedMotion='reduce',hasTouch=false) {
  const page=await browser.newPage({viewport:{width,height},reducedMotion,hasTouch})
  const errors=[]
  page.setDefaultTimeout(6000)
  page.on('pageerror',e=>errors.push(e.message))
  page.on('request',r=>{if(!r.url().startsWith('file:')) errors.push(r.url())})
  t.after(async()=>{await page.close();assert.deepEqual(errors,[])})
  await page.goto(room)
  await page.locator('#loading').waitFor({state:'hidden'})
  return page
}

test('进入后自动走时，手动暂停时可以独立调节灯光、天气与时间',async t=>{
  const p=await open(t,1280,760)
  const picture=async()=>{
    // Sample an area away from the controls and the object's hotspot.
    await p.evaluate(()=>new Promise(resolve=>requestAnimationFrame(()=>requestAnimationFrame(()=>requestAnimationFrame(resolve)))))
    return p.screenshot({clip:{x:395,y:320,width:210,height:210}})
  }
  assert.equal(await p.getAttribute('#play','aria-pressed'),'true')
  const start=await p.inputValue('#hour')
  await p.waitForFunction(m=>document.querySelector('#hour').value!==m,start)
  await p.click('#play')
  const day=await picture()
  await p.getByRole('button',{name:'夜晚'}).click()
  await p.getByText('21:30').waitFor()
  const night=await picture()
  assert.notDeepEqual(night,day)
  await p.click('#lamp')
  assert.notDeepEqual(await picture(),night)
  await p.click('[data-weather=cloud]')
  await p.click('[data-weather=rain]')
  assert.equal(await p.getAttribute('#lamp','aria-pressed'),'true')
  await p.click('#play')
  await p.waitForFunction(()=>Number(document.querySelector('#hour').value)>1291)
  await p.click('#play')
  assert.equal(await p.getAttribute('#play','aria-pressed'),'false')
  await p.locator('#hour').press('Home')
  assert.equal(await p.innerText('#clock'),'04:00')
  await p.locator('#hour').press('ArrowLeft')
  assert.equal(await p.innerText('#clock'),'03:59')
  await p.locator('#hour').press('ArrowRight')
  assert.equal(await p.innerText('#clock'),'04:00')
  await p.locator('#hour').press('End')
  await p.click('#play')
  await p.waitForFunction(()=>Number(document.querySelector('#hour').value)<260)
})

test('五个刻度与滑块轨迹对齐，鼠标和触屏点按精确跳转',async t=>{
  for (const [width,height,touch] of [[1280,760,false],[320,640,true],[390,844,true]]) {
    const p=await open(t,width,height,'reduce',touch)
    await p.click('#play')
    const bar=await p.locator('#hour').boundingBox()
    const marks=await p.locator('[data-minute]').evaluateAll(buttons=>buttons.map(b=>{
      const rect=b.getBoundingClientRect()
      const dot=getComputedStyle(b,'::before')
      return {x:rect.left+rect.width/2,y:rect.top+parseFloat(dot.top),
        diameter:parseFloat(dot.width),minute:Number(b.dataset.minute)}
    }))
    assert.deepEqual(marks.map(m=>m.minute),[360,720,1080,1290,0])
    for (const {x,y,diameter,minute} of marks) {
      assert.ok(diameter>=8)
      assert.ok(Math.abs(y-bar.y-bar.height/2)<1)
      const position=((minute||1440)-240)/1439
      assert.ok(Math.abs(x-(bar.x+7+(bar.width-14)*position))<1)
      if (touch) await p.touchscreen.tap(x,y)
      else await p.mouse.click(x,y)
      assert.equal(await p.inputValue('#hour'),String(minute||1440))
    }
  }
})

test('每次打开在三种天气间随机选择，第一帧即与选中的天气一致',async t=>{
  const p=await open(t,980,700)
  // Control just the first random draw on each load, independent of the particles.
  await p.addInitScript(()=>{
    const original=Math.random
    Math.random=()=>{
      Math.random=original
      return Number(window.name)
    }
  })
  for (const [sample,expected] of [[.1,'clear'],[.55,'cloud'],[.99,'rain']]) {
    await p.evaluate(n=>{window.name=String(n)},sample)
    await p.reload()
    await p.locator('#loading').waitFor({state:'hidden'})
    assert.equal(await p.locator('[data-weather][aria-pressed=true]').getAttribute('data-weather'),expected)
    assert.equal(await p.evaluate(()=>state.rain),expected==='rain'?1:0)
    assert.equal(await p.evaluate(()=>state.cloud),expected==='clear' ? 0 : expected==='cloud' ? .63 : 1)
  }
})

test('夜晚与深夜双向跳转均跨越午夜，拖动后恢复自动推进',async t=>{
  const p=await open(t,1280,720,'no-preference')
  await p.click('#play')
  await p.click('[data-minute="1290"]')
  await p.getByText('21:30').waitFor()
  await p.evaluate(()=>{
    window.samples=[]
    const track=()=>{
      window.samples.push([state.minute,scene.sun])
      window.sampleFrame=requestAnimationFrame(track)
    }
    track()
  })
  await p.click('[data-minute="0"]')
  await p.getByText('00:00').waitFor()
  await p.click('[data-minute="1290"]')
  await p.getByText('21:30').waitFor()
  const frames=await p.evaluate(()=>{cancelAnimationFrame(window.sampleFrame);return window.samples})
  assert.ok(frames.length>2)
  assert.ok(frames.every(([m,sun])=>(m>=1290 || m===0) && sun===0))
  const bar=await p.locator('#hour').boundingBox()
  await p.click('#play')
  await p.mouse.move(bar.x+bar.width*.73,bar.y+bar.height/2)
  await p.mouse.down()
  await p.mouse.move(bar.x+bar.width*.83,bar.y+bar.height/2,{steps:6})
  const held=await p.inputValue('#hour')
  assert.ok(Number(held)>1400 && Number(held)<1455,'拖动到午夜附近')
  await p.waitForTimeout(240)
  assert.equal(await p.inputValue('#hour'),held)
  await p.mouse.up()
  await p.waitForFunction(m=>Number(document.querySelector('#hour').value)>m,Number(held))
  assert.equal(await p.getAttribute('#play','aria-pressed'),'true')
})

test('滑窗可按键开关、拖动及保持状态，写字时临时停表',async t=>{
  const p=await open(t,390,844)
  await p.click('#window')
  await p.getByRole('button',{name:'拉开窗户'}).click()
  await p.waitForFunction(()=>state.opening===1)
  await p.click('#return')
  await p.click('#window')
  await p.getByRole('button',{name:'关上窗户'}).click()
  await p.waitForFunction(()=>state.opening===0)
  for (const [from,to,expected] of [[320,70,1],[70,320,0]]) {
    await p.mouse.move(from,360)
    await p.mouse.down()
    await p.mouse.move(to,360,{steps:5})
    await p.mouse.up()
    await p.waitForFunction(n=>state.opening===n,expected)
  }
  await p.click('#return')
  await p.click('#book')
  const frozen=await p.inputValue('#hour')
  await p.waitForTimeout(220)
  assert.equal(await p.inputValue('#hour'),frozen)
  await p.keyboard.press('Escape')
  await p.waitForFunction(m=>document.querySelector('#hour').value!==m,frozen)
})

test('触屏下可滑窗和拖动时间轴，镜头返回后页面不偏移',async t=>{
  const p=await open(t,390,844,'reduce',true)
  const input=await p.context().newCDPSession(p)
  async function swipe(x,y,dx) {
    const touch=(type,x)=>input.send('Input.dispatchTouchEvent',{
      type,touchPoints:type==='touchEnd'?[]:[{x,y}]
    })
    await touch('touchStart',x)
    for (let i=1;i<=6;i++) await touch('touchMove',x+dx*i/6)
    await touch('touchEnd')
  }
  await p.tap('#window')
  await p.waitForFunction(()=>state.zoom===1)
  await swipe(285,360,-190)
  await p.waitForFunction(()=>state.opening===1)
  await p.tap('#return')
  assert.equal(await p.locator('#room').evaluate(el=>el.scrollLeft),0)
  await p.tap('#play')
  const bar=await p.locator('#hour').boundingBox()
  await swipe(bar.x+bar.width*.72,bar.y+bar.height/2,bar.width*.12)
  assert.ok(Number(await p.inputValue('#hour'))>1420)
  await p.tap('#play')
  await p.waitForFunction(()=>Number(document.querySelector('#hour').value)>1470)
})

test('移动视角、走近窗边、开关声音、添茶和临时记录',async t=>{
  const p=await open(t,1366,768,'no-preference')
  await p.mouse.move(100,180)
  await p.waitForFunction(()=>document.querySelector('#camera').style.transform.includes('translate3d') &&
    document.querySelector('#camera').getBoundingClientRect().left>-15)
  await p.click('#window')
  await p.waitForFunction(()=>document.querySelector('#camera').getBoundingClientRect().width>innerWidth*2)
  await p.keyboard.press('Escape')
  await p.locator('#objects').waitFor()
  await p.click('#sound')
  await p.locator('#sound[aria-pressed="true"]').waitFor()
  await p.click('[data-weather=rain]')
  await p.click('#tea')
  await p.getByText(/添了热茶/).waitFor()
  await p.click('#sound')
  await p.locator('#sound[aria-pressed="false"]').waitFor()
  await p.click('#book')
  await p.fill('textarea','今天去公园走走')
  await p.getByText('合上本子').click()
  await p.click('#book')
  assert.equal(await p.inputValue('textarea'),'今天去公园走走')
  await p.keyboard.press('Escape')
  await p.reload()
  await p.locator('#loading').waitFor({state:'hidden'})
  await p.click('#book')
  assert.equal(await p.inputValue('textarea'),'')
})

test('竖屏和横屏下，四个物件、时段和天气控件都可以点到',async t=>{
  const p=await open(t,390,844)
  for (const [width,height] of [[320,640],[390,844],[820,410],[1024,768],[1920,810],[2560,900]]) {
    await p.setViewportSize({width,height})
    await p.evaluate(()=>new Promise(resolve=>requestAnimationFrame(()=>requestAnimationFrame(resolve))))
    const blocked=await p.evaluate(()=>Array.from(document.querySelectorAll('main button')).filter(b=>!b.closest('[hidden]')).filter(b=>{
      const {left,top,width,height}=b.getBoundingClientRect()
      return !b.contains(document.elementFromPoint(left+width/2,top+height/2))
    }).map(b=>b.id||b.textContent))
    assert.deepEqual(blocked,[],width+' × '+height+' 的交互点被遮挡')
  }
  await p.click('#quiet')
  assert.equal(await p.locator('footer').isVisible(),false)
  await p.mouse.click(250,250)
  assert.equal(await p.locator('footer').isVisible(),true)
})
