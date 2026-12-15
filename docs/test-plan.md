# 测试计划与结果

## 构建验证

- [x] Forge 1.20.1 + ForgeGradle 6.0.54：`:forge:compileJava`、`:forge:build` 通过，生成已重混淆 jar。
- [x] Fabric 1.20.1 + Fabric Loom 1.7.4：`:fabric:compileJava`、`:fabric:build` 通过，生成 remap jar。
- [x] Forge 开发服务器 47.3.0 启动成功，FML 完成注册；RCON 可执行 `/neuro` 命令树。
- [x] Fabric 开发服务器启动成功，日志列出 `neurodiversity 1.0.0`。
- [x] 最终 jar 不包含测试用的调试事件处理器（`ForgeClientTreeDebug` 已删除）。
- [x] **生产环境 Forge 47.3.0 独立服务器**加载最终 `dist/...-forge.jar` 成功；RCON 中 `/neuro` 命令树完整可用。
- [x] **生产环境 Fabric 0.15.11 + Fabric API 0.92.2 独立服务器**加载最终 `dist/...-fabric.jar` 成功；日志列出 `neurodiversity 1.0.0`，RCON 中 `/neuro` 命令树完整可用。
- [x] 检查 NeoForge 1.20.1-47.1.106 universal 中保留的 `IForgeMenuType`、`ForgeRegistries`、`DeferredRegister`、`PlayerInteractEvent` 等类；与 Forge 47.x 兼容入口一致。

## 实机验证（Forge 47.3.0 专用服务器 + Forge 开发客户端，Xvfb 无头显示）

使用本地专用服务器、离线名称 `Dev` 和自动连接客户端完成以下验收：

1. [x] 新玩家第一次进入时自动弹出诊断选择界面（三选一）。
2. [x] 选择 ADHD 后，系统正确随机分配表现型（本次为多动/冲动型），聊天显示诊断和核心症状。
3. [x] 首次选择发放 3 个绿宝石和《神经多样性生活指南》。
4. [x] 在挂牌“精神科医师·林医生”的村民处，用 1 个绿宝石购买 ADHD 量表。
5. [x] 手持量表右键，显示 ADHD 表现型、受评者和量表说明。
6. [x] 医师菜单第一次只提供白色处方；开具白色处方（托莫西汀）。
7. [x] 药师菜单读取处方并发放 7 片托莫西汀（NBT `nd_cycle_day=0`）。
8. [x] 服用后聊天显示“本疗程第 1 天”，并出现托莫西汀的嗜睡、恶心副作用。
9. [x] 用 `/time add 168000` 推进到第 7 天，医师菜单的红色处方从灰色锁定变为可选。
10. [x] 开具红色处方（专注达），药师发药；每日只能服 1 次。
11. [x] 服专注达后把时间调到 12000，出现“昏昏欲睡……”标题与“必须睡觉”提示，并施加减速/挖掘疲劳。
12. [x] 在诊所床上睡觉后，聊天出现“专注达带来的傍晚困倦消散了”，困倦状态被清除。
13. [x] 用 `/neuro reset` 后重新选择 ASD：聊天显示 A 组三项社交沟通缺陷说明，以及随机抽中的恰好两项 B 组特征（本次为“坚持同一性：计划改变”和“高度受限的兴趣：作物与园艺”）。
14. [x] ASD 专用角色使用量表时仅显示 ASD 信息，不显示 ADHD。
15. [x] `/neuro status`、`/neuro clinic`、`/neuro guide`、`/neuro reset` 等命令树在客户端和服务端均可用。

## 1.0.1 节奏调整验证

- [x] 将注意力/多动/刻板行为的被动触发间隔统一缩短约 28%，并缩短首次等待时间。
- [x] 药物副作用概率、7 天疗程、复诊间隔和社交机制未改动。
- [x] `:forge:compileJava`、`:fabric:compileJava` 与 `buildAll` 通过，产出版本号为 1.0.1 的三个发行 jar。
- [ ] 1.0.1 未重新跑完整实机流程；本次变更只涉及计时器系数与构建版本号。

## 1.0.2 节奏设置验证

- [x] 新增 `SymptomPace`（slow/normal/fast），默认 normal 与 1.0.1 频率一致。
- [x] 节奏按玩家写入 SavedData，重登后保留。
- [x] `/neuro pace`、`/neuro pace <slow|normal|fast>` 与档案菜单时钟图标共用同一设置。
- [x] 切换节奏会重新安排被动症状计时；药物规则不变。
- [x] 构建验证：`buildAll` 通过，产出 1.0.2 三个加载器 jar。
- [x] Forge 1.0.2 开发服务器启动成功，RCON `help neuro` 输出 `/neuro [pace] [<pace>]`。
- [ ] 尚未在客户端实机点击时钟图标或执行 `/neuro pace`（需要玩家在线）；设置逻辑与持久化代码已通过编译。

## 1.0.3 悬停说明验证

- [x] `NeuroScreen.render` 显式调用 `renderTooltip`；1.20.1 的 `AbstractContainerScreen` 本身不会自动调用，这与原版容器界面做法一致。
- [x] 选择界面的 ADHD/ASD/共病卡片加入多行病症说明。
- [x] 底部提示与说明物品更新为“悬停查看病症”。
- [x] 构建通过，产出 1.0.3 三个加载器 jar。
- [x] 客户端实机验证：选择界面悬停 ADHD 卡片时显示物品名、核心表现、随机三种表现型及游戏内影响；ASD/共病卡片使用同一条 tooltip 渲染路径。

## 1.0.4 走神视角验证

- [x] 走神改为 60 tick（3 秒）的缓慢强制视角漂移，每步 8–12 tick，单步偏转不超过约 ±5° 偏航 / ±3° 俯仰。
- [x] 使用原版 `ClientboundPlayerLookAtPacket`，不新增自定义网络通道。
- [x] 暂停症状模拟、上床睡觉或重生时终止当前漂移。
- [x] 客户端实机观察：触发后 1 秒内视角偏转约 6.5°，随后继续小步漂移，3 秒后停止；没有快速甩头。
- [x] 构建验证：`buildAll` 通过，产出 1.0.4 三个加载器 jar。

## 1.0.5 白日梦磨砂视觉验证

- [x] 走神期间附加低透明度磨砂/雾化层，顶部和底部稍重；3 秒后随 daydream 效果结束。
- [x] 采用 GUI 叠层而非全屏后处理，避免 1.20.1 菜单 blur 着色器在游玩画面中导致黑屏。
- [x] 客户端截图验证：走神时画面出现轻微雾化增亮，地形与 HUD 仍可辨认，结束后恢复正常。
- [x] Forge 47.3.0 与 Fabric Loader 0.15.11 开发专服均启动成功（`Done`），服务端可正常注册隐藏 daydream 效果。
- [x] `buildAll` 通过，产出 1.0.5 三个加载器 jar。

## 1.0.6 多动前冲验证

- [x] “冲出去”事件保留速度/跳跃增益，并沿当前水平朝向施加短暂前冲。
- [x] Forge 客户端实测：正常触发后角色向前移动；受击状态或饥饿值 <3 时 `canRushForward` 为 false，前冲位移为 0。
- [x] 事件不再发送动作栏文字，速度/跳跃效果图标隐藏，无额外音效。
- [x] 临时测试代码已移除；`buildAll` 通过，产出 1.0.6 三个加载器 jar。

## 尚未实机覆盖的项目

- [ ] NeoForge 47.x 专服实机：本地网络无法连接 NeoForge 官方 Maven，未能完成独立安装；发布物为 Forge 重混淆 jar 的 NeoForge 命名副本，所调用 API 已做静态兼容性核对。建议在目标整合包中做一次加载器回放。
- [ ] Fabric 客户端实机 GUI：服务端启动和 remap 构建已通过；通用逻辑、菜单与物品注册在 Forge 实机中已验证。
- [ ] 真多人（两个玩家）打招呼和社交负荷：代码已实现 Forge `EntityInteract` / Fabric `UseEntityCallback` 路径，但本次只有单个测试客户端。
- [ ] 极端边界：死亡重生、维度切换、连续 7 天以上跨周治疗、满背包取药。

## 静态检查

- [x] 资源路径与物品注册名一致（5 个物品模型/材质）。
- [x] `pack.mcmeta`、`mods.toml`、`fabric.mod.json` 存在且版本字段正确。
- [x] 无自定义网络包、无 Mixin、无客户端类被服务端入口引用。
- [x] 玩家数据使用主世界 SavedData，避免加载器专属 Capability。
