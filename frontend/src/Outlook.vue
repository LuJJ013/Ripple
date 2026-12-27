<script setup lang="ts">
import {computed,onUnmounted,ref,watch} from 'vue'
import {ChartNoAxesColumn} from '@lucide/vue'
import {api,chosen,message,request,type Moment,type Path} from './path'
import {prefix,type Alternative} from './branches'
import type {Origin} from './archive'

type Range={min:number;median:number;max:number}
type Totals={stages:number;hours:number;rests:number;setbacks:number;costs:number;meetings:number}
type Summary=Record<keyof Totals,Range> & {distribution:Record<number,number>}
type Report={at:number;end:number;count:number;original:Summary;alternative:Summary
  difference:{more:number;same:number;fewer:number}
  examples:{seed:number;original:Totals;alternative:Totals}[]}

const props=defineProps<{path:Path;point:Moment;answer:string;origin:Origin;busy:boolean;space:number}>()
const emit=defineEmits<{open:[alternative:Alternative,pair:boolean]}>()
const report=ref<Report>()
const loading=ref(false)
const error=ref('')
const stages=computed(()=>{
  const s=report.value
  return s ? [...new Set([...Object.keys(s.original.distribution),...Object.keys(s.alternative.distribution)])].map(Number).sort((a,b)=>a-b) : []
})
const keys=[['stages','完成阶段'],['hours','投入小时'],['rests','停顿月份'],['setbacks','受阻次数'],
  ['costs','模拟开支'],['meetings','协作次数']] as const
const alternative=computed(()=>props.point.decision?.options.find(o=>o.id===props.answer)?.label)
let controller:AbortController|undefined
function reset(){
  controller?.abort()
  report.value=undefined
  loading.value=false
  error.value=''
}
watch(()=>[props.point.month,props.answer],reset)
onUnmounted(reset)

async function calculate(){
  reset()
  controller=new AbortController()
  const signal=controller.signal
  loading.value=true
  try{
    const at=props.point.month
    const base=request(props.origin,prefix(props.path,at),at,true)
    const result=await api<Report>('outlook',{base,alternative:props.answer},signal)
    if(!signal.aborted) report.value=result
  }catch(e){
    if(!signal.aborted) error.value=message(e)
  }finally{if(!signal.aborted) loading.value=false}
}
function open(seed:number,pair:boolean){
  emit('open',{point:props.point,answer:props.point.selected!,mode:'sample',seed},pair)
}
</script>

<template>
  <article class="sheet outlook">
    <span class="eyebrow">同一个决定，也有不同的未来</span>
    <h2>换一组际遇，结果会变吗？</h2>
    <p>固定前 {{point.month-1}} 个月。从第 {{point.month}} 个月的决定开始，分别统计到第 {{path.years}} 年末。两边从下一月起遇到同一组外部变化，沿用当时的每周时间，后续由人物自动决定。</p>
    <small>128 组是本机按游戏规则抽取的模拟样本，不代表现实概率。相同起点与月份可重复验证。不同方向的阶段内容和难度可能不同，数量不能衡量哪条路更好。</small>
    <button class="primary" v-if="!report" :disabled="busy||loading" @click="calculate">
      <ChartNoAxesColumn/>{{loading?'正在推演…':'对照 128 组际遇'}}
    </button>
    <p v-if="error" class="error" role="alert">{{error}}</p>
    <div v-if="report" class="report">
      <div class="legend"><b>原选 · {{chosen(point)}}</b><b>改选 · {{alternative}}</b></div>
      <div class="spread findings" role="status">
        <span>改选后完成的阶段</span>
        <span>较少 <strong>{{report.difference.fewer}}</strong> 组</span>
        <span>相同 <strong>{{report.difference.same}}</strong> 组</span>
        <span>较多 <strong>{{report.difference.more}}</strong> 组</span>
      </div>
      <div class="stage-grid">
        <div>
          <h3>分别完成了几个阶段？</h3>
          <div v-for="n in stages" class="bars" :key="n">
            <span>{{n}} 个</span>
            <div>
              <div class="bar" v-for="(s,i) in [report.original,report.alternative]" :key="i">
                <span :style="{width:100*(s.distribution[n]??0)/report.count+'%'}"></span>
                <small>{{i?'改选':'原选'}} {{s.distribution[n]??0}} 组</small>
              </div>
            </div>
          </div>
        </div>
        <div>
          <h3>两边各自付出了什么？</h3>
          <small>中位数 · 括号内为模拟中出现的最小值和最大值</small>
          <div class="values"><span></span><b>原选</b><b>改选</b></div>
          <div v-for="[k,title] in keys" class="values" :key="k">
            <span>{{title}}</span>
            <span v-for="(s,i) in [report.original,report.alternative]" :key="i">
              {{s[k].median}}<small>（{{s[k].min}}–{{s[k].max}}）</small>
            </span>
          </div>
        </div>
      </div>
      <h3>走进其中一次模拟</h3>
      <small>按两边完成阶段数的差距，抽取中间和两端的例子，合并相同的汇总。打开后会新增时间线，原档不变。</small>
      <div v-for="(s,i) in report.examples" class="example" :key="s.seed">
        <b>样本 {{i+1}}</b>
        <div>
          <span v-for="(t,j) in [s.original,s.alternative]" :key="j">{{j?'改选':'原选'}} · {{t.stages}} 阶段 · {{t.hours}} 小时 · {{t.rests}} 个月停顿</span>
        </div>
        <div>
          <button :disabled="busy||space<1" @click="open(s.seed,false)">只换际遇</button>
          <button class="link" :disabled="busy||space<2" @click="open(s.seed,true)">打开这组对照 →</button>
        </div>
      </div>
      <p v-if="space<2" class="note">剩余 {{space}} 个位置，打开一组对照需要两个位置。可到「平行时间线」整理。</p>
    </div>
  </article>
</template>

<style scoped>
.outlook{margin-top:22px}
.outlook>p{max-width:780px}
.outlook .primary{margin-top:22px}
.legend,.example,.bar,.bars,.values{display:flex;gap:12px;align-items:center}
.legend,.findings{margin:20px 0;flex-wrap:wrap}
.legend{gap:10px 24px}
b{font-size:14px;font-weight:500}
.legend b:first-child,.values b:first-of-type,.example span:first-child{color:var(--gold)}
.legend b:last-child,.values b:last-of-type,.example span:last-child{color:#99d5cf}
.findings{background:#131c35;border-radius:12px;padding:14px}
.findings strong{font-size:22px}
.bars{margin:12px 0;font-size:14px}
.bars>div{flex:1}
.bar{display:grid;grid-template-columns:1fr 83px}
.bar span{height:8px;background:var(--gold);border-radius:0 6px 6px 0}
.bar+.bar span{background:#99d5cf}
.values,.example{padding:10px 0;border-top:1px solid var(--line);font-size:14px}
.values{display:grid;grid-template-columns:1fr 1fr 1fr;text-align:center}
.values>span:first-child{text-align:left}
.example{margin-top:12px;justify-content:space-between;flex-wrap:wrap}
.example span{display:block}
.example>div:last-child{display:flex;gap:14px}
@media(max-width:600px){.values{gap:3px}.values small{font-size:12px}.outlook .spread{font-size:13px}.findings span:first-child{width:100%}}
</style>
