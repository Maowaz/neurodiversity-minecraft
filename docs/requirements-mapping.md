# 需求映射 / 实现说明

本文件把题目要求逐项映射到代码，方便验收和后续调整。

## 1. 初始选择与随机化

- 选择界面：`common/.../menu/NeuroMenu.java` 的 `SELECT` 模式，在玩家第一次加入时由 `NeuroEngine.onJoin` 延迟 30 tick 打开。
- 三种道路：ADHD / ASD / 共病，对应 `Diagnosis`。
- ADHD 表现型：`AdhdType.roll(RandomSource)` 使用 `values()[random.nextInt(3)]`，严格 1/3。
- ASD：`AsdProfile.random(RandomSource)`：
  - 将四类 B 特征随机打乱；
  - 取前两类（随机两项）；
  - 每类随机选 1..子项数 个小项；
  - 若抽到特殊兴趣，再随机选择兴趣主题。
- 持久化：`NeuroSavedData` 存于主世界 SavedData，`PlayerProfile` 以 NBT 保存；不依赖 Capability。

## 2. ADHD 核心症状

共享 `NeuroEngine`：

- 注意力缺陷型/混合型：
  - 定时走神与快捷栏切换；
  - 工具额外磨损、攻击被取消（粗心错误）；
  - 物品错位或掉落（丢失必需品）；
  - 对附魔台、铁砧、讲台、工作台等“持续脑力投入”交互的概率性回避；
  - 与村民交易时概率性失败/自动关闭交易。
- 多动冲动型/混合型：
  - 周期性的跳跃、切换手持物、挥动；
  - 冲动行为与“抢话”提示；“冲出去”附带一次沿视线的无提示前冲（受击或饥饿值 <3 时跳过前冲，仅保留速度/跳跃增益）；
  - 打开容器过久会强制关闭（等待困难）；
  - 短暂速度/跳跃增益表现“被马达驱动”。
- 药物会降低症状事件频率（`PlayerProfile.medicationSymptomFactor`）。

## 3. ASD A 组社交—沟通缺陷

- 与村民：`NeuroEngine.onEntityInteract`
  - 初始对话失败 30%；
  - 社交负荷累积；
  - 连续失败触发社交锁定；
  - 高负荷触发过载（失明、反胃、减速）；
  - 成功时也有非语言/仿说的动作栏提示。
- 多人游戏：
  - 右键玩家尝试打招呼（Fabric UseEntityCallback / Forge EntityInteract）；
  - 陌生人靠近、聊天都会提高社交负荷；
  - 失败次数累积会触发挥之不去的耗竭。
- 医师/药师互动不受社交失败锁定影响，以确保治疗流程可达。

## 4. ASD B 组随机两项

`AsdSubfeature` 完整实现四类：

1. 刻板动作或言语：`MOTOR_STIMMING`、`ARRANGING`、`ECHOLALIA`；
2. 坚持同一性：`ROUTINE_RIGIDITY`、`OBJECT_PLACEMENT`、`PLAN_CHANGE`；
3. 高度受限的兴趣：`SPECIAL_INTEREST` + 随机 `SpecialInterest`；
4. 感觉异常：`SOUND_SENSITIVITY`、`TEXTURE_SENSITIVITY`、`PAIN_INSENSITIVITY`。

所有小项都能在引擎中找到对应事件或提示；其中排列物品会实际交换快捷栏物品，特殊兴趣会实际给予心流增益，感官过载会实际应用药水效果。

## 5. 医师/药师/量表

- 村民由 `ClinicBuilder` 在世界出生点附近生成；带自定义名、角色标签，不可伤害、不会消失。
- 量表：`DiagnosisScaleItem.use`，右键显示：
  - ADHD：表现型；
  - ASD：仅 ASD；
  - 共病：两者。
- 购买量表：`ClinicalService.purchaseScale`，消耗 1 绿宝石。
- 处方：`ClinicalService.prescribe`：
  - 必须有 ADHD 诊断且已使用量表；
  - 第一次只允许白色；
  - 第一次开方满 7 天后 `redUnlocked` 才允许红色；
  - 每 7 个游戏日复诊；
  - 未取药的处方会阻止新开方，但可补发丢失的处方。
- 取药：`ClinicalService.dispense`，消耗处方并给予 7 个对应药片（NBT 记录处方周期）。
- 药片：`MedicationManager.takePill`：
  - 每天最多一次；
  - 疗程按游戏日追踪 7 天；
  - 托莫西汀/专注达使用不同的副作用池；
  - 前 3 天 100% 副作用事件，后 4 天 20%；
  - 专注达傍晚困倦由 `concertaDrowsy` 状态持续施加，只有玩家睡觉时清除。

## 6. 构建

- Forge：ForgeGradle 6，官方 Mojang mappings，生成重混淆 jar。
- Fabric：Fabric Loom 1.7.4，官方 Mojang mappings，`remapJar`。
- NeoForge：1.20.1 的 NeoForge 47.x 与 Forge 入口兼容；发布文件为 Forge 重混淆构建的副本并重命名。
- 共享源代码通过 `sourceSets.main.java.srcDir '../common/src/main/java'` 注入两个加载器工程。

## 7. 未覆盖 / 取舍

- 没有自定义生物、结构 NBT、音效或材质动画；诊所是代码生成的小建筑。
- 社交和感官系统以“节奏/概率/状态效果”表现，没有尝试复刻任何特定临床量表。
- 没有为每个症状提供单独配置项；难度参数直接写在代码中。
