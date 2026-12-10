# 饥荒联机版 · 烹饪锅手册（Android）

参考 Web 版（`/home/luyan/projects/ai/DontStarve`，纯静态页面）移植的 Android App：81 道菜谱图鉴 + 食材反查工具，
离线可用，含补齐推演与出锅概率。

## 功能

| 板块 | 说明 |
|---|---|
| 图鉴 | 搜索（菜名 / 食材 / 标签 / 判定式引用，120ms 防抖、多词 AND）、6 种排序、类型 chips（带计数）、收藏筛选、沃利开关 |
| 详情 | 数值 / 徽章 / 食用效果 / 档案 / 示例配方 / 判定条件清单 + 原始 Lua 判定式、「把示例放进锅里」 |
| 反查 | 2×2 锅格、标签实时汇总（不可食用 / 怪物肉标红）、出锅判定（随机概率条、被压下候选、沃利提示）、补齐推演（点一下补锅）、食材选择器（标签筛选 + 中文排序） |
| 收藏 | DataStore Preferences 持久化 |

判定逻辑与游戏 `cooking.lua` 对齐：同一份 Lua 判定式既求值又翻译成中文条件清单；
同优先级多解按权重随机（概率条），湿糊糊是优先级 -10 的兜底。

## 技术栈

- Kotlin 2.2 + Jetpack Compose + Material3（单 module，minSdk 24）
- kotlinx-serialization 解析打包数据；kotlinx-coroutines Flow 做状态编排与防抖
- DataStore Preferences 存收藏；自写 `BitmapLoader`（LruCache）读 `assets/img`
- 手写 `AppContainer` 构造注入（不引 Hilt / Koin）；两页签用 `rememberSaveable`（不引 navigation-compose）
- 测试：JUnit4 + kotlinx-coroutines-test + Kover（domain 层覆盖率）

## 构建与测试

```bash
./gradlew testDebugUnitTest        # JVM 单测（领域引擎 / ViewModel，读真实打包数据）
./gradlew connectedDebugAndroidTest  # UI 冒烟（需真机或模拟器）
./gradlew assembleRelease          # R8 收缩构建
```

## 项目结构

```
app/src/main/java/com/luyan/dontstarve/
├── data/            # assets JSON → domain 映射、DataStore 收藏仓库
├── domain/          # 纯 Kotlin：判定式解析/求值/翻译、Crockpot 引擎、补齐推演、筛选排序
├── di/              # AppContainer
└── ui/              # Compose：catalog / detail / solver / components / theme
app/src/main/assets/
├── dst_data.json    # 81 道菜 + 91 种食材（由 tools/export_data.mjs 生成，入库）
└── img/             # 物品图标 {id}.png
tools/export_data.mjs
```

## 数据再生成

数据与图片从 Web 仓一次性导出，**产物入库，构建不依赖脚本**（配置缓存安全、离线可构建）：

```bash
node tools/export_data.mjs /home/luyan/projects/ai/DontStarve
./gradlew testDebugUnitTest   # DataIntegrityTest / ImageAssetsTest 校验产物
```

脚本会把 `data.js` 的 `window.DST_DATA = {...}` 转成 `dst_data.json`，并拷贝 `assets/img/*.png`，
同时断言「81 道菜、91 种食材、字段与示例合法、图标齐全」。

## 测试

- `domain` 层对照 Web 仓 `tests/`（node:test 47 例）逐条移植：引擎回归、判定式解析/翻译、
  补齐推演、格式化、数据完整性、图片完整性
- `SolverViewModelTest` / `CatalogViewModelTest`：槽位交互、防抖、过期推演窗口、筛选排序
- `AppSmokeTest`（androidTest）：图鉴 → 详情 → 反查跨页联动、收藏真持久化

## 与 Web 版的已知差异

- 类型 / 标签 chips 再点一次可取消（Web 只能点「全部」重置）
- 详情用 `ModalBottomSheet`（语义等价于 Web 抽屉）
- 补齐推演在后台线程执行并做 150ms 防抖；Web 是同步阻塞计算
