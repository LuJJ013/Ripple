<script setup lang="ts">
import {computed,onUnmounted,ref,watch} from 'vue'
import {ChartNoAxesColumn} from '@lucide/vue'
import {api,chosen,message,request,type Moment,type Path} from './path'
import {prefix,type Alternative} from './branches'
import type {Origin} from './archive'

type Range={min:number;median:number;max:number}
type Totals={stages:number;hours:number;rests:number;setbacks:number;costs:number;meetings:number}
type LifeSummary={spare:Range;family:Range;highStress:Range;balance:Range|null;phases:Record<string,number>}
type Sample=Totals & {life:{phase:string;spare:number;highStress:number;balance:number|null}|null}
type Summary=Record<keyof Totals,Range> & {distribution:Record<number,number>;life:LifeSummary|null}
type Difference={more:number;same:number;fewer:number}
const ranked=(s:LifeSummary)=>Object.entries(s.phases).sort((a,b)=>b[1]-a[1])
const format=(n:number)=>n.toLocaleString('zh-CN')
const resources=[['spare','空闲小时'],['family','陪伴小时'],['highStress','高压月份'],['balance','期末余额（元）']] as const
type Report={at:number;end:number;count:number;original:Summary;alternative:Summary
  difference:Difference;availableTime:Difference|null
  trial:Summary|null;examples:{seed:number;original:Sample;alternative:Sample;trial:Sample|null}[]}

const props=defineProps<{path:Path;point:Moment;answer:string;origin:Origin;busy:boolean;space:number}>()
const emit=defineEmits<{open:[alternative:Alternative,pair:boolean]}>()
const report=ref<Report>()
const difference=computed(()=>report.value?.availableTime ?? report.value?.difference)
const sides=computed(()=>report.value ? [report.value.original.life,report.value.alternative.life].filter((s):s is LifeSummary=>!!s) : [])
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
function trial(seed:number,all=false){
  emit('open',{point:props.point,answer:props.answer,mode:'trial',seed},all)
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
    <p v-if="point.month===2 && path.directions && path.life && !path.life.trial" class="hint">
      还没想好要不要换？这里也会推演第三条路，先试两个月，再转向「{{alternative}}」。
    </p>
    <button class="primary" v-if="!report" :disabled="busy||loading" @click="calculate">
      <ChartNoAxesColumn/>{{loading?'正在推演…':'对照 128 组际遇'}}
    </button>
    <p v-if="error" class="error" role="alert">{{error}}</p>
    <div v-if="report" class="report">
      <div class="legend"><b>原选 · {{chosen(point)}}</b><b>改选 · {{alternative}}</b></div>
      <div v-if="difference" class="spread findings" role="status">
        <span>改选后{{report.availableTime?'留下的空闲时间':'完成的阶段'}}</span>
        <span>较少 <strong>{{difference.fewer}}</strong> 组</span>
        <span>相同 <strong>{{difference.same}}</strong> 组</span>
        <span>较多 <strong>{{difference.more}}</strong> 组</span>
      </div>
      <section v-if="sides.length" class="resources">
        <h3>到了第 {{report.end}} 个月，各自走到了哪一步？</h3>
        <div class="stage-grid">
          <article v-for="(side,i) in sides" :key="i">
            <small>{{i?'改选':'原选'}} · 最常见的进度</small>
            <b>{{ranked(side)[0][0]}}</b>
            <div class="meter"><i :style="{width:ranked(side)[0][1]/report.count*100+'%'}"></i></div>
            <small>{{ranked(side)[0][1]}} / {{report.count}} 组</small>
            <details v-if="ranked(side).length>1">
              <summary>其他进度</summary>
              <small v-for="[phase,count] in ranked(side).slice(1)" :key="phase">{{phase}} · {{count}} 组</small>
            </details>
          </article>
        </div>
        <small>从分岔月起统计，显示中位数与最小至最大值。压力达到 60 计作高压月。余额按已填金额逐月结算。</small>
        <div class="values"><span>生活变化</span><b>原选</b><b>改选</b></div>
        <template v-for="[key,label] in resources" :key="key">
          <div v-if="sides[0][key] && (key!=='family'||path.life?.family)" class="values resource">
            <span>{{label}}</span>
            <span v-for="(s,i) in sides" :key="i">{{format(s[key]!.median)}}
              <small>{{format(s[key]!.min)}} 至 {{format(s[key]!.max)}}</small>
            </span>
          </div>
        </template>
      </section>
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
      <section class="trial" v-if="report.trial?.life">
        <span class="eyebrow">第三条路 · 先试两个月</span>
        <h3>先走「{{chosen(point)}}」，第 4 个月转向「{{alternative}}」</h3>
        <p>把第 2、3 个月留给原选。换方向时，已花的时间和钱不会退回，压力也会跟着你。此后由人物继续选择。</p>
        <small>三条路遇到同一批外部变化。下面是 128 组模拟各自的中位数。</small>
        <div class="triple"><span>从第 2 月起</span><b>原选</b><b>改选</b><b>先试再换</b></div>
        <div class="triple"><span>投入小时</span>
          <span v-for="(s,i) in [report.original,report.alternative,report.trial]" :key="i">{{format(s.hours.median)}}</span>
        </div>
        <template v-for="[key,label] in resources" :key="key">
          <div v-if="report.trial.life[key] && key!=='family'" class="triple">
            <span>{{label}}</span>
            <span v-for="(s,i) in [report.original,report.alternative,report.trial]" :key="i">{{format(s.life![key]!.median)}}</span>
          </div>
        </template>
        <p>先试再换后，最常见的进度是「{{ranked(report.trial.life)[0][0]}}」，共 {{ranked(report.trial.life)[0][1]}} 组。</p>
        <small>下方每个样本都能打开第三条路。保留三条路会同时存下这组际遇的原选、改选与先试再换，方便逐月对照。</small>
      </section>
      <h3>走进其中一次模拟</h3>
      <small>按两边{{report.availableTime?'空闲时间':'完成阶段数'}}的差距，抽取中间和两端的例子，合并相同的汇总。打开后会新增时间线，原档不变。</small>
      <div v-for="(s,i) in report.examples" class="example" :key="s.seed">
        <b>样本 {{i+1}}</b>
        <div>
          <span v-for="(t,j) in (s.trial?[s.original,s.alternative,s.trial]:[s.original,s.alternative])" :key="j">
            {{['原选','改选','先试再换'][j]}} · {{t.life?.phase ?? t.stages+' 阶段'}} · {{t.hours}} 小时 · {{t.rests}} 个月停顿
          </span>
        </div>
        <div>
          <button :disabled="busy||space<1" @click="open(s.seed,false)">只换际遇</button>
          <button v-if="s.trial" class="trial-action" :disabled="busy||space<1" @click="trial(s.seed)">打开第三条路</button>
          <button v-if="s.trial" class="trial-action" :disabled="busy||space<3" @click="trial(s.seed,true)">保留这组三条路</button>
          <button class="link" :disabled="busy||space<2" @click="open(s.seed,true)">打开这组对照 →</button>
        </div>
      </div>
      <small v-if="report.trial && space<3">同时保留三条路需要 3 个空位。</small>
      <p v-if="space<2" class="note">剩余 {{space}} 个位置，打开一组对照需要两个位置。可到「平行时间线」整理。</p>
    </div>
  </article>
</template>

<style scoped>
.outlook{margin-top:22px;overflow-wrap:anywhere}
.resources{margin-bottom:24px}
.resources article{background:#131c35;padding:16px;border-radius:14px}
.resources .stage-grid{margin:12px 0}
.resources b,.resources small{display:block}
.resources article b{margin-top:5px;font-size:16px}
.meter{background:var(--line);height:6px;margin:12px 0;border-radius:6px;overflow:hidden}
.meter i{display:block;height:100%;background:var(--gold)}
article:nth-child(2) .meter i{background:#99d5cf}
.resource{font-variant-numeric:tabular-nums}
.outlook>p{max-width:780px}.outlook .hint{color:#d4b7ff}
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
.example>div:last-child{display:flex;gap:14px;flex-wrap:wrap}
.trial{background:linear-gradient(115deg,#1f2745,#27223f);padding:clamp(12px,3vw,26px);border-radius:16px;margin:22px 0}
.trial p{font-size:15px}
.triple{display:grid;grid-template-columns:1.25fr 1fr 1fr 1fr;gap:4px;padding:10px 0;border-bottom:1px solid var(--line);font-size:14px;text-align:center}
.triple:first-of-type{margin-top:14px}
.triple span:first-child{text-align:left}
.triple b:nth-child(2){color:var(--gold)}
.triple b:nth-child(3),.example span:nth-child(2){color:#99d5cf}
.triple :last-child,.trial-action,.example span:nth-child(3){color:#d4b7ff}
@media(max-width:430px){.triple,.triple b{font-size:12px}}
@media(max-width:600px){.values{gap:3px}.values small{font-size:12px}.outlook .spread{font-size:13px}.findings span:first-child{width:100%}}
</style>
