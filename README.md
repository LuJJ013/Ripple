# WhatIf · 如果，换一条路呢？

一款从当下出发的 2D 文字人生模拟网页游戏。你可以带着还没完成的计划、在意的人和悬而未决的问题进入故事。这里没有标准答案，也没有人生总分。

![WhatIf 序章的桌面网页截图](docs/prologue.png)

## 序章 · 此刻

这是第一个可运行版本。打开网页，写下几句近况，或者点「试试示例」。

> 我刚退休，想重新学会小时候喜欢的钢琴。

点击「整理我的起点」，检查年龄、现状、在意的事和心里的问号。没提到的部分可以留白，也可以完全手动填写。保存后会得到一页带日期的个人档案，随时可以回来修改或删除。

## 观察模式 · 1 到 10 年

保存起点后可以选择 1 到 10 年，不选默认 5 年。时长与年龄、职业无关。点击「开始推演」，时间立即前进一个月，随后每隔 5 秒前进一个月。你也可以单步前进、暂停或展开过去的经历。切到后台或刷新后默认暂停。可以直接推进到每个推演年度的最后一个月。到期自动停下，还能延长到 10 年，已走过的月份不会被改写。

旧版起点会自动补上随机种子和起始月份。旧版已开始的推演保留 1 年设置。修改已开始推演的人物字段会要求确认重置。当前只保存一条时间线，尚未实现自由干预、平行世界与跨时间线对话。

新推演优先读取「在意的事」，为空时才看「心里的问号」。目前有开源项目、钢琴练习、学习、工作转换及通用场景。没有明确目标时使用通用场景。年龄可以不填，身份和年龄不会自动决定剧情或时长。

规则会识别少量明确的偏好，例如「喜欢自己摸索」「喜欢和人讨论」。人物的精力、进度、收到过的回复和最近的延误会影响下一步行动。事件文案仍来自本地模板，长时间推演会重复。规则仅用于虚构体验，没有使用社会统计数据。

## 在本机运行

准备 JDK 17 和 Node.js 22.12 或更高版本。首次启动需要联网下载依赖。无需数据库、注册或模型密钥。

```powershell
git clone https://github.com/LuJJ013/WhatIf.git
cd WhatIf
.\start.cmd
```

Windows 上也可直接双击 start.cmd。启动器会构建 Vue 页面，启动 Spring Boot 并打开 [本机页面](http://127.0.0.1:8080/)。保持终端开启，按 Ctrl+C 停止。设置 WHATIF_OPEN_BROWSER=false 可以关闭自动打开浏览器。

macOS / Linux 在项目根目录执行以下命令。

```sh
npm --prefix frontend ci
npm --prefix frontend run build
sh mvnw spring-boot:run
```

## 隐私与 AI

- 默认使用本机 Java 规则拆分中文自述。规则可能分错，请在保存前核对。
- 只有勾选「用 AI 整理」再提交时，后端才将自述发给 DeepSeek。可用 DEEPSEEK_API_KEY 环境变量配置，Windows 启动器也支持仓库上一级的 DSAPI.txt。请勿提交密钥。
- 每个浏览器站点只保留一份档案，包含原始自述、确认后的字段和推演进度。清除站点数据会删除档案。共享电脑上建议用化名，体验后删除档案。
- 后端默认只监听 127.0.0.1。可选 AI 接口没有账号鉴权或额度限制，请勿直接暴露在公网。

## 代码入口

- [起点整理](src/main/java/com/jjlu/whatif/OriginController.java) 接收 POST /api/origin，支持本地规则和可选的 DeepSeek JSON 提取。
- [序章页面](frontend/src/App.vue) 使用 Vue 3 与 TypeScript 管理自述、编辑和档案三个状态。
- [推演核心](src/main/java/com/jjlu/whatif/simulation/Simulation.java) 使用纯 Java 处理每月状态变化，[场景文本](src/main/java/com/jjlu/whatif/simulation/Track.java) 单独维护。
- [时间线组件](frontend/src/Timeline.vue) 负责播放、暂停和历史回看，[档案模块](frontend/src/archive.ts) 处理本地存储与版本检查。
- [推演接口与存档约定](docs/simulation.md) 介绍如何重现某个月份、扩展场景和验证规则。
- [自动化测试](src/test/java/com/jjlu/whatif/OriginTests.java) 可通过 `.\mvnw.cmd test` 运行，无需模型密钥。
