<script setup lang="ts">
import {ref} from 'vue'
import SceneArt from './SceneArt.vue'
defineEmits<{explore:[]}>()
const step=ref(0)
const picked=ref('')
const choices=[
  ['继续上班','68','月薪 35,000 元，工作稳定'],
  ['辞职合伙','18','出资 50 万，占一半股份']
]
function choose(i:number){
  picked.value=choices[i][0]
  step.value=2
}
</script>
<template>
  <div class="prologue" :class="{choosing:step===1}" aria-live="polite">
    <template v-if="step===0">
      <div class="mine-line">怎么让一个聪明人，把同一个错误犯上几十次？</div>
      <div class="bot-line">你是聪明人吗？</div>
      <div class="mine-line">就当是吧。</div>
      <div class="bot-line">想不想亲自试一次？</div>
      <div class="suggestions"><button type="button" @click="step=1">好，试试看 <span>↗</span></button>
        <button type="button" @click="$emit('explore')">聊聊我的选择</button></div>
    </template>
    <template v-else-if="step===1">
      <div class="fork-title"><b>30 岁</b><h1>发小拉我创业，去不去？</h1>
        <div class="age-track"><span>25 岁</span><strong>30 岁</strong><span>32 岁</span><span>35 岁</span></div>
      </div>
      <p>工作五年，全部积蓄 68 万。</p>
      <div class="fork-cards">
        <button v-for="(o,i) in choices" :key="o[0]" @click="choose(i)">
          <SceneArt :warm="i===1"/><i>{{i?'B':'A'}}</i>
          <strong>{{o[0]}}</strong><div>留在手里 <b>{{o[1]}}</b> 万元</div><small>{{o[2]}}</small>
        </button>
      </div>
    </template>
    <template v-else>
      <div class="mine-line">我选{{picked}}。</div>
      <div class="bot-line">{{picked==='继续上班'?'你留下了 68 万。如果发小的公司做成了，你会怎么看今天的决定？':'你还剩 18 万。如果半年没有收入，你准备怎么安排生活？'}}</div>
      <div class="mine-line">我想问问老周，之前他都选对了。</div>
      <div v-if="step===2" class="typing-note">老周正在输入<span>…</span></div>
      <div class="bot-line">{{step===2?'在他回复之前，先想一想。为什么听他的？':step===3?'他知道你的全部顾虑吗？先告诉他，你最想保住什么。':'要是选错了，你愿意承担哪一种后果？先把能接受的损失写下来。'}}</div>
      <div class="suggestions" v-if="step===2">
        <button @click="step=3">他看得比我准</button><button @click="step=4">我怕自己选错</button>
      </div>
      <div v-else class="suggestions"><button @click="step=1">换个回答试试</button><button @click="$emit('explore')">换成我的问题</button></div>
    </template>
    <button v-if="step" class="back-story" @click="step=0">← 回到开场</button>
  </div>
</template>