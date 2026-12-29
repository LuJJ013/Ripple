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

async function open(t,width,height,reducedMotion='reduce') {
  const page=await browser.newPage({viewport:{width,height},reducedMotion})
  const errors=[]
  page.setDefaultTimeout(6000)
  page.on('pageerror',e=>errors.push(e.message))
  page.on('request',r=>{if(!r.url().startsWith('file:')) errors.push(r.url())})
  t.after(async()=>{await page.close();assert.deepEqual(errors,[])})
  await page.goto(room)
  await page.locator('#loading').waitFor({state:'hidden'})
  return page
}

test('分开调节时间、台灯和天气，支持暂停与回到深夜',async t=>{
  const p=await open(t,1280,760)
  const picture=async()=>{
    // Sample an area away from the controls and the object's hotspot.
    await p.evaluate(()=>new Promise(resolve=>requestAnimationFrame(()=>requestAnimationFrame(()=>requestAnimationFrame(resolve)))))
    return p.screenshot({clip:{x:395,y:320,width:210,height:210}})
  }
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
  assert.equal(await p.innerText('#clock'),'00:00')
  await p.locator('#hour').press('End')
  await p.click('#play')
  await p.waitForFunction(()=>Number(document.querySelector('#hour').value)<10)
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
    const blocked=await p.evaluate(()=>Array.from(document.querySelectorAll('main button:not([hidden])')).filter(b=>{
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
