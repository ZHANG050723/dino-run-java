# 恐龙跑酷 · Dino Run（Java 版）

仿 Chrome 浏览器「断网小恐龙」的桌面小游戏，**纯 Java Swing 实现**：不依赖任何第三方库，也没有一张图片素材——恐龙、仙人掌、小鸟、云朵、地面纹理全部由代码用矩形绘制，所以源码可以随便拷、随便改。

> **关于仓库版本**：GitHub 仓库里没有 `jre` 文件夹（约 100MB 的运行时二进制，不适合进仓库）。克隆后请先安装 JDK 17+（或把一份 JRE 放进 `jre` 目录），再双击 `run.bat`；装了 JDK 后也可以直接 `java -jar build\dino-runner.jar`。
> 如果不想装 Java，本地那份带 `jre` 的完整包运行体验是零配置的。

## 游戏截图

| 待机 | 奔跑 |
| --- | --- |
| ![待机](screenshots/screenshot-1-ready.png) | ![奔跑](screenshots/screenshot-2-run.png) |

| 跳过仙人掌 | 撞车结算 |
| --- | --- |
| ![跳跃](screenshots/screenshot-3-jump.png) | ![结算](screenshots/screenshot-4-over.png) |

---

## 一、怎么运行

**方式 1（推荐，零配置）**：双击 `run.bat`。
本地发行包里已经带了一份免安装的 JRE（`jre` 文件夹），电脑上不用装 Java 也能直接玩。

**方式 2（命令行）**：

```
java -jar build\dino-runner.jar
```

> 项目编译时用的 JDK 17，但产物是 Java 8 字节码，**JDK/JRE 8 及以上都能跑**。
> 如果你本机已经装了 JDK，可以删掉 `jre` 文件夹省空间。

---

## 二、操作

| 按键 | 作用 |
| --- | --- |
| 空格 / ↑ / W / 鼠标左键 | 起跳（按住跳得更高，轻点是小跳，和网页版手感一致） |
| ↓ / S | 下蹲（钻过低空飞鸟） |
| P | 暂停 / 继续 |
| R | 重新开始 |

---

## 三、玩法规则

* **三种障碍**：矮仙人掌（1~3 个连成一排，跨过去就行）、高仙人掌（1~2 个）、飞鸟（低空那只必须下蹲才能过，高空那只纯装饰）。
* **难度递增**：奔跑速度从 5.4 像素/帧一路涨到 13.0，障碍间距也会同步拉大，保证始终有反应时间。
* **计分**：分数 = 跑过的距离 / 10；最高分自动写入用户目录下的 `.dino-run-highscore`，下次开游戏还在。
* **判定宽容**：碰撞盒比图形小一圈，擦边不算撞，避免“明明没碰到却死了”的挫败感。
* **撞上就 Game Over**，按空格立刻重开，最高分保留。

---

## 四、文件结构

```
DinoRunner/
├─ src/                    源码（5 个类，无 package，直接 javac 就能编）
│   ├─ Main.java           程序入口：创建 960×320 窗口
│   ├─ GamePanel.java      状态机、固定步长主循环、障碍生成、碰撞、HUD、最高分存档
│   ├─ Dino.java           小恐龙：跳跃/重力/下蹲物理 + 像素风造型
│   ├─ Obstacle.java       障碍物：矮仙人掌 / 高仙人掌 / 飞鸟
│   └─ Cloud.java          背景云（视差滚动）
├─ build/
│   ├─ classes/            编译产物（.class）
│   └─ dino-runner.jar     可执行 jar（Main-Class: Main）
├─ jre/                    免安装 JRE 17（仅本地发行包附带，仓库里没有；装了 JDK 可删）
├─ run.bat                 一键启动
├─ build.bat               一键重新编译（需要 JDK）
├─ screenshots/
│   ├─ screenshot-1-ready.png  待机画面
│   ├─ screenshot-2-run.png    奔跑画面
│   ├─ screenshot-3-jump.png   跳过仙人掌
│   └─ screenshot-4-over.png   Game Over 结算
└─ README.md
```

---

## 五、代码要点（想改代码的话看这里）

1. **固定步长主循环**：`GamePanel.actionPerformed` 用 `System.nanoTime()` 累加时间，每满 1/60 秒跑一次逻辑（`updateRunning`）。这样帧率波动时游戏速度不变，不会出现“电脑快慢导致难度不一样”。
2. **状态机**：`READY / RUNNING / OVER / PAUSED` 四个状态，所有输入先判断当前状态再处理，逻辑清晰不会打架。
3. **物理**：`Dino` 里 `GRAVITY = 0.68`、`JUMP_V = -11.2`，跳跃最高约 90 像素、滞空约 0.55 秒；空中按下蹲会加速下落（重力 ×1.8）。
4. **障碍生成**：按“还要跑多少像素”触发（`nextSpawn`），间隔随速度动态计算，而不是按固定时间，所以高速时不会变得越来越拥挤。
5. **全部矢量绘制**：`Dino.draw` / `Obstacle.draw` 用 `fillRect` 拼出像素造型，改颜色只动 `Color BODY` 一行就能换皮肤。

### 想调难度 / 改手感

| 想改什么 | 改哪里 |
| --- | --- |
| 初始速度、最高速度 | `GamePanel.START_SPEED`、`MAX_SPEED` |
| 障碍疏密 | `GamePanel.spawnObstacle()` 里的 `minGap`、`maxGap` |
| 各类障碍出现概率 | `spawnObstacle()` 里的 `rnd.nextInt(10)` 分支 |
| 跳多高、跳多久 | `Dino.GRAVITY`、`Dino.JUMP_V` |
| 窗口大小 / 地面高低 | `GamePanel.W`、`H`、`GROUND_Y` |
| 配色 | `GamePanel.BG / FG / LIGHT`、`Dino.BODY` |

---

## 六、自己重新编译

双击 `build.bat`（需要 JDK 8+，JRE 里没有 javac），或者手动执行：

```
javac -encoding UTF-8 -d build\classes src\*.java
jar cfe build\dino-runner.jar Main -C build\classes .
```

**注意**：源码里有中文注释和中文界面文字，编译时一定要带 `-encoding UTF-8`，否则 Windows 默认 ANSI 编码会报错。

---

## 七、常见问题

* **双击 run.bat 一闪而过**：说明找不到 Java，脚本会打印提示。装了 JDK 后重开，或者把 JRE 放回 `jre` 目录。
* **jar 双击没反应**：`.jar` 默认关联可能坏了；直接用 `run.bat` 或命令行启动，别依赖双击 jar。
* **窗口文字变成方块**：极少数系统缺等宽字体，把 `GamePanel.drawHud()` 里的 `"Monospaced"` 改成 `"Microsoft YaHei"` 即可。
* **没有声音**：本作刻意没做音效（避免任何外部音频文件依赖），需要的话可以在 `Dino.jump()` 里加 `Toolkit.getDefaultToolkit().beep()`。
