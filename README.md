# 涟漪 Ripple · 第一章《最后一班车》

星期一 21:39，07 路末班车就要发车。后座的周屿赶着去坐末班地铁，林小满抱着花跑向站台。你可以准点关门，也可以再等一会儿。午夜过后，相册跟着你回到同一天的早晨。

这是一个可在本机运行的第一人称时间循环游戏。街区、驾驶室、后视镜和沿江路站亭用 Three.js 实时绘制。发车后的片段和相册使用静帧。第一章仍在开发中。

## 走进沿江路

安装 JDK 17 和 Node.js 22.12 或更新版本。Windows 双击 `start.cmd`，或在仓库根目录运行下面的命令。

```powershell
.\start.cmd
```

首次构建需要下载 npm 和 Maven 依赖。浏览器打开 [本机游戏](http://127.0.0.1:8080/)，在启动窗口按 Ctrl+C 停止。游戏运行无需模型密钥或数据库。存档保存在当前浏览器，同一个地址和端口才能读到同一份记录。

1. 拨雨刮，看后视镜。离座后向前走出车门，左转沿人行道走近亮灯的站牌。
2. 回到驾驶座，选择按时发车或稍等。看过相纸，回到星期一早上。
3. 从地图去沿江路，坐一会儿或看看斑马线。走进附近的店铺，试着改变今晚的相遇。

| 操作 | 输入 |
| --- | --- |
| 环顾、步行 | 拖动画面或方向键，WASD 或左下角摇杆 |
| 互动、离座或回座 | 点击圆点或 E，驾驶室内按 F |
| 地图、复位、帮助 | 白天按 M，按 R 回到初始视角，按 H 看帮助 |

建议在支持 WebGL 2 的浏览器中体验。站亭模型加载失败时仍可使用简易站亭。没有 WebGL 2 时保留静帧、地图和附近物件。

## 开发与验证

- Vue 3、TypeScript 和 Three.js 位于 [frontend/src](frontend/src)。沿江路模型见 [yanjiang-07.glb](frontend/public/models/yanjiang-07.glb)。网页自己计算灯光与路面积水反射。
- Spring Boot 接收 `POST /api/chapter/last-bus`，根据动作序列重演一天。人物日程和结局见 [Java 源码](src/main/java/com/jjlu/ripple)。
- [开发交接](docs/chapter-1-handoff.md)列有剧情路径、操作和模型接入细节。

```powershell
node frontend/prepare.mjs --force
.\mvnw.cmd test
npm.cmd --prefix tests/browser ci
npm.cmd --prefix tests/browser test
```

浏览器测试需要本机安装 Chrome 并启动游戏，使用独立的浏览器环境。可用 `RIPPLE_URL` 指定其他本机端口。用 `node scripts/package.mjs` 在独立目录打包，解压后只需要 Java。
