import {test,before,after} from 'node:test'
import assert from 'node:assert/strict'
import {chromium} from 'playwright-core'

const baseURL=process.env.RIPPLE_URL||'http://127.0.0.1:8080/'
const model='**/models/yanjiang-07.glb'
let browser
before(async()=>{
  browser=await chromium.launch({channel:process.env.RIPPLE_BROWSER||'chrome',args:['--enable-unsafe-swiftshader']})
})
after(()=>browser?.close())

async function game(t){
  const page=await browser.newPage({baseURL,reducedMotion:'reduce',viewport:{width:1280,height:720}})
  const errors=[]
  page.on('pageerror',e=>errors.push(e.message))
  page.on('console',m=>{
    if(m.type()==='error'&&!m.text().startsWith('Failed to load resource'))errors.push(m.text())
  })
  t.after(async()=>{
    await page.close()
    assert.deepEqual(errors,[])
  })
  page.setDefaultTimeout(20000)
  const button=name=>page.getByRole('button',{name,exact:true})
  const click=name=>button(name).click()
  const hit=id=>page.locator('[data-hit="'+id+'"]')
  const ready=async(state='glb')=>{
    const canvas=page.locator('canvas.viewport[data-ready][data-shelter="'+state+'"]')
    await canvas.waitFor()
    assert.equal(await canvas.evaluate(c=>!c.getContext('webgl2').isContextLost()),true)
  }
  const save=()=>page.evaluate(()=>JSON.parse(localStorage.getItem('ripple:last-bus:1')))
  const goto=async id=>{
    await click('地图')
    await page.locator('[data-place="'+id+'"]').click()
    await page.locator('main[aria-busy=false] .world').waitFor()
  }
  async function start(){
    await page.goto('/')
    await click('走进这座城市')
  }
  async function depart(label){
    await click('发车')
    await click(label)
    await page.locator('[data-phase=film]').waitFor()
    const {depart,boarded,caught,encounter}=(await save()).rolls.at(-1).reel
    return {depart,boarded,caught,encounter}
  }
  async function morning(){
    await click('下一幕');await click('下一幕');await click('回到家中')
    await click('回到早上 07:30')
    await page.locator('canvas.viewport[data-ready]').waitFor()
  }
  return {page,button,click,hit,ready,save,goto,start,depart,morning}
}

test('从前门走到站牌、回座准点发车，回到早晨再读站牌、坐长椅和看路口',async t=>{
  const {page,click,hit,ready,save,goto,start,depart,morning}=await game(t)
  let requests=0
  await page.route(model,route=>{requests++;return route.continue()})
  await page.clock.install()
  await start()
  await ready()
  await hit('wiper').click()
  await hit('see').waitFor()
  await hit('mirror').click()
  assert.match(await page.getByRole('status').innerText(),/周屿/)
  await page.keyboard.press('f')
  // Step the browser clock one game frame at a time, independent of GPU speed.
  await page.clock.pauseAt(await page.evaluate(()=>Date.now()+500))
  const walk=async (frames,key='w')=>{
    await page.keyboard.down(key)
    for(let i=0;i<frames;i++)await page.clock.fastForward(84)
    await page.keyboard.up(key)
  }
  await walk(8)
  await page.mouse.move(700,320)
  await page.mouse.down();await page.mouse.move(343,305);await page.mouse.up()
  await walk(14)
  // Move sideways up to the seat. Its collider should arrest further travel
  // while the timetable stays in view. Check the actual projected hotspot.
  const projected=()=>hit('read').evaluate(el=>parseFloat(el.style.left))
  const from=await projected()
  await walk(7,'d')
  const atBench=await projected()
  assert.ok(from-atBench>15)
  await walk(4,'d')
  assert.ok(Math.abs(atBench-await projected())<.5)
  await page.clock.resume()
  await hit('read').waitFor()
  await page.keyboard.press('e')
  assert.match(await page.getByRole('status').innerText(),/21:40.*江湾地铁站/)
  await click('回驾驶座')
  await hit('wiper').waitFor()
  assert.deepEqual(await depart('按时发车'),{depart:1300,boarded:false,caught:true,encounter:true})
  await morning()
  await ready()
  await goto('street')
  await hit('board').click()
  await hit('board').waitFor({state:'detached'})
  for(const [id,time] of [['bench','07:52'],['crossing','07:55']]){
    await hit(id).click()
    await page.locator('.subtitle .cta').click()
    await page.locator('.where').getByText(time,{exact:false}).waitFor()
    await hit(id).waitFor({state:'detached'})
  }
  assert.deepEqual((await save()).steps,['go-street','board','bench','crossing'])
  assert.match(await page.locator('.where').innerText(),/07:55/)
  await click('去接班')
  await hit('wiper').waitFor()
  await ready()
  assert.equal(requests,1)
})

test('请求失败时保留简易站亭与互动，等到 21:42 改变相遇与转乘',async t=>{
  const {page,click,ready,hit,start,depart,morning,goto}=await game(t)
  await page.route(model,route=>route.fulfill({status:404,body:'missing model'}))
  await start()
  await ready('fallback')
  for(const minute of [41,42]){
    await click('发车');await click('等到 21:'+minute)
    await page.locator('.where').getByText('21:'+minute,{exact:false}).waitFor()
  }
  assert.deepEqual(await depart('现在发车'),{depart:1302,boarded:true,caught:false,encounter:false})
  await morning()
  await ready('fallback')
  await goto('street')
  await hit('board').click()
  await hit('board').waitFor({state:'detached'})
  await hit('bench').waitFor()
})

test('迟到的模型只进入当前街区，在重新接班和切换昼夜时复用',async t=>{
  const {page,click,start,ready,depart,morning,goto,hit}=await game(t)
  let resume,requests=0
  const gate=new Promise(resolve=>{resume=resolve})
  await page.route(model,async route=>{
    requests++
    await gate
    await route.continue()
  })
  await start()
  await ready('loading')
  await depart('按时发车')
  await morning()
  await ready('loading')
  await goto('flower')
  await click('附近物件');await click('帮忙收花架')
  await page.locator('.subtitle .cta').click()
  await page.locator('.where').getByText('20:57',{exact:false}).waitFor()
  await goto('street')
  resume()
  await ready()
  await hit('bench').waitFor()
  await click('去接班')
  await hit('wiper').waitFor()
  await ready()
  assert.equal(requests,1)
})
