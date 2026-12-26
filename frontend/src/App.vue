<script setup lang="ts">
import { computed, nextTick, onMounted, ref } from 'vue'
import MarkdownIt from 'markdown-it'
import { ArrowRight, ArrowUp, BookOpen, Check, CodeXml, Copy, Eye, EyeOff, LockKeyhole, LogOut, Menu, MessageSquare, PenLine, Plus, Trash2, UserRound, X } from '@lucide/vue'

type Message = {role:'user'|'assistant'; content:string}
type Conversation = {id:string; title:string; updatedAt:string}
const md = new MarkdownIt({html:false, breaks:true}).disable('image')
const token = ref(sessionStorage.getItem('token') || '')
const user = ref(''), name = ref(''), password = ref(''), register = ref(false), visible = ref(false)
const busy = ref(false), error = ref(''), drawer = ref(false), pending = ref('')
const history = ref<Conversation[]>([]), messages = ref<Message[]>([]), active = ref('')
const input = ref(''), feed = ref<HTMLElement>(), editor = ref<HTMLTextAreaElement>()
const remove = ref<Conversation>(), dialog = ref<HTMLDialogElement>(), copied = ref(-1)
const title = computed(() => history.value.find(c=>c.id===active.value)?.title || '新对话')
const suggestions = [
  {icon:BookOpen,title:'学习新知识',text:'用生活中的例子解释一下什么是递归，再给我一道练习题。'},
  {icon:CodeXml,title:'写一段代码',text:'用 Java 写一个简单的待办清单，解释一下每个方法的作用。'},
  {icon:PenLine,title:'整理思路',text:'帮我整理一份项目复盘提纲，先问我三个关键问题。'}
]
function logout(){
  sessionStorage.removeItem('token')
  token.value = user.value = active.value = input.value = password.value = error.value = ''
  messages.value = []; history.value = []; drawer.value = register.value = visible.value = false
}
async function api<T>(url:string, body?:object, method=body?'POST':'GET'):Promise<T>{
  const res = await fetch(url,{method, headers:{'Content-Type':'application/json',Authorization:'Bearer '+token.value},
    body: body ? JSON.stringify(body) : undefined})
  if(res.status===401 && token.value) logout()
  const data = await res.json()
  if(!res.ok) throw new Error(data.message || '请求失败，请重试')
  return data.data
}
async function run(fn:()=>Promise<void>){
  if(busy.value) return
  busy.value = true; error.value = ''
  try{ await fn() }catch(e){ error.value = e instanceof TypeError ? '连接失败，请检查本地服务。' : (e as Error).message }
  finally{ busy.value=false; pending.value=''; await nextTick(); if(user.value) editor.value?.focus() }
}
const base='/chat/conversations'
async function refresh(){ history.value=await api<Conversation[]>(base) }
async function load(){
  user.value=await api<string>('/user/current')
  await refresh()
}
onMounted(()=>{ if(token.value) run(load) })
function login(){
  run(async()=>{
    const data={username:name.value.trim(),password:password.value}
    if(register.value) await api('/user/register',data)
    token.value=await api<string>('/user/login',data)
    sessionStorage.setItem('token',token.value)
    password.value=''; register.value=false
    await load()
  })
}
async function bottom(){
  await nextTick()
  if(feed.value) feed.value.scrollTop=feed.value.scrollHeight
}
function select(id=''){
  run(async()=>{
    const rows=id ? await api<Message[]>(base+'/'+id) : []
    active.value=id; messages.value=rows; drawer.value=false; input.value=''; copied.value=-1
    await bottom()
  })
}
function send(){
  const text=input.value.trim()
  if(!text) return
  run(async()=>{
    pending.value=text; input.value=''; await bottom()
    let result
    try{result=await api<{id:string;reply:string}>(base+(active.value?'/'+active.value:''),{message:text})}
    catch(e){if(user.value) input.value=text; throw e}
    active.value=result.id; pending.value=''
    messages.value.push({role:'user',content:text},{role:'assistant',content:result.reply})
    await bottom(); await refresh()
  })
}
function keydown(e:KeyboardEvent){
  if(e.key==='Enter' && !e.shiftKey && !e.isComposing){ e.preventDefault(); send() }
}
function confirmDelete(){
  const id=remove.value?.id
  dialog.value?.close()
  if(!id) return
  run(async()=>{
    await api(base+'/'+id,undefined,'DELETE')
    history.value=history.value.filter(c=>c.id!==id)
    if(active.value===id){ active.value=''; messages.value=[]; input.value='' }
  })
}
async function copy(m:Message,i:number){
  try{await navigator.clipboard.writeText(m.content); copied.value=i; setTimeout(()=>copied.value=-1,1600)}
  catch{error.value='复制失败，请手动选择文字复制。'}
}
</script>

<template>
  <main v-if="!user" class="auth">
    <section class="art">
      <div class="brand"><img src="/island.svg" alt="">屿言</div>
      <h1>从一个问题，<br>到一片新天地。</h1>
    </section>
    <section class="entry">
      <form @submit.prevent="login">
        <div class="brand"><img src="/island.svg" alt="">屿言</div>
        <h2>{{register?'创建账号':'欢迎回来'}}</h2>
        <p>{{register?'注册后即可开始第一次对话':'登录屿言，继续你的对话'}}</p>
        <label for="username">用户名</label>
        <div class="field"><UserRound/><input id="username" v-model="name" autocomplete="username" maxlength="50" placeholder="请输入用户名" required></div>
        <label for="password">密码</label>
        <div class="field"><LockKeyhole/><input id="password" v-model="password" :type="visible?'text':'password'" :autocomplete="register?'new-password':'current-password'" placeholder="请输入密码" required>
          <button type="button" :aria-label="visible?'隐藏密码':'显示密码'" @click="visible=!visible"><EyeOff v-if="visible"/><Eye v-else/></button>
        </div>
        <div class="error" role="alert" v-if="error">{{error}}</div>
        <button class="primary submit" :disabled="busy">{{busy?'请稍候…':register?'注册并登录':'登录'}}<ArrowRight/></button>
        <div class="switch">{{register?'已有账号？':'还没有账号？'}}<button type="button" :disabled="busy" @click="register=!register; error=''; visible=false">{{register?'返回登录':'立即注册'}}</button></div>
      </form>
    </section>
  </main>
  <main v-else class="workspace">
    <button class="shade" v-if="drawer" aria-label="关闭侧栏" @click="drawer=false"></button>
    <aside :class="{open:drawer}">
      <div class="brand"><img src="/island.svg" alt="">屿言<button class="mobile" @click="drawer=false" aria-label="关闭"><X/></button></div>
      <button class="primary create" @click="select()" :disabled="busy"><Plus/>新对话</button>
      <h3>历史对话</h3>
      <nav>
        <p v-if="!history.length">还没有聊天记录</p>
        <div class="row" :class="{selected:c.id===active}" v-for="c in history" :key="c.id">
          <button :disabled="busy" :title="c.title" @click="select(c.id)"><MessageSquare/><span>{{c.title}}</span></button>
          <button :disabled="busy" aria-label="删除对话" @click="remove=c;dialog?.showModal()"><Trash2/></button>
        </div>
      </nav>
      <footer><b>{{user.slice(0,1).toUpperCase()}}</b><span>{{user}}</span><button aria-label="退出登录" title="退出登录" :disabled="busy" @click="logout"><LogOut/></button></footer>
    </aside>
    <section class="chat">
      <header><button class="mobile" @click="drawer=true" aria-label="打开菜单"><Menu/></button><span>{{title}}</span><small>DeepSeek</small></header>
      <div class="feed" ref="feed">
        <section class="welcome" v-if="!messages.length && !pending">
          <img src="/island.svg" alt="">
          <h2>你好，{{user}}</h2>
          <p>今天想聊点什么？</p>
          <div class="topics">
            <button v-for="s in suggestions" :key="s.title" @click="input=s.text;editor?.focus()"><component :is="s.icon"/>{{s.title}}</button>
          </div>
        </section>
        <section v-else class="turns">
          <article v-for="(m,i) in messages" :class="m.role" :key="i">
            <template v-if="m.role==='assistant'">
              <strong><img src="/island.svg" alt="">屿言</strong>
              <div class="reply" v-html="md.render(m.content)"></div>
              <button @click="copy(m,i)" aria-label="复制回答"><Check v-if="copied===i"/><Copy v-else/>{{copied===i?'已复制':'复制'}}</button>
            </template>
            <template v-else>{{m.content}}</template>
          </article>
          <template v-if="pending"><article class="user">{{pending}}</article><strong class="thinking"><img src="/island.svg" alt="">正在思考…</strong></template>
        </section>
      </div>
      <section class="bottom">
        <div role="alert" class="error" v-if="error">{{error}}</div>
        <div class="composer">
          <textarea ref="editor" rows="2" v-model="input" aria-label="消息" placeholder="给屿言发消息…" maxlength="8000" :disabled="busy" @keydown="keydown"></textarea>
          <div><span>Enter 发送 · Shift + Enter 换行</span><button class="primary" :disabled="busy||!input.trim()" aria-label="发送" @click="send"><ArrowUp/></button></div>
        </div>
        <small>内容由 AI 生成，请核实重要信息</small>
      </section>
    </section>
    <dialog ref="dialog"><h2>删除这段对话？</h2><p>「{{remove?.title}}」的全部消息将被永久删除。</p><div><button @click="dialog?.close()">取消</button><button class="danger" @click="confirmDelete">确认删除</button></div></dialog>
  </main>
</template>
