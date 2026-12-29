<script setup lang="ts">
import {ref} from 'vue'
import {Download,FolderOpen} from '@lucide/vue'
import type {Save} from './archive'
import {message,type Moment} from './path'
import {download} from './reflection'
import {journal,maxBytes,replaceCurrent,snapshots,title,verify,type Snapshot} from './vault'

const props=defineProps<{save?:Save;events?:Moment[];disabled?:boolean;compact?:boolean}>()
const emit=defineEmits<{pause:[]}>()
const list=ref<Snapshot[]>([])
const error=ref('')
const checking=ref(false)
const file=ref<HTMLInputElement>()
function refresh(){
  try{list.value=snapshots()}
  catch{error.value='无法读取浏览器存储。'}
}
function toggle(e:Event){
  if((e.currentTarget as HTMLDetailsElement).open){emit('pause');refresh()}
}
function startNew(){
  if(!props.save || !confirm('把当前起点和所有时间线保留在这台浏览器，再开始一个新起点？')) return
  try{replaceCurrent(props.save);location.reload()}
  catch(e){error.value=message(e)}
}
async function load(source:File|Snapshot){
  const before=props.save
  checking.value=true
  error.value=''
  try{
    if(source instanceof File && source.size>maxBytes) throw new Error('文件超过 1 MB，请选择 WhatIf 导出的 JSON 文件。')
    const raw=source instanceof File?await source.text():localStorage.getItem(source.id)
    if(!raw) throw new Error('档案不存在或是空文件。')
    const next=await verify(raw)
    if(!confirm('恢复「'+title(next)+'」？'+(before?'当前进度将作为副本保留在此浏览器。':''))) return
    replaceCurrent(before,next)
    location.reload()
  }catch(e){error.value=message(e)}
  finally{checking.value=false;if(file.value) file.value.value=''}
}
function upload(){
  const f=file.value?.files?.[0]
  if(f) load(f)
}
function remove(row:Snapshot){
  if(!confirm('确定永久删除这份副本「'+row.title+'」？当前起点不受影响。')) return
  try{localStorage.removeItem(row.id);refresh()}
  catch(e){error.value=message(e)}
}
function backup(row?:Snapshot){
  try{
    const raw=row?localStorage.getItem(row.id):JSON.stringify(props.save)
    if(!raw) throw new Error('副本不存在。')
    download('WhatIf-'+Date.now()+'.json',raw,'application/json')
  }catch(e){error.value=message(e)}
}
</script>
<template>
  <details class="vault" @toggle="toggle">
    <summary><template v-if="compact"><FolderOpen/>我的档案</template><template v-else>我的档案 · 新开、备份与恢复</template></summary>
    <fieldset :disabled="disabled || checking">
      <p>副本只存在当前浏览器。换设备或清除浏览记录前，请先下载 JSON。文件包含原始自述和所有分支，请妥善保存。</p>
      <div class="buttons">
        <button v-if="save" @click="startNew"><FolderOpen/>保留并新开</button>
        <button v-if="save" @click="backup()"><Download/>备份为 JSON</button>
        <button @click="file?.click()">导入档案</button>
        <button v-if="save && events?.length" @click="download('WhatIf-推演手记.txt',journal(save,events))">下载当前推演手记</button>
      </div>
      <input ref="file" type="file" accept=".json,application/json" aria-label="选择档案文件" hidden @change="upload">
      <p v-if="events?.length">手记含目标、经历和时间分配，省略收支试算。JSON 包含填写的金额和自述，可用来恢复进度。</p>
      <article v-for="row in list" :key="row.id">
        <strong>{{row.title}}</strong>
        <p>保留于 {{row.when}}</p>
        <div class="buttons">
          <button @click="load(row)">恢复副本</button>
          <button @click="backup(row)">下载副本</button>
          <button @click="remove(row)">删除副本</button>
        </div>
      </article>
      <p v-if="checking" role="status">正在本机核对进度与全部分支…</p>
      <p v-if="error" role="alert" class="error">{{error}}</p>
    </fieldset>
  </details>
</template>
<style scoped>
.vault{margin-top:18px;font-size:14px;max-width:780px;color:var(--muted);overflow-wrap:anywhere}
.vault summary{cursor:pointer}
.vault fieldset{border:1px solid var(--line);border-radius:12px;margin:10px 0 0;padding:12px 18px;min-width:0}
.vault input[hidden]{display:none}
.vault .buttons{display:flex;gap:6px 18px;flex-wrap:wrap;color:var(--gold)}
.vault article{margin-top:12px;border-top:1px solid var(--line);padding-top:14px}
.vault p{margin:8px 0}
</style>
