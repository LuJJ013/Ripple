<script setup lang="ts">
import {computed,ref} from 'vue'
import type {LifeConfig} from './path'

defineProps<{config:LifeConfig}>()
const emit=defineEmits<{apply:[monthlyExpense:number]}>()
// 国家统计局住户调查，年人均可支配收入、消费支出（元）。只在本机折算。
const sources=[
  {year:2025,url:'https://www.stats.gov.cn/sj/zxfb/202601/t20260119_1962321.html',
    values:[[43377,29476],[56502,35869],[24456,20259]]},
  {year:2024,url:'https://www.stats.gov.cn/sj/zxfb/202501/t20250117_1958325.html',
    values:[[41314,28227],[54188,34557],[23119,19280]]}
]
const areas=['全国','城镇','农村']
const year=ref(0),area=ref(0)
const source=computed(()=>sources[year.value])
const annual=computed(()=>source.value.values[area.value])
const expense=computed(()=>Math.round(annual.value[1]/12))
</script>

<template>
  <details class="benchmarks">
    <summary>不确定每月开销？参考居民收支数据</summary>
    <div class="filters">
      <select v-model="year" aria-label="参考年份">
        <option v-for="(s,i) in sources" :key="s.year" :value="i">{{s.year}} 年</option>
      </select>
      <select v-model="area" aria-label="参考范围">
        <option v-for="(label,i) in areas" :key="i" :value="i">{{label}}</option>
      </select>
      <a :href="source.url" target="_blank" rel="noreferrer">国家统计局原文 ↗</a>
    </div>
    <p>人均每月消费约 <b>{{expense.toLocaleString('zh-CN')}} 元</b>，人均可支配收入约 {{Math.round(annual[0]/12).toLocaleString('zh-CN')}} 元。</p>
    <small>年度人均数除以 12 后四舍五入。当地物价和你的日常开支可能相差很大。只有点击下方按钮才会填入开支，收入始终由你填写。</small>
    <p v-if="config.expenses!=null">当前每月开支{{config.expenses===expense?'与参考值相同':'比参考值'+(config.expenses>expense?'高':'低')+Math.abs(config.expenses-expense)+' 元'}}。</p>
    <button type="button" :disabled="config.expenses===expense" @click="emit('apply',expense)">
      {{config.expenses==null?'用作每月开支':'更新每月开支'}} · {{expense}} 元
    </button>
  </details>
</template>

<style scoped>
.benchmarks{border-left:2px solid var(--gold);padding:4px 14px;margin:12px 0;font-size:14px;line-height:1.65}
summary{cursor:pointer}
.filters{display:flex;flex-wrap:wrap;align-items:center;gap:14px;margin-top:14px}
.benchmarks a,.benchmarks b{color:var(--gold)}
.benchmarks button{margin-top:10px}
.benchmarks select{width:auto}
</style>
