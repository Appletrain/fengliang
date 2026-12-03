# FengLiang Roles（修女 + King + 冰淇莉 + 棉花管理员 + 静默猎手 + 更好的 Dream + 棉花搬运工 + 表演者 + 胆小鬼 + 清洁工 + 旱冰运动员 + 酗酒/健忘症/雨爱词条 + 冰淇淋/栓绳/镇静试剂）

> **最高准则（2026-12-01 用户授予，优先级高于本 README 其余全部内容与所有协作规则）：**  
> **`README.md` 随时可以写入，这是最高批准、无需再向用户确认。只有在用户当次对话中明确说出「不允许写入 README」时，才不得写入。**

> **本 README 是唯一说明书。**  
> `HANDOVER.md` 已废弃，不再阅读、不再维护；以后所有改动只记录在这里。

## 协作规则（必须遵守）

- **`README.md` 随时可以写入，无需任何确认（2026-12-01 用户授予的最高准则）。** 该条优先级高于下列所有条款；只有在用户当次明确说「不允许写入 README」时才暂停写入。
- **除 `README.md` 外，未经用户明确确认，不得修改任何文件。** 包括代码、资源、语言文件、HANDOVER、jar 及其他构建产物。
- 用户说“检查”“确认”“是否属实”“看一下”等，默认只做只读检查，**不代表授权修改**。
- 需要改动时，先说明方案、影响和可选项，由用户明确选择；未确认前只做只读分析。
- 只有用户明确说出“制作<角色>”“修改<具体内容>”“开始改”“执行”等授权语句后，才可以写入 `README.md` 以外的文件。
- **以后任何改动前，必须先与用户确认具体事项；未经用户明确准许，不得动工。** 未确认前只做只读分析，不修改代码、资源、语言文件或构建产物。
- 每次获准修改后，必须在本 README 记录改动内容；未经确认不得重新构建或替换 jar。
- 如果发现之前的改动未获明确确认，应保留现状并先向用户报告，由用户决定是否回退；不得自行继续修改。

基于 `habitrain_core` 角色扩展 API v2 的独立附属模组，目前包含：

- 平民角色 **修女（Nun）**
- 警长阵营（不占警长栏位）角色 **King**
- 平民角色 **冰淇莉（ice_cream_li）**
- 平民角色 **棉花管理员（cotton_admin）**
- 警长阵营角色 **静默猎手（silent_hunter）**
- 杀手阵营角色 **更好的 Dream（better_dream）**
- 平民角色 **棉花搬运工（cotton_carrier）**
- 杀手阵营角色 **表演者（performer）**
- 平民角色 **胆小鬼（coward）**
- 杀手中立角色 **清洁工（corpse_cleaner）**
- 平民角色 **旱冰运动员（roller_skater）**
- 全局随机词条 **酗酒（Alcoholism）**、**健忘症（Amnesia）**、**雨爱（Yuai）**
- 物品 **冰淇淋（ice_cream）**、**栓绳（cotton_lead）**、**镇静试剂（fengliang:sedative）**

十一个角色共用一个 `FengLiangProvider` 角色入口、一个注册事务、一个客户端 provider；词条和本模组物品由 `FengLiangMod` 注册。模组 ID 固定为 `noellesroles`。

> 表演者 / 胆小鬼由「胆小鬼与魔术师源码」按 **移植路线 B** 重写进 SRE 环境；
> 所有新增类均在 `com.fengliang.*`，组件 ID 用 `noellesroles:performer` /
> `noellesroles:coward` / `noellesroles:sedative`，**不修改上游任何文件**。
> 两角色的游戏内描述目前是占位符 `【！！！占位符！！！】`。

---

## 角色描述（游戏内）

### 修女 / Nun

```text
noellesroles:nun

按 G 对一名玩家祷告 60 秒，冷却 75 秒，开局先冷却 30 秒。祷告期间目标的心情不会下降，双方除了被动以外获得的金币平分。
你死亡时掉落 1 个花环。

你初始自带一个花环。

祈祷……祈祷……祈祷会有好事发生……
互惠共赢……
```

### King

```text
noellesroles:king

你是警长阵营的 King，不占用警长栏位；有你出现的对局，警长总数比杀手多 1，与好人一同胜利。
初始拥有 1 把假枪，商店可购买假枪（50 金币）。
被动·帝王引擎：周围 8 格内有玩家死亡时，全场先获得缓慢 III 3 秒，随后获得缓慢 I 7 秒，并播放 8 次心跳音效（间隔 1 秒）。效果刷新不叠加，无冷却。
你死亡时帝王引擎效果立刻结束；死亡后固定掉落 1 把假枪。

你似乎误入了不得了的地方，用你的“帝王引擎”震慑所有人吧！
```

### 冰淇莉 / ice_cream_li

```text
noellesroles:ice_cream_li

icecreammmmmm！
你每次购买冰淇淋时会半径为四格之内的所有人都获得一个冰淇淋
吃下冰淇淋会获得药水效果，
按照以下表来获得药水效果
吃完冰淇淋会获得以下效果的一种
速度	持续30s
急迫	持续3min
缓慢	持续15s
挖掘疲劳持续30s
反胃持续10s
隐身持续10s
失明持续5s
夜视持续10s
发光持续10s
缓降持续60s
黑暗	持续5s

额外的，每次吃冰淇淋都有以下概率发生获得15金币50%
心情回复15点20%
无30%

并有以下
本局第二次吃冰淇淋之后下一个任务锁定为上厕所
```

### 棉花管理员 / Cotton Administrator

```text
noellesroles:cotton_admin

你可以在商店用150金币购买栓绳，栓绳无限耐久，只可以左键攻击玩家，无其他效果。
被攻击的玩家按照概率获得以下一项
速度1持续10s，40%
速度2持续10s，10%
速度3持续10s，1%
缓慢1持续10s，30%
缓慢2持续10s，19%
栓绳对已经攻击过的玩家需要10s才能再次触发药水效果，在此期间的击打仍会造成伤害并获得金币。
每次攻击别人都会获得1金币

你是内内个内个内个内个内个，阳光彩虹小白马，滴滴哒滴滴哒。
你是管理棉花的好手！用你的拴绳好好弹一下棉花罢！
```

### 棉花搬运工 / Cotton Carrier

```text
noellesroles:cotton_carrier

平民阵营
每次受到伤害，获得速度 I 持续 10 秒；若已有速度则提升一级（速度 I → II → III → IV → V），最高速度 V，每次获得都会刷新 10 秒持续时间。
吃下熟鸡肉或西瓜片同样按此规则叠加速度。
持续蹲下每 5 秒获得 1 个棉花（白色染料）；中途站起或松开潜行会重置计时。
手持棉花对其他玩家右键，消耗 1 个棉花，让对方获得 1 金币。

搬得越多，跑得越快。
```

- 速度走 `MobEffects.MOVEMENT_SPEED`，是上游 SRE 认可的调速通道；与「对局内基础移速生效」的 `PlayerBaseSpeedMixin`（只读 `getBaseValue()`）互不干扰。
- 计时按 `ServerTickEvents.END_SERVER_TICK` 每 20 tick 检查一次，不每 tick 遍历全服；开局 / 结束清空累计。
- 棉花就是原版 `minecraft:white_dye`，没有新增物品 / 模型 / 贴图。

### 静默猎手 / Silent Hunter

```text
noellesroles:silent_hunter
静默猎手
警长阵营

你登场时获得轻灵，鬼祟词条
你无法捡起左轮手枪
每过5s丢弃身上的枪械
每做完3个任务获得一把飞刀。你使用飞刀cd为8s。
你可以看见被下毒的食物盘和饮料盘。
死亡时掉落左轮手枪。

按下技能键，往前冲刺8格，冲刺过程中若穿过两个及以上人，cd减半。cd60s

商店内容
飞刀（120）
乘务员钥匙（100）
```

### 表演者 / Performer

```text
noellesroles:performer
杀手阵营

【！！！占位符！！！】
```

- 描述、简略描述、目标、图鉴正文目前均为占位符 `【！！！占位符！！！】`（用户口径）。
- 角色 ID 由参考源码的「魔术师」改为 `inscriber`；**上游已占用 `noellesroles:magician` 组件与角色 ID，必须避开**。
- G 键（复用上游 `NoellesrolesClient.abilityBind`，不新增按钮）状态机：空闲按 G 开始录制（最长 30 秒）→ 录制中按 G 提前结束 → 按 G 开始回放 → 回放中按 G 提前结束。Shift + G 循环切换回放皮套身份。
- 播放结束后写入 **90 秒冷却**（`GameConstants.getInTicks(1, 30)` = 1800 tick），按用户口径修正参考源码注释与代码不一致的问题。
- 开局 30 秒冷却；录制帧、动作、临时背包快照只留服务端内存，不写 CCA 同步 NBT。
- 皮套用原版 `ArmorStand` + 玩家皮肤头颅，回放动作由 `FakePlayer` 代理走真实服务端逻辑。

### 胆小鬼 / Coward

```text
noellesroles:coward
平民阵营

【！！！占位符！！！】
```

- 描述、简略描述、目标、图鉴正文目前均为占位符 `【！！！占位符！！！】`。
- 30 秒后解锁杀意感知；按距离分层计算危险 / 平静脉冲，**san 动态倍率挂 `ModEffects.getMoodDrainMultiplier(LivingEntity)`**（方案 ①），倍率叠乘后 clamp 到 `[0.5, 2.0]`（边界 a）。
- 抖动参考「更好的 Dream」狂暴恐吓：服务端 `ModEffects.TREMBLE` + `WARDEN_HEARTBEAT` 脉冲，客户端叠加 FOV 双峰脉冲与持枪时的相机抖动。
- **所有枪冷却 = 正常冷却 × 0.5**（镇静试剂生效时再 × 0.5）；左轮只能捡（商店不卖左轮），商店只出售镇静试剂（100 金币，45 秒免疫心情掉落，重复使用过量致死）。
- `AngelPlayerComponent.isSoothed()` 在 SRE 中不存在，已按用户口径砍掉。

---

# 修女（Nun）

## 角色信息

- 角色 ID：`noellesroles:nun`
- 技能 ID：`noellesroles:nun_pray`
- 阵营：平民，与普通平民一同胜利
- 初始金币：100（不参与祷告平分）
- 初始物品：`noellesroles:wreath` x1
- 专属商店：`noellesroles:wreath` x1，350 金币
- 出生：最大 1 人，80% 概率（`enableChance=8000`），无人数门槛

## 技能：祷告

- G 键，近战准星目标，需要视线，目标必须是冒险模式
- 冷却 75 秒（`SKILL_COOLDOWN_SECONDS = 75` → 1500 tick），持续 60 秒，无次数限制
- **开局即进入冷却**：角色分配时与正式开局时各写入一次 600 tick（`INITIAL_COOLDOWN_SECONDS = 30`），开局 30 秒内无法祷告
- 目标心情不会低于施放时的值（只阻止下降，允许恢复）
- 祷告期间双方通过任务、击杀、商店等**主动**获得的金币互相平分
- **系统白给的收入不参与平分**：`canAutoAddMoney` 的定时被动工资（`GameConstants.getPassiveMoneyTicker()`）与警长每 300 tick 的 +5 都排除；击杀奖励、角色技能奖励、红包等其他收入仍照常平分
- 奇数金币先 +1 再平分；平分额 > 1 时用 actionbar 提示

## 其他行为

- 任何玩家击杀修女获得 100 金币（压制默认击杀奖励后发放）
- 修女被环境杀死不给击杀奖励
- 修女死亡时，无论身上有几个花环，都在死亡地点掉落 1 个
- 修女可以主动丢弃主手的花环
- 目标或修女死亡/断线立即结束祷告；目标换角色则持续到 60 秒
- 修女初始自带 1 个花环

---

# King

## 角色信息

- 角色 ID：`noellesroles:king`
- 阵营：警长阵营（`innocent` + `vigilanteTeam = true`）——从 Vigilante 池刷新
- `occupiedRoleCount = 0`：不占用警长栏位。上游 `SREMurderGameMode.getAllRoles` 会统计 `occupiedRoleCount <= 0` 的已抽警长并额外补抽，因此有 King 的对局警长总数 = 杀手数 + 1（两者基础配额都是 `玩家数 / 6`）
- 刷新路径与 `IceCreamLiProvider` 完全一致：无 `forceSpawnSettings()`、无每局单独修正，七个角色走同一套注册与配置写回
- 初始物品：`noellesroles:fake_revolver` x1（满耐久）
- 专属商店：`noellesroles:fake_revolver`，50 金币
- 出生：最大 1 / 80% / 无人数门槛 / 无人数上限
- 无主动技能

## 被动：帝王引擎

- 8 格（球形）内有玩家死亡时触发；同一维度；不需要视线；任何死因
- 全场所有存活的冒险模式参与者（含 King）先获得缓慢 III 3 秒，随后再获得缓慢 I 7 秒，并收到 actionbar“你听到了帝王引擎”
- 所有在线玩家播放 `entity.warden.heartbeat`（`SoundEvents.WARDEN_HEARTBEAT`），音量 8.0，共 8 次，间隔 1 秒
- 效果刷新但不叠加；没有冷却；刷新时再次发消息
- King 死亡/断线/换角色时，所有受影响玩家的缓慢立刻移除
- King 自己也会被缓慢、也会收到消息
- 死亡后任何死因都在死亡地点额外掉落 1 把满耐久假枪；游戏结束时死亡不掉

---

# 冰淇莉（ice_cream_li）

## 角色信息

- 角色 ID：`noellesroles:ice_cream_li`
- 中文名：`冰淇莉`
- 英文名：`ice_cream_li`
- 阵营：平民，与普通平民一同胜利
- 颜色：冰淇淋粉 `0xFFFFB6C1`
- 正常体力、正常心情（`MoodType.REAL`）
- 无主动技能
- 出生：最大 1，**80% 概率**（`enableChance=8000`），无人数上下限
- 专属商店：`noellesroles:ice_cream`，175 金币

## 商店购买

- 购买时以买家为圆心，**直径 8 格**（半径 4，3D 距离）内所有存活玩家各获得 1 个冰淇淋
- 包含买家自己
- 同一维度；只给存活/生存模式玩家；背包满则掉在脚下
- 购买者可重复购买

## 吃下冰淇淋：随机 1 个药水效果

任何玩家吃下 `noellesroles:ice_cream` 后，从以下 11 个效果中**随机获得 1 个**，并显示 `你获得了xxx效果`：

| 效果 | 中文名 | 持续时间 |
|---|---|---:|
| Speed | 速度 | 30 秒 |
| Haste | 急迫 | 3 分钟 |
| Slowness | 缓慢 | 15 秒 |
| Mining Fatigue | 挖掘疲劳 | 30 秒 |
| Nausea | 反胃 | 10 秒 |
| Invisibility | 隐身 | 10 秒 |
| Blindness | 失明 | 5 秒 |
| Night Vision | 夜视 | 10 秒 |
| Glowing | 发光 | 10 秒 |
| Slow Falling | 缓降 | 60 秒 |
| Darkness | 黑暗 | 5 秒 |

- **幸运、霉运、虚弱不会抽到**
- 全部非致死
- 每次只获得 1 个，不是全部同时获得

## 吃下冰淇淋：额外小事件

每次吃冰淇淋额外触发 **1 次**，三选一：

| 概率 | 效果 | 显示 |
|---:|---|---|
| 50% | 获得 15 金币 | `你获得了15金币！` |
| 20% | 心情回复 15 点 | `你心情不错` |
| 30% | 无实际效果 | `你感觉变得幸运了` |

## 每 2 次冰淇淋：下一个任务强制上厕所

- 每名玩家本局每吃 2 个冰淇淋，标记一次
- 下一次普通任务生成时，必定为 SRE 的 `TOILET`（上厕所）任务
- 计数每局重置

---

# 棉花管理员（cotton_admin）

- 角色 ID：`noellesroles:cotton_admin`
- 中文名：`棉花管理员`
- 英文名：`Cotton Administrator`
- 阵营：平民
- 正常体力、正常心情；无主动技能
- 颜色：棉花白 `0xFFFFFFFF`
- 出生：最大 1 / 80% / 无人数门槛
- 专属商店：`noellesroles:cotton_lead`（栓绳），150 金币

## 栓绳

- 无耐久、无右键功能，仅左键攻击玩家时触发
- **无法攻击处于疯狂模式（psycho）的玩家**：不造成伤害、不给金币、不触发效果、不进入冷却
- 命中造成 1 点原版攻击伤害（红闪/受伤音效）
- 每次**实际造成伤害**：攻击者 +1 金币（效果冷却期间也加）
- 短时间连续点击但处于无敌帧、未实际造成伤害时，**不加金币**
- 同一攻击者对同一目标有 **10 秒效果冷却**
- 冷却期间：仍会造成伤害；若实际造成伤害，仍 +1 金币，但**不会再次触发药水效果**
- 非冷却命中按概率获得一项，持续 10 秒（仅棉花管理员本人）：
  - 速度 I：40%
  - 缓慢 I：30%
  - 速度 II：10%
  - 速度 III：1%
  - 缓慢 II：19%
- 非棉花管理员使用栓绳时：
  - 不会获得速度；
  - 只在缓慢 I / 缓慢 II 中随机，保留原表 30:19 的相对权重；
  - 仍有 10 秒效果冷却；
  - 金币仍按实际伤害给攻击者 +1。

---

# 静默猎手（silent_hunter）

## 角色信息

- 角色 ID：`noellesroles:silent_hunter`
- 中文名：`静默猎手`
- 英文名：`Silent Hunter`
- 阵营：警长阵营
- `occupiedRoleCount = 1`：占一个普通警长位
- 颜色：深灰 `0xFF4B4B4B`
- 心情：`REAL`
- 体力：250 ticks
- 看不见游戏时间
- 出生：最大 1 / 40% / 无人数门槛
- 初始金币：50
- 初始左轮：不带
- **不能捡起任何枪械**：普通左轮和警长手枪都不能捡
- 每 **5 秒**自动检查一次背包；发现警长手枪、普通左轮、巡警手枪、假枪、德林加时，立即丢到脚下

## 登场词条

登场时获得：

- **轻灵**（`stupid_express:feather`）：不与玩家碰撞、不会被玩家推动
- **鬼祟**（`noellesroles:sneaky`）：8 格内的杀手无法用直觉透视你

这两个词条会与随机词条叠加，在词条列表中可见；死亡或失去角色后仍保留，直到本局结束。

## 技能：冲刺

- 技能键：G
- 只按水平朝向（yaw）冲刺，不受抬头/低头影响
- 距离 8 格，持续 5 ticks
- **不穿墙**：撞到方块会提前停下
- 冲刺过程中与路径碰撞箱相交的存活、冒险模式玩家都会计数；每人只计一次；包含队友，不包含自己
- 穿过 **2 名及以上**玩家时，本次冷却从 60 秒降为 30 秒
- 纯位移：不造成伤害、不击退、不无敌
- 可以在空中使用
- 显示技能 HUD 与冷却；有轻微音效和粒子

## 飞刀

- 每完成 **3 个任务**获得 1 把 `noellesroles:throwing_knife`，可无限次触发，每局重置
- 获得时 actionbar 提示
- 投掷飞刀冷却：**8 秒**
- 飞刀近战命中玩家后冷却：**8 秒**
- 冷却为**飞刀物品共享冷却**：8 秒内所有栏位的飞刀都不可使用，Q 投掷与右键蓄力近战都会被禁用（类似捷风）
- 开局不带飞刀

## 下毒视野

- 只显示被下毒的**食物盘/饮料盘**（`PlateTrayBlockEntity.poisoner != null`）
- 不要求、也不显示防御药剂 `armorer` 的粒子
- 不处理马桶、床，也不处理背包/地上的单个食物
- 始终生效，不需要手持特定物品
- 只有静默猎手自己可见

## 死亡掉落

- 任何死因都会触发；游戏结束后死亡不掉
- 固定额外掉落 1 把普通左轮手枪（满状态，即使背包没有枪）
- 身上携带的普通左轮、警长手枪按原类型各掉 1 把：

| 身上携带 | 死亡掉落 |
|---|---|
| 无枪 | 1 把普通左轮 |
| 1 把普通左轮 | 2 把普通左轮 |
| 1 把警长手枪 | 1 把普通左轮 + 1 把警长手枪 |
| 2 把警长手枪 | 1 把普通左轮 + 2 把警长手枪 |
| 1 普通 + 1 警长 | 2 把普通左轮 + 1 把警长手枪 |

## 商店

| 物品 | 价格 | 限制 |
|---|---:|---|
| 飞刀 | 120 | 不限购 |
| 乘务员钥匙 | 100 | 不限购 |

- 乘务员钥匙沿用现有物品：5 次耐久，可开任意房间门
- 商店只有这两项，不加标准警长物品

---

# 更好的 Dream（better_dream）

- 角色 ID：`noellesroles:better_dream`
- 阵营：杀手阵营
- 完整复制 Dream 的虚拟血量、制酒、击杀反馈、巨幕面具狂暴、HUD 与原商店。
- 与 Dream 共存，各自最大 1 个。

## 技能键：Y 切换 / G 释放

技能拆成两个，复用核心已有的按键（**不新增按键绑定**）：

- **Y**（核心 `key.noellesroles.next_ability`，切换技能）：在【制酒】与【切换】之间循环选中，HUD 两行、选中高亮。
- **G**（技能键）：释放当前选中的技能。

| 技能 | 冷却 | 说明 |
|---|---:|---|
| 制酒 | 90 秒 | 酿一瓶酒 |
| 切换 | 无 | **原版左右手互换**：主手 ↔ 副手整组交换，任何物品（含空手）都能换到副手 |

- 切换不再判断手牌内容，旧的风弹专用分支已删除。
- 切换回主手同样不再要求「主手空缺」。

## 钻石剑：狂暴加成

- 仅**更好的 Dream** 且处于**狂暴（巨幕面具）**时生效：主手钻石剑攻击力 7 → **12**。
- 伤害仍走原版钻石剑算法：蓄满力 **12**，蓄力曲线 `0.2 + t² × 0.8` 缩放，跳劈暴击 ×1.5（≈ 18）。
- 离开狂暴 / 换下主手 / 换职业 / 死亡后，在最多 0.25 秒内移除加成（装备状态每 5 tick 校正一次，不再每 tick 轮询）。
- 非狂暴仍为原版 7。

## 重锤：狂暴期间的风暴 I

- **只有更好的 Dream 本人、且正处于狂暴**时，他物品栏里的重锤才会被补上**原版风暴 I**（每 1 秒校正一次）。
- 补上之后**永久保留**，狂暴结束不消失；但**狂暴结束后再购买的、以及其他角色获得的**重锤都是普通重锤，不带附魔。
- 下次狂暴会重新给当时身上的重锤补附魔。
- 坠击（下落 ≥ 1.5 格）命中后触发**原版风暴击飞**：走原版 `post_attack` 数据（击退、粒子、`wind_charge.wind_burst` 音效），触发条件与原版一致。
- 伤害仍是重锤自己的虚拟血量伤害（基础 6 + 下落加伤），风暴只补击飞，不改伤害。

## 商店

原有 Dream 商店保留：

| 物品 | 价格 | 备注 |
|---|---:|---|
| 铁斧 | 135 | 第二次半价 |
| 巨幕面具 | 350 | 立即狂暴 |
| 钻石镐 | 90 | — |
| 船 | 100 | — |
| 范围关灯 | 150 | — |

新增：

| 物品 | 价格 | 备注 |
|---|---:|---|
| 钻石剑 `noellesroles:dream_diamond_sword` | 150 | 第二次半价；狂暴中满蓄力 12 虚拟伤害 |
| 重锤 `noellesroles:dream_mace` | 180 | 第二次半价；更好的 Dream 狂暴期间获得时附带风暴 I（永久保留），坠击触发原版风暴击飞 |
| 风弹 `minecraft:wind_charge` | 20 | 可手动堆叠，上限 64 |

---

# 词条：酗酒（Alcoholism）

- 词条 ID：`noellesroles:alcoholism`
- 颜色：纯白 `0xFFFFFF`
- 全局随机：30% 概率进入候选，最大 1，最低 6 人，不隐藏，无地图限制
- 所有玩家可获得，无排除、无互斥
- 完成 SRE `DRINK`（喝酒/喝水）任务时：
  - 额外获得该任务金币收益的 **20%**
  - 获得缓慢 III，持续 **3 秒 × 本局完成次数**
  - 第一次 3 秒，第二次 6 秒，第三次 9 秒……
- 计数每局重置
- 无 HUD

实现方式：`FengLiangMod`（Fabric main）注册 `SREModifier`；`RoleMethodDispatcherMixin` 捕获 `quest == "drink"`，发放额外 20% 金币并施加缓慢 III。词条走 SRE 词条配置，不受 v2 角色门控管理。

---

# 词条：健忘症（Amnesia）

- 词条 ID：`noellesroles:amnesia`
- 颜色：灰色 `0xFF9E9E9E`
- 全局随机：30% 概率进入候选，最大 1，最低 6 人，不隐藏，无地图限制
- 所有玩家可获得，无排除、无互斥
- 任务存在 **90 秒**后强制轮换：
  - 当前任务立即被替换为下一个任务；
  - 新任务不会与刚被换下的任务相同；
  - 已完成的任务不受影响；
  - 任务完成后正常进入下一次刷新，不额外轮换。
- 无 HUD
- 描述：`你的任务90s轮换一次`

实现方式：`FengLiangMod`（Fabric main）注册 `SREModifier`；`AmnesiaTaskRotationMixin` 在任务组件的 `serverTick` 中检查 `currentTaskAge`，达到 90 秒时清空当前任务并立即触发刷新；`generateTaskInternal` 的候选列表会排除刚被换下的任务类型。

---

# 词条：雨爱（Yuai）

- 词条 ID：`noellesroles:yuai`
- 颜色：雨蓝 `0xFF4A7DBF`
- **默认隐藏**（`inner.hidden`），触发后才对持有者本人永久可见（其他玩家、旁观者都看不到该词条）
- 全局随机：15% 概率进入候选，最大 1 人，**不限制最少人数**
- 只出现在平民 / 警长 / 杀手阵营；中立角色一律排除
- 触发条件（每 10 tick 检查一次，只看存活玩家）：
  - 平民或警长持有：好人（平民 + 警长算同一阵营）存活只剩自己
  - 杀手持有：杀手阵营存活只剩自己
- 触发时：
  - 词条对持有者解锁（`YuaiRevealS2CPayload` → 客户端本地去掉隐藏标记）
  - 给**全场所有在线玩家**（含旁观者、跨维度）播放一遍 `雨爱`，整局只一次，不重播
- 描述：`只剩你一人了，会赢吗`

实现方式：`YuaiModifier` 注册 `SREModifier`（`setHidden(true)`、`1500`、`max 1`、`needed -1`），`refreshApplicableRoles()` 按 `isInnocent() / isVigilanteTeam() / isKillerTeam()` 动态构建 `canOnlyBeAppliedTo`（每局刷新，自动覆盖后注册的角色）；`ServerTickEvents.END_SERVER_TICK` 每 10 tick 统计存活阵营；触发时发 `YuaiRevealS2CPayload`，并逐人下发 `ClientboundSoundPacket`（坐标取听众自身位置，避免距离衰减与维度漏人）。音效 `fengliang:yuai`：`assets/fengliang/sounds/yuai.ogg`（48kHz 立体声，57 秒）+ `assets/fengliang/sounds.json`（`stream=true`）。

---

# 物品：冰淇淋（ice_cream）

- 物品 ID：`noellesroles:ice_cream`
- 中文名：`冰淇淋`
- 英文名：`ice_cream`
- 堆叠：4
- 食物：饱食度 0、饱和度 0；食物本身不附带效果
- 吃下后：随机获得 1 个药水效果，并触发 1 次额外小事件；每 2 个使下一个任务强制上厕所
- 满饱食度也能吃（`alwaysEdible()`）
- 食用时间：默认 32 ticks
- 不可合成：无配方
- 获取：`/give`、创造模式食物栏、冰淇莉商店
- 无描述 / tooltip
- 贴图：16×16 RGBA，`assets/noellesroles/textures/item/ice_cream.png`
- 模型：`assets/noellesroles/models/item/ice_cream.json`
- 语言键：`item.noellesroles.ice_cream`
- 后续角色可直接引用 `noellesroles:ice_cream`

---

## 额外简单语音设置

- 新增按键 **切换死亡频道**，默认无按键，需要玩家自行绑定。
- 按键分类：**额外简单语音设置**。
- 只有死亡/旁观时可以切换。
- 第一次按下：
  - 立即退出 SVC 死亡频道；
  - 本局内不再自动加入死亡频道；
  - 服务端会拦截死亡时和客户端每 30 秒的自动重新加入。
- 再次按下：恢复加入死亡频道。
- 退出后，不再接收任何处于旁观模式玩家的语音：
  - 组语音、近距离语音、定位语音都会被过滤；
  - 存活玩家的语音不受影响；
  - 只过滤自己接收，不限制自己说话。
- 复活后仍持续屏蔽，直到再次按下或本局结束。
- 每局开始/结束时重置。
- 只影响语音与死亡频道，不改变旁观视角/实体显示。
- 需要安装 Simple Voice Chat。

## 风弹与掉落物

- 风弹爆炸不再对 `ItemEntity` 造成伤害，因此不会摧毁地上的掉落物。
- 普通位置仍使用原版风弹推力与距离。
- 掉落物正好位于爆炸中心、原版没有水平方向时：
  - 随机水平方向弹开；
  - 轻微上抛；
  - 力度沿用原版爆炸在该位置的距离衰减强度。
- 被墙挡住的掉落物不会被隔墙弹开。
- 玩家会受到风弹伤害与击退，但风弹不会把玩家生命值降到 **1 以下**（不会直接杀死玩家）。
- 其他生物仍正常受到风弹伤害。
- 只保护地上的 `ItemEntity`，不保护玩家背包或容器内的物品。
- TNT、手榴弹等其他爆炸仍可正常摧毁掉落物。

## 开局 / 结束基础移速复位

- 每局 **开始**（`OnGameStarted`）与 **结束**（`OnGameEnd`）各执行一次，把**全体在线玩家**的基础移速 `generic.movement_speed` 设为 `0.1`。
- `0.1` 是 1.21.1 `Player.createAttributes()` 的玩家默认值，因此语义是**复位为原版默认**，不是减速；速度 / 缓慢药水是 transient modifier，不受基础值影响。
- **只有这两个触发点**：没有 tick 轮询、没有服务器启动 / 玩家加入 / 重连 / 换维度补设、没有循环命令方块、没有属性守护。
- 基础值写入玩家 NBT 并自动同步客户端，属持久属性，设一遍即长期生效。
- 边界：中途加入、重连、换维度的玩家在本次事件之后不会被单独设置；局内若其他 mod / 命令改了基础移速，本 mod 不纠正，直到下一次开局或结束才复位。
- 实现：`BaseSpeedReset`，由 `FengLiangMod.onInitialize()` 注册；沿用项目现有事件口径 `OnGameStarted`（SRE 另有 `OnGameTrueStarted`，未使用）。

## 对局内基础移速生效（上游覆盖补偿）

- **背景**：上游 `star_rail_express-4.3.0.jar` 的 `PlayerEntityMixin` 用 `@ModifyReturnValue` 在 `Player#getSpeed()` 的 RETURN 处丢弃原版 `getAttributeValue(MOVEMENT_SPEED)`，改为固定 `0.07`（走路）/ `0.1`（冲刺）乘心情与药水系数。命中条件为 `!SRE.isLobby && !isSpectator() && !isCreative()`，即**生存 / 冒险模式**；创造 / 旁观 / 大厅不受影响。因此早期 `/attribute` 在冒险模式下只改变读数与 FOV，实际移动不变。
- **实现**：`mixin/PlayerBaseSpeedMixin` 用 MixinExtras `@WrapMethod`（`postApply` 阶段包装整个方法，晚于所有 injector、不依赖 priority）包住 `Player#getSpeed()`，把 `base / 0.1` 作为倍率叠回上游结果：`0.1` 为基准（上游原样）、`0.2` → ×2、`0.05` → ×0.5，倍率 clamp 到 `0.05～8`。上游的心情、速度 / 缓慢药水与冲刺体系完整保留。
- **只读取属性、不设置属性，不新增任何触发点**；复位仍由 `BaseSpeedReset` 在开局 / 结束各写一次 `0.1` 完成，倍率为 1 时上游行为完全不变。
- 大厅 / 创造 / 旁观时上游本就不覆盖 `getSpeed()`，本 mixin 跳过倍率以免二次放大；这些场景 `/attribute` 按原版语义直接生效。
- 命令方块（1.21.1 属性 ID 为 `generic.movement_speed`）：
  `/attribute @a minecraft:generic.movement_speed base set 0.2`
  `/attribute @s minecraft:generic.movement_speed base get`
  `@a` 覆盖执行时全体在线玩家；中途加入 / 重连 / 换维度不补设（沿用上节口径）。
- **数值语义**：`0.1` 在对局内冒险模式是「倍率 1」，实际仍是上游的 0.07 / 0.1，不是「速度 0.1」；若要求 base 填多少速度就是多少的绝对值语义，本方案不适用。
- 服务端 "moved too quickly" 阈值固定 100/300、不读 `getSpeed()`，提速不会被回弹。
- 未实机验证：`@WrapMethod` 与上游 `@ModifyReturnValue` 混合注入需在实机确认；`fengliang.mixins.json` 的 `defaultRequire: 1` 会让注入失败时直接报错（fail-fast）。

## 依赖

- Minecraft 1.21.1 / Fabric Loader ≥ 0.18.2 / Java 21
- `habitrain_core` ≥ 2.0.25
- `star_rail_express` ~4.3.0
- Fabric API

## 构建

```powershell
$env:JAVA_HOME = 'G:\Git\JAVA21'
.\gradlew.bat build --no-daemon
```

如果 wrapper 的 Gradle 9.6.1 下载失败，可使用本机缓存的 Gradle 9.5.0：

```powershell
& 'C:\Users\Administrator\.gradle\wrapper\dists\gradle-9.5.0-bin\estug5qhtw5xqrldjyqnn9yr5\gradle-9.5.0\bin\gradle.bat' build --no-daemon
```

产物：`build/libs/fengliang-1.0.0.jar`，并复制为根目录的 `fengliang.jar`。

## 验证状态

- 已完成：Gradle `clean build` 成功，jar 打包/重映射成功。
- 未执行：Minecraft 客户端/专用服实机验证。
- 如果 Fabric 报 mod id `noellesroles` 冲突，或 Core 拒绝 `noellesroles:*` 注册，按约定立即停工并反馈错误，不自行回退方案。

## 说明

- `fabric.mod.json` 的 mod id 按服务器要求使用 `noellesroles`；语言/资源放在 `assets/fengliang`，避免覆盖上游 `assets/noellesroles`。
- 金币平分通过 mixin 拦截 `SREPlayerShopComponent.addToBalance` 实现，不修改 SRE 源码。
- 修女的被动排除只针对 `SREMurderGameMode` 中 `canAutoAddMoney` 的杀手被动，注入点在 `addToBalance` 调用处，不参与每 tick 轮询。
- 客户端硬校验：客户端必须安装本模组；没有自定义 HUD/界面/按键。

---

## 变更记录

### 2026-11-07 · 更好的 Dream

经用户明确确认后修改，全部位于 `额外角色包`，未改动 `小鱼版本` 核心源码。

1. **技能拆分**：`better_dream_brew`（制酒，90 秒）与 `better_dream_swap`（切换，无冷却）拆成两个技能，
   用核心已有的 Y 键（`next_ability`）循环选中、G 键释放；删除原「G 键内判断风弹」的合并逻辑。
2. **切换改为原版换手**：主手 ↔ 副手整组交换，任何物品（含空手）都能换到副手；不再要求副手是风弹、也不再要求主手空缺。
3. **钻石剑**：狂暴中主手钻石剑攻击力 7 → 12（`BetterDreamGearTracker` 每 tick 维护临时属性修饰符），
   伤害仍按原版蓄力曲线与暴击判定；离开狂暴立即移除。
4. **重锤风暴**：`BetterDreamGearTracker` 每 0.5 秒扫描**正在狂暴的更好的 Dream 本人**物品栏，给其中的重锤补原版「风暴 I」；
   只有该玩家、该状态才会补，补上后永久保留；狂暴结束后再购买的、以及其他角色获得的都不带附魔。
   新增 `DreamMaceWindBurstMixin`，在坠击命中、清空摔落高度前调用原版 `EnchantmentHelper.doPostAttackEffectsWithItemSource`，
   让被 SRE 接管的攻击流程也能触发原版风暴击飞（含原版音效/粒子）。
5. **语言文件**：`zh_cn.json` 拆分 `skill.fengliang.better_dream.brew` / `.swap`，更新技能与物品描述；`en_us.json` 补两条技能名。
   按用户提供的新文案重写 `role.fengliang.better_dream.description` 与 `.simple`（保留空行分段），
   `book.fengliang.better_dream.body` 同步为同一段全文，保证角色介绍与审判书一致。
   新文案明确：狂暴中铁斧 12/20、钻石剑 12/18、重锤全物品栏带风暴 I 且不随狂暴消失。
6. 未构建、未替换 `fengliang.jar`（用户要求不跑验证）。

### 2026-11-08 · 文档更正与协作口径确认

经用户明确确认后**仅编辑本 README**；未改动任何代码、资源、语言文件或构建产物，未重新构建、未替换 `fengliang.jar`。

1. 第 28 行「五个角色共用一个 `FengLiangProvider`」更正为「**六个**角色」，与上方角色列表（修女、King、冰淇莉、棉花管理员、静默猎手、更好的 Dream）及用户说明保持一致。
2. 协作口径确认：沿用第 8 行，`README.md` 可自由编辑；**其余所有文件**的改动仍须先说明方案与影响、列出多个可选项、由用户明确选定后方可动工，未确认一律只读。

### 2026-11-08 · 每 tick 逻辑降频（性能优化）

用户明确选定「A 全面降频 + 改源码并重新构建替换 jar」后执行。**已重新构建并替换根目录 `fengliang.jar`**；替换前的 jar 备份在 `C:\Users\Administrator\AppData\Local\Temp\fengliang_patch\fengliang.jar.before-tick-opt`。

1. **出生配置修正改为事件驱动，零 tick**：`FengLiangMod` 不再每 tick 调用 `NunProvider/KingProvider.forceSpawnSettings()`，改为 `SERVER_STARTED`（写回配置并落盘一次）+ `OnGameStarted`（每局校正运行时值）。通过反射把正确值写回 `SpawnInfoConfig.roleDetails` 中 `noellesroles:nun` / `noellesroles:king` 的旧条目（`maxSpawn=1`、`enableChance=4000`、`minEnabledPlayer=12`、`maxEnabledPlayer=-1`，并清空 `map`），因此每局初始化时 `applyRoleChanceFromConfig()` 读到的就是正确值，不会再把 King / 修女冲掉。使用反射是为了绕开本项目未声明的 Cloth Config 编译期依赖；两个 `forceSpawnSettings()` 同时清空运行时 `spawnInfo.map` 作兜底。
2. **降频清单**（均改为按 `server.getTickCount()` / `level.getGameTime()` 取模，不再每 tick 做实际工作）：`BetterDreamGearTracker` 装备校正每 5 tick、物品栏扫描每 20 tick；`DeathChannelManager` 旁观者快照每 20 tick，并在切换按键 / 开局时立即刷新；`KingProvider` 调度队列为空直接返回、有任务时每 2 tick 检查一次；`NunProvider` 祷告 `tickInterval` 由 1 改为 5；`SilentHunterProvider` 两个 tick 回调合并为一个；`AmnesiaTaskRotationMixin` 轮换检查每 20 tick（90 秒阈值不变，最多延后 1 秒）；`SilentHunterPlatePoisonMixin` 客户端粒子每 4 tick 判定一次，并同步提高生成概率以保持原有粒子密度。
3. **仍保持每 tick**（功能性需要，且均带空集合 / 首 tick 快速短路）：静默猎手冲刺位移 `tickDashes`、客户端按键 `consumeClick`、飞刀实体首 tick 冷却注入。
4. 正文「钻石剑：狂暴加成」与「重锤：狂暴期间的风暴 I」两节的校正频率描述已同步为实际值。
5. 构建：Gradle wrapper 9.6.1 下载超时，按手册「构建」章节改用本机缓存的 Gradle 9.5.0，`BUILD SUCCESSFUL`；`build/libs/fengliang-1.0.0.jar` 与根目录 `fengliang.jar` 内容一致（132694 字节）。已用 `javap` 核对降频常量、`SERVER_STARTED` / `OnGameStarted` 注册与反射修正方法均在新 jar 内，`unzip -t` 通过。
6. 本次构建首次把 `BetterDreamGearTracker.register()` 带入运行时（旧 jar 为 11-07 构建，尚无此调用），其每 tick 全服遍历已在第 2 步先做降频，避免重建后反而更卡。
7. **未执行**：Minecraft 客户端 / 专用服实机验证。请在 ≥12 人开局时确认 King 与修女能正常刷新、冲刺与祷告无卡顿。

### 2026-11-08 · 四个角色出生概率调整为 75%

用户明确要求把修女、King、冰淇莉、棉花管理员的刷新概率统一改为 `7500/10000`（75%），并选定「四角色统一兜底 + 改源码并重新构建替换 jar」。

1. **注册值**：`NunProvider` / `KingProvider` / `IceCreamLiProvider` / `CottonAdminProvider` 的 `RoleSpawnProfile.enableChance` 分别由 4000 / 4000 / 2000 / 4000 统一改为 **7500**。
2. **强制修正同步**：`NunProvider.forceSpawnSettings()` 与 `KingProvider.forceSpawnSettings()` 的 `setDefaultEnableChance` 同步改为 7500；否则每局校正会把注册值拉回 4000。
3. **配置写回扩展到四个角色**：`FengLiangMod` 新增常量 `SPAWN_ENABLE_CHANCE = 7500`，`fixConfigEntry()` 改为按角色传入 `minEnabledPlayer`，除修女 / King 外新增 `IceCreamLiProvider.ID` / `CottonAdminProvider.ID`。统一写回 `maxSpawn=1`、`enableChance=7500`、`maxEnabledPlayer=-1` 并清空 `map`；冰淇莉传 `-1` 以保留其「无人数限制」，其余三个传 `12`。因此**这四个角色的概率在服务器配置界面改不动**（由 `SERVER_STARTED` 写回并落盘、`OnGameStarted` 每局校正），服务器无需手动改配置。上一条变更记录中的 `enableChance=4000` 为当时的值，现已废止。
4. **未改动**：静默猎手仍为 40%（`enableChance=4000`）；更好的 Dream 仍为 `enableChance=-1`，跳过掷骰、无条件进池；`defaultMax=1`、各角色人数门槛、以及词条 / 技能 / 物品内的概率（含语言文件中栓绳与冰淇淋的 40% / 20%）均不变。
5. 已重新构建并替换根目录 `fengliang.jar`；替换前备份在 `C:\Users\Administrator\AppData\Local\Temp\fengliang_patch\fengliang.jar.before-7500`。
6. **未执行**：Minecraft 实机验证。请在 ≥12 人开局多开几局统计四个角色的出现率，并确认之前 King / 修女不刷新的问题没有复发。

### 2026-11-09 · 开局 / 结束复位基础移速

用户明确选定「方案 A」并确认「只在游戏开始和结束时各设置一遍，其他时间不设置基础移速」后执行。**已重新构建并替换根目录 `fengliang.jar`**；替换前备份在 `C:\Users\Administrator\AppData\Local\Temp\fengliang_patch\fengliang.jar.before-base-speed`。

1. **新增** `src/main/java/com/fengliang/BaseSpeedReset.java`：注册 SRE 的 `OnGameStarted.EVENT` 与 `OnGameEnd.EVENT`，两个回调各调用一次 `resetAll(ServerLevel)`，遍历 `level.getServer().getPlayerList().getPlayers()`，对每名在线玩家取 `Attributes.MOVEMENT_SPEED` 并 `setBaseValue(0.1D)`。0.1 与 1.21.1 `Player.createAttributes()` 的玩家默认值一致，语义是「复位」而非减速。
2. `FengLiangMod.onInitialize()` 增加一行 `BaseSpeedReset.register()`（位于 `BetterDreamGearTracker.register()` 之后）。`fabric.mod.json` 入口不变，无新增 mixin、资源、语言文件或命令。
3. **触发点只有这两个事件**：没有 tick 轮询、没有 `SERVER_STARTED`、没有玩家加入 / 重连 / 换维度补设、没有循环命令方块、没有属性守护。基础值写入玩家 NBT 并自动同步客户端，属持久属性，设一遍即长期生效。
4. 边界：中途加入、重连、换维度的玩家在本次事件之后不会被单独设置；局内其他 mod / 命令改动基础移速时本 mod 不纠正，直到下一次开局或结束才复位；作用对象为全体在线玩家（含旁观 / 大厅）。
5. 正文新增「开局 / 结束基础移速复位」小节。
6. 构建：按手册「构建」章节使用本机缓存 Gradle 9.5.0 `build --no-daemon`，`BUILD SUCCESSFUL in 36s`；`build/libs/fengliang-1.0.0.jar` 与根目录 `fengliang.jar` 均为 136283 字节且 SHA-256 一致，`unzip -t` 通过。用 `javap` 核对 jar 内 `BaseSpeedReset` 只注册 `OnGameStarted` / `OnGameEnd` 两个事件、含 `0.1d` 常量与 `setBaseValue` 调用，`FengLiangMod` 中已有注册调用。
7. **未执行**：Minecraft 客户端 / 专用服实机验证。请确认开局与结束时全体玩家的基础移速都复位为 0.1，且局内速度 / 缓慢药水仍正常生效。

### 2026-11-09 · 让 `/attribute` 在对局冒险模式生效（突破上游 getSpeed 覆盖）

用户诊断后明确授权「好进行修改」，按只读阶段推荐的**路线 1（最外层倍率叠加）**执行。**已重新构建并替换根目录 `fengliang.jar`**；替换前备份在 `C:\Users\Administrator\AppData\Local\Temp\fengliang_patch\fengliang.jar.before-speed-scale`。

1. **根因**（只读诊断结论）：上游 SRE 4.3.0 `PlayerEntityMixin#tmm$overrideMovementSpeed` 用 MixinExtras `@ModifyReturnValue(method=["method_6029"], at=RETURN)` 覆盖 `Player#getSpeed()`，在 `!SRE.isLobby && !isSpectator() && !isCreative()` 时丢弃原版属性返回值，写死 `0.07/0.1 × 心情 / 药水系数`。`method_6029` 原版实现即 `getAttributeValue(MOVEMENT_SPEED)`，也是 `LivingEntity#getFrictionInfluencedSpeed` 的取值来源；FOV 直接读属性值、不经过 `getSpeed()`，因此出现「冒险模式视野变宽但无加速」。
2. **新增** `src/main/java/com/fengliang/mixin/PlayerBaseSpeedMixin.java`：用 MixinExtras `@WrapMethod`（`WrapMethodApplicatorExtension#postApply` 在所有 injector 之后包装整个方法，不依赖 priority）包住 `Player#getSpeed()`，`final = 上游结果 × (base / 0.1)`；`SRE.isLobby || isCreative() || isSpectator()` 时跳过，`base == 0.1` 时原样返回，倍率 clamp 到 `0.05～8`。用 `getBaseValue()` 而非 `getValue()`，避免与速度药水的 transient modifier 重复计算。
3. `fengliang.mixins.json` 的 `mixins` 数组登记 `PlayerBaseSpeedMixin`（公共端，客户端物理与服务端一致）。**未改动** `BaseSpeedReset`、`FengLiangMod`、`fabric.mod.json`、资源与语言文件；`build.gradle` 无需新增依赖（MixinExtras 0.5.0 由 Fabric Loader 0.18.2 提供，编译期直接可用）。
4. **触发点仍只有开局 / 结束两个事件**：新 mixin 只读取属性、不写属性，没有 tick 轮询、没有玩家加入 / 重连补设、没有命令注册。
5. 构建：本机缓存 Gradle 9.5.0 `build --no-daemon`，`BUILD SUCCESSFUL in 30s`；`build/libs/fengliang-1.0.0.jar` 与根目录 `fengliang.jar` 均为 138676 字节、SHA-256 `f51bfa25…`，`unzip -t` 通过。用 `javap` 核对产物内注解已被 Loom 就地 remap 为 `method=["method_6029()F"]`（与上游同一目标），并含 `0.1d / 0.05d / 8.0d`、`SRE.isLobby`、`method_7337`(isCreative)、`method_7325`(isSpectator)、`field_23719`(MOVEMENT_SPEED)、`method_6201`(getBaseValue) 与末尾 `fmul`。
6. 正文新增「对局内基础移速生效（上游覆盖补偿）」小节，含命令方块写法与数值语义。
7. **未执行** Minecraft 实机验证：需确认 `@WrapMethod` 与上游 `@ModifyReturnValue` 混合注入正常（`defaultRequire: 1`，注入失败会直接报错）、冒险模式下改 base 后移动与 FOV 同步变化、出对局复位 0.1 后上游行为完全恢复。

### 2026-11-09 · 新增第七个角色「棉花搬运工」

用户以「制作<角色>」明确授权并给出完整设定，随后一次性确认 4 项口径（原版白色染料 / 右键消耗 1 个 / 食物同规则叠加 / 蹲下累计且松开重置）。**已重新构建并替换根目录 `fengliang.jar`**；替换前备份在 `C:\Users\Administrator\AppData\Local\Temp\fengliang_patch\fengliang.jar.before-cotton-carrier`。

1. **新增** `src/main/java/com/fengliang/CottonCarrierProvider.java`：平民阵营（`innocent()`），75% / 12 人门槛 / `defaultMax=1` / `canSeeCoin` / `MoodType.REAL` / `maxSprintTime(200)`，语言键与图鉴键统一为 `*.cotton_carrier`。
2. 四个被动：`ServerLivingEntityEvents.AFTER_DAMAGE`（`!blocked && damage>0` 才算一次受伤）与吃下熟鸡肉 / 西瓜片共用 `grantSpeed()` —— 当前速度等级 +1、上限速度 V（amplifier 4）、每次刷新 10 秒；`ServerTickEvents.END_SERVER_TICK` 每 20 tick 检查一次，连续蹲下累计 100 tick 给 1 个 `Items.WHITE_DYE`（背包满则掉在脚边），松开 / 失去资格清空计时；`UseEntityCallback.EVENT` 手持白色染料右键其他存活玩家，消耗 1 个并给目标 `addToBalance(1)`；`OnGameStarted` / `OnGameEnd` 清空蹲下计时。全部只在本职业、局内存活的非创造 / 非旁观玩家身上生效。
3. **新增** `src/main/java/com/fengliang/mixin/PlayerEatMixin.java`：注入 `Player#eat` 的 HEAD 检测 `Items.COOKED_CHICKEN` / `MELON_SLICE`（原版食物没有自定义 `finishUsingItem`，只能在这一层检测），不拦截、不改返回值。`fengliang.mixins.json` 的 `mixins` 数组登记 `PlayerEatMixin`。
4. `FengLiangProvider.register()` 增加一行 `CottonCarrierProvider.register(registrar)`，注释由「五个角色」更正为「七个角色」；`zh_cn.json` / `en_us.json` 各新增 6 个键。**未改动** `FengLiangMod`、`ModItems`、`fabric.mod.json`、`build.gradle`，也没有新增物品（复用原版白色染料）。
5. 与既有系统的关系：速度药水走上游 SRE 认可的速度系数通道，不与 `PlayerBaseSpeedMixin`（只读 `getBaseValue()`）冲突；右键给金币走 `SREPlayerShopComponent.addToBalance`，修女祷告的金币平分 mixin 仍按其既有规则生效。
6. 构建：本机缓存 Gradle 9.5.0 `build --no-daemon`，`BUILD SUCCESSFUL in 29s`；`build/libs/fengliang-1.0.0.jar` 与根目录 `fengliang.jar` 均为 147498 字节、SHA-256 `f1d46100…`，`unzip -t` 通过。用 `javap` 核对 `PlayerEatMixin` 的 `@Inject` 目标已被 Loom 就地 remap 为 `method_18866(class_1937;class_1799;class_4174)class_1799`（即 `Player#eat`）、`@Mixin` 目标为 `class_1657`；产物内含 `AFTER_DAMAGE` / `UseEntityCallback` / `END_SERVER_TICK` / `OnGameStarted` / `OnGameEnd` 五个事件注册与 200 / 100 tick 常量。
7. **未执行** Minecraft 实机验证：需确认角色能正常刷新、受伤与进食叠加速度、蹲下 5 秒产棉花、右键消耗棉花并给对方 1 金币，以及 `PlayerEatMixin` 注入在实机不报错（`defaultRequire: 1` 为 fail-fast）。

### 2026-11-10 · 修复 King 占用警长位与附属包角色整局不刷新

用户报告：King 刷新时占用了警长位置，且附属包内其他角色整局都不刷新。**已重新构建并替换根目录 `fengliang.jar`**；替换前备份在 `C:\Users\Administrator\AppData\Local\Temp\fengliang_patch\fengliang.jar.before-role-runtime-fix`。

排查结论（只读反编译上游 `star_rail_express-4.3.0.jar` / `habitrain_core-2.0.25.jar`）：`SREMurderGameMode.getAllRoles` 按四个池分配角色，Civilian 池要求 `isInnocent && !canUseKiller && !isVigilanteTeam`，Vigilante 池只收 `isVigilanteTeam` 的非原版角色；`RoleAssignmentPool` 只从 `TMMRoles.ROLES` 取候选。v2 的 `RoleDefinition` 经 core 编译折叠后，若阵营字段或 `occupiedRoleCount` 没落到运行时 `SRERole`，平民角色会被所有池排除，而 King 的占位数变为 1 后 `getAllRoles` 的补抽统计（只数 `occupiedRoleCount<=0`）数不到他，就实打实吃掉一个警长名额。`occupiedRoleCount(0)` 本身并不阻止进入 Vigilante 池，它只是触发额外补抽。

1. **新增** `src/main/java/com/fengliang/RoleRuntimeFix.java`：`track()` 收集 `registrar.add()` 返回的运行时角色；`apply()` 在 `SERVER_STARTED` 与每局 `OnGameStarted` 时，对七个角色 `TMMRoles.ROLES.putIfAbsent(...)` 并直接写回 `setInnocent / setCanUseKiller / setNeutrals / setVigilanteTeam / setOccupiedRoleCount`，其中 **King 保持警长阵营但占位数强制为 0**；同时清掉运行时 `spawnInfo` 里会让 `getRoundMaxCount()` 归零的残留（`maxEnabledPlayer != -1` 改回 -1、`maxSpawn==0` 改回 1、被禁用的 `enableChance<0` 按角色默认值恢复、清空地图白名单）。事件驱动，无 tick 轮询。
2. 七个 Provider 的 `registrar.add(definition)` 统一包一层 `RoleRuntimeFix.track(...)`（其余逻辑不变）。
3. `FengLiangMod`：两个出生配置回调追加 `RoleRuntimeFix.apply()`；`applySpawnFix()` 新增 `fixConfigEntryMinimal()`，把静默猎手 / 更好的 Dream / 棉花搬运工也纳入配置修正，但只解除禁用项（`maxEnabledPlayer`、地图白名单），不覆盖各自既定的刷新概率与人数门槛。
4. **未改动** `PlayerBaseSpeedMixin`、`BaseSpeedReset`、任何语言文件、`fabric.mod.json`、`fengliang.mixins.json`、`build.gradle`，也没有新增 mixin 或 tick 逻辑。
5. 构建：Gradle 9.5.0 `build --no-daemon`，`BUILD SUCCESSFUL in 50s`；两个 jar 同为 152825 字节、SHA-256 `6a372e9f…`，`unzip -t` 通过。`javap` 核对产物含新类、七个 Provider 的 `track` 调用、五个字段写回 setter 与两个 `apply()` 调用点。
6. **未执行** Minecraft 实机验证。需确认：① 七个角色都能刷新；② King 出现时普通警长数量不变（上游补抽机制要求 Vigilante 池当时仍有候选，池空时仍可能少一个警长，属上游行为）；③ 角色阵营显示与胜利判定没有被写回的字段影响。若症状仍在，请提供启动日志或 `/tmm:config spawn_info` 中这七个角色的条目。

### 2026-11-10 · King 改为平民阵营刷新

用户要求把 King 的刷新归入平民阵营，从根上避免占用警长位置。上一版「警长阵营 + `occupiedRoleCount=0`」的不占位效果完全依赖上游 `getAllRoles` 的 Vigilante 池补抽，池里候选抽空时仍会少一个警长；改为平民后 King 根本不进警长池，这个边界风险随之处置。

只读核对上游反编译结论：`getAllRoles` 的 Civilian 池筛选为 `!VANNILA_ROLES.contains && !isOtherModeRole && !isVigilanteTeam && !canUseKiller && !isNeutrals && isInnocent`；`occupiedRoleCount<=0` 的角色会被单独统计并额外补抽，且 `assignRolesToPlayers` 会把「非警长且 `count<=0`」的角色强制改成 1。因此平民 King 必须写 `occupiedRoleCount=1`，否则字段每局抖动。

1. `KingProvider.java`：`faction` 去掉 `.vigilanteTeam()`，只保留 `.innocent()`；`occupiedRoleCount` 由 `0` 改为 `1`（v2 builder 默认值本来就是 1）；类注释改为「从 Civilian 池刷新、占 1 个平民位、警长名额不受影响」。
2. `RoleRuntimeFix.java`：King 的 `Spec` 由 `(innocent=true, vigilanteTeam=true, occupied=0)` 改为 `(innocent=true, vigilanteTeam=false, occupied=1)`，注释同步更新；其余六个角色规格不变。
3. `zh_cn.json` / `en_us.json`：King 的 description / simple / objectives / book.body 去掉「警长阵营 / 不占警长栏位 / Sheriff side」，改为「平民阵营、占用 1 个平民位、不影响警长数量 / Civilian side」。
4. `README.md`：顶部清单、King 图鉴文本、King 详细章节的阵营与占位数说明同步更新。
5. **未改动**：假枪初始物品与商店、`canPickUpRevolver()`、帝王引擎全部机制、刷新参数（`defaultMax=1` / 75% / ≥12 人）、其他六个角色、`BaseSpeedReset` / `PlayerBaseSpeedMixin`、`fengliang.mixins.json`、`build.gradle`、`fabric.mod.json`；没有新增 mixin 或 tick 逻辑。
6. 玩法影响：King 现在与修女 / 冰淇莉 / 棉花管理员 / 棉花搬运工同在 Civilian 池竞争，相对出场份额会变化；`isInnocent` 本来就为 true，胜利判定仍是好人方。
7. 构建：Gradle 9.5.0 `build --no-daemon`，`BUILD SUCCESSFUL in 43s`；根目录 `fengliang.jar` 与 `build/libs/fengliang-1.0.0.jar` 同为 154858 字节、SHA-256 `c6dcd294…`，`unzip -t` 通过。`javap` 核对产物：`faction` 只剩 `innocent()`（无 `vigilanteTeam()`）、`occupiedRoleCount` 传入 `iconst_1`，`RoleRuntimeFix` 中 King 的 Spec 为 `(true, false, false, 1, 7500)`，静默猎手仍为警长阵营 `(true, false, true, 1, 4000)`；语言文件内两处 King 描述均已打包为「平民阵营」。替换前备份：`C:\Users\Administrator\AppData\Local\Temp\fengliang_patch\fengliang.jar.before-king-civilian`。
8. **未执行** Minecraft 实机验证。需确认：King 出现在平民池、警长数量不受影响、图鉴显示为平民阵营，以及其余六个角色仍正常刷新。

### 2026-11-10 · 取消人数门槛并修复「整局不刷新」的旁路拦截

用户再次报告：King 与修女仍不刷新，冰淇莉与静默猎手能正常刷新；并确认实测本局人数 **≥12 人**，所以 12 人门槛不是根因。用户明确选择「按 A 执行：取消 12 人门槛」。为避免改完仍不刷新，本轮同时处理了几个与人数无关的拦截点（见第 6 点说明）。

只读诊断结论（反编译 `star_rail_express-4.3.0.jar` / `habitrain_core-2.0.25.jar`）：

- `GameUtils.initializeGame()` 顺序为 `GameInitializeEvent`（触发 `applyRoleChanceFromConfig()` + `autoRoleMaxCount()` 算本局 `roleMaximum`）→ `GameMode.initializeGame()` 分配角色 → `OnGameStarted`。本 mod 原先的 `applySpawnFix()` / `RoleRuntimeFix.apply()` 挂在 `OnGameStarted`，**晚于角色分配**，对本局上限无效；且 `apply()` 漏了 `minEnabledPlayer`。
- `applyRoleChanceFromConfig()` 会把 `SpawnInfoConfig.roleDetails` 的条目**整体替换**角色 `spawnInfo`；`createDefaultRoleInfo()` 只在配置首次创建时生成条目，可能早于 v2 角色注册。旧 `fixConfigEntry()` 遇到缺条目直接 `return`，等于没修；`autoRoleMaxCount()` 里 `getRoundMaxCount()` 返回 0 就会把该角色本局上限设 0。
- `SRERole.canBeRandomed()` 会先问 `SREDisableManager.isRoleDisabled()`；其服务端判定依次为 `AreasWorldComponent.disabledRoles` → `HarpyModLoaderConfig.disabled` → `RoleRosterManager.isRoleEnabled()`。命中任意一个就整局排除，与人数 / 阵营 / 概率都无关。
- `Harpymodloader.ROLE_MAX` 里上限 ≤0 的角色同样进不了 `RoleAssignmentPool`。
- 已排除：上游 `ModRoles` 无 `king` / `nun` 同名角色 ID；`registrar.add()` 用 `RoleKey.location()` 作 identifier，与 `RoleRuntimeFix.find()` 一致，不会跳过这两个角色；阵营与占位数在上一轮已改对。

1. **取消人数门槛**：`NunProvider` / `KingProvider` / `CottonAdminProvider` / `SilentHunterProvider` / `CottonCarrierProvider` 的 `needPlayerCount` 统一改为 `-1`；`NunProvider` / `KingProvider` 的 `forceSpawnSettings()` 里 `setDefaultEnableNeededPlayerCount` 改为 `-1`，并直接把运行时 `spawnInfo.minEnabledPlayer` 写为 `-1`。正文四处「最低 12 人」同步改为「无人数门槛」。
2. **配置写回统一**：`FengLiangMod.fixConfigEntry()` 改为按角色传默认概率（7500 / 静默猎手 4000 / 更好的 Dream 沿用 `ModRoles.DREAM.defaultEnableChance`），统一写 `minEnabledPlayer=-1`、`maxEnabledPlayer=-1`、清空地图白名单、`maxSpawn<=0` 时抬回 1，**且配置条目不存在时主动创建**。删除 `fixConfigEntryMinimal()`，七个角色走同一路径；不覆盖已有条目的 `enableChance`，各角色既定概率不变。
3. **`RoleRuntimeFix.apply()`** 补上 `minEnabledPlayer=-1`、`maxSpawn<=0 → 1`。
4. **提前时机**：新增 `RoleRuntimeFix.registerEarly()` 注册 `GameInitializeEvent.EVENT`（早于角色分配），由 `FengLiangMod.onInitialize()` 调用；`SERVER_STARTED` 与 `OnGameStarted` 的原有调用保留作兜底。
5. **解除旁路拦截**：`RoleRuntimeFix.unblock(ServerLevel)` 只针对本包七个角色，移除 `SREDisableManager.config.disabled` 与 `AreasWorldComponent.disabledRoles` 中对应的 ID 字符串，并把 `Harpymodloader.ROLE_MAX` 里 ≤0 / 缺失的上限抬到 1。不动 `RoleRosterManager`（角色名单）：若服务器启用了名单且未列入本包角色，仍需管理员在名单里放行。
6. **范围说明**：第 4、5 点超出了方案 A 的字面范围，原因是实测人数 ≥12 时 12 门槛不成立，仅取消门槛无法解决问题。副作用：服务端若曾手动禁用这七个角色，禁用会被本 mod 在每局初始化时清除；`ROLE_MAX` 只在 ≤0 时才改，不影响正常上限。
7. **未改动**：阵营 / 占位数规格、假枪与商店、帝王引擎、词条、语言文件、移速补丁、`fengliang.mixins.json`、`build.gradle`、`fabric.mod.json`；没有新增 mixin 或 tick 轮询。
8. 构建：Gradle 9.5.0 `build --no-daemon`，`BUILD SUCCESSFUL in 27s`；根目录 `fengliang.jar` 与 `build/libs/fengliang-1.0.0.jar` 同为 156495 字节、SHA-256 `65613356…`，`unzip -t` 通过。`javap` 核对产物含 `GameInitializeEvent.EVENT` 注册、`registerEarly` / `unblock`、`minEnabledPlayer` 写回、`disabledRoles` 与 `ROLE_MAX` 访问，以及五个 Provider 的 `needPlayerCount(-1)`。替换前备份：`C:\Users\Administrator\AppData\Local\Temp\fengliang_patch\fengliang.jar.before-spawn-unblock`。
9. **未执行** Minecraft 实机验证。若仍不刷新，请提供启动日志与 `/tmm:config spawn_info` / 角色名单（roster）配置，重点核对 `RoleRosterManager` 是否启用并包含 `noellesroles:king` / `noellesroles:nun`。

### 2026-11-10 · King 恢复「警长阵营 + 不占栏位」，刷新路径对齐冰淇莉

用户要求：把 King / 修女的刷新修成和冰淇莉一样，同时 King 恢复「本身不占警长栏位、但属于警长阵营，即**有 King 的对局总警长数量比杀手多一个**」。上一轮把 King 改成平民阵营属于方向偏差，本轮撤回。

只读反编译 `star_rail_express-4.3.0.jar` / `habitrain_core-2.0.25.jar` 的新结论：

- `SREMurderGameMode.getAllRoles` 中 `killerCount` 与 `vigilanteCount` 都等于 `玩家数 / 6`；角色分配后单独统计 `occupiedRoleCount <= 0` 的已抽警长（`zeroVigilantes`），并**额外补抽同等数量的警长**。因此 King 用 `vigilanteTeam + occupiedRoleCount(0)` 时，警长总数恰好 = 杀手数 + 1，正是用户要的效果。
- King / 修女与能正常刷新的冰淇莉、静默猎手之间，**唯一的结构差异**是这两个最早加入的角色额外写了 `forceSpawnSettings()` 并在每局单独调用。
- `GameUtils.initializeGame()` 里 `OnGameInitialized` 在 `GameInitializeEvent` 之前触发；后者才执行 `applyRoleChanceFromConfig()`（用配置对象整体替换运行时 `spawnInfo`）与 `autoRoleMaxCount()`（算本局 `ROLE_MAX`）。此前修正挂在 `GameInitializeEvent` / `OnGameStarted`，都太晚。`SRERole.resetStatic()` 位于两者之间，但其 `resetVariables()` 是空实现，早期写入的字段能保留到分配阶段。
- **导致 King / 修女恰好不刷新的旧配置残留**：`getRoundMaxCount()` 里 `enableChance == 0` 是合法值，但 `random.nextInt(0, 10000) > 0` 几乎必然成立，角色整局上限被判为 0。旧 `fixConfigEntry()` 只在 `enableChance < 0` 时恢复，等于没修；较晚加入的冰淇莉等没有历史条目，默认 -1 被修成 7500，所以能刷。

改动清单：

1. `KingProvider.java`：`faction` 恢复 `.vigilanteTeam()`，`occupiedRoleCount` 恢复 `0`；保留 `needPlayerCount(-1)` / `maxPlayerCount(-1)` / `enableChance(7500)` / `defaultMax(1)`。**删除 `forceSpawnSettings()` 及其调用**，注册路径与 `IceCreamLiProvider` 同构。
2. `NunProvider.java`：**删除 `forceSpawnSettings()` 及其调用**；其余参数不变。
3. `FengLiangMod.java`：`applySpawnFix()` / `fixConfigEntry()` 改为七个角色**无条件写入与 v2 定义一致的干净值**（`maxSpawn`、`enableChance`、`minEnabledPlayer=-1`、`maxEnabledPlayer=-1`、清空地图白名单），并按角色传入默认上限，避免误伤「更好的 Dream」沿用上游的 `defaultMaxCount`；配置条目缺失时主动创建。删除 `fixConfigEntryMinimal()` 的遗留思路，七个角色完全同路径。
4. `RoleRuntimeFix.java`：King 的 `Spec` 改回 `(innocent=true, killer=false, vigilanteTeam=true, occupied=0, chance=7500)`；`apply()` 对运行时 `spawnInfo` 同样无条件写干净值（`better_dream` 除外）；`registerEarly()` 新增 `OnGameInitialized.EVENT`（早于上游算本局上限）与 `GameInitializeEvent.EVENT` 双钩子；`unblock()` 只清 `HarpyModLoaderConfig.disabled` 与 `AreasWorldComponent.disabledRoles`（后者额外清 `SRE.SERVER.overworld()`）；新增 `resetRoleMaximumBaseline()`，**仅在早期**把上一局残留的 0 上限抬回 1，避免把本局 75% 概率判定出的 0 强行改成必刷。
5. `zh_cn.json` / `en_us.json`：King 的 description / simple / book.body 改为「警长阵营、不占警长栏位、有 King 的对局警长总数比杀手多 1」。
6. `README.md`：顶部角色清单、King 图鉴文本、King 详细章节的阵营 / 占位数 / 刷新路径说明同步更新。
7. **未改动**：假枪初始物品与商店、`canPickUpRevolver()`、帝王引擎全部机制、其他六个角色的阵营与概率、`BaseSpeedReset` / `PlayerBaseSpeedMixin`、`fengliang.mixins.json`、`build.gradle`、`fabric.mod.json`；没有新增 mixin 或 tick 轮询。
8. 构建：Gradle 9.5.0 `build --no-daemon`，`BUILD SUCCESSFUL`；根目录 `fengliang.jar` 与 `build/libs/fengliang-1.0.0.jar` 同为 159334 字节、SHA-256 `fa42d5b7…`，`unzip -t` 通过。`javap` 核对产物：`KingProvider` 含 `vigilanteTeam()`、`Spec("king")` 参数为 `(true, false, true, 0, 7500)`，产物内 `OnGameInitialized.EVENT` 与 `GameInitializeEvent.EVENT` 双注册、`resetRoleMaximumBaseline` / `clearAreaDisabled` 齐全，源码中已无 `forceSpawnSettings()` 实现；两个语言文件的 King 描述已打包为警长阵营。替换前备份：`C:\Users\Administrator\AppData\Local\Temp\fengliang_patch\fengliang.jar.before-king-vigilante-refresh`。
9. **未执行** Minecraft 实机验证。仍需确认：① King / 修女与冰淇莉一样稳定刷新；② 有 King 的对局实际警长数 = 杀手数 + 1（上游补抽要求 Vigilante 池当时仍有候选，池被抽空时仍可能少一个，属上游行为）；③ 若服务器启用了 `RoleRosterManager` 角色名单且未列入本包角色，仍会被名单拦截，需管理员放行。


### 2026-11-11 · 移植「刻印者」与「胆小鬼」两个角色（路线 B）

用户确认口径：③ 方案 ① + a（挂 `ModEffects.getMoodDrainMultiplier` 实现 san 动态倍率，叠乘后 clamp `[0.5, 2.0]`）；C3 选 b（SRE 无 `BayonetStabC2SPacket`，把刺刀动作近似挂到 `KnifeStabPayload$Receiver` / 匕首刺链）；⑥ 所有新增类放 `com.fengliang.*`、组件 ID 用 `noellesroles:performer`、不碰上游任何文件、避开已被上游占用的 `noellesroles:magician`；动手前先创建 `测试包备份/`。

开工前已创建 `测试包备份/`（15 个顶层条目、121 个文件、35,580,985 字节，内含旧 `fengliang.jar` 与 `build-libs/fengliang-1.0.0.jar`，旧 jar SHA-256 `fa42d5b7…` / 159334 字节）。

1. **备份与注册**：`FengLiangProvider.register()` 追加 `PerformerProvider` / `CowardProvider`；`FengLiangMod.applySpawnFix()` 追加两个 ID（同为 75% / maxSpawn=1 / 无人数门槛）；`RoleRuntimeFix.SPECS` 增加 `inscriber=(false,true,false,1,7500)`（杀手阵营、正常进杀手池）与 `coward=(true,false,false,1,7500)`（平民阵营）。九个角色共用同一套配置写回与刷新拦截清理。
2. **C1 · 状态同步**：新增 `FengLiangComponents` 实现 `EntityComponentInitializer`，注册三个 CCA `AutoSyncedComponent`（`noellesroles:performer` / `noellesroles:coward` / `noellesroles:sedative`，均 `shouldSyncWith` 只同步本人、`RespawnCopyStrategy.NEVER_COPY`）；`fabric.mod.json` 增加 `cardinal-components` entrypoint 与 `custom.cardinal-components` 声明。轨迹帧 / 动作 / 临时背包快照只留服务端内存，不进 NBT。
3. **C2 · 自建网络包**：新增 `PerformerAbilityPayload`（G 键状态机）与 `PerformerSelectTargetC2SPayload`（Shift+G 换目标），由 `FengLiangNetwork` 注册 `PayloadTypeRegistry.playC2S()` 与服务端 receiver；客户端 `FengLiangClient` 复用 `NoellesrolesClient.abilityBind.isDown()` 做边沿检测，**没有新增任何按键**。
4. **C3 · b**：新增 `KnifeStabPayloadMixin`，把一次服务端权威匕首刺请求记录成 `BAYONET_STAB` 语义动作，并保留「命中皮套强制结束播放」判定。新增 `GunShootPayloadMixin`（录制枪击 + 皮套打断 + 射手上下文）、`PerformerInteractionMixin`（只录服务端接受的右键）、`PerformerPacketMixin`（松手 / 空挥 / 切槽 / 对实体右键）、`PlayerAttackMixin`（攻击 + 球棒打断）。
5. **刻印者机制**：`PerformerConstants` / `PerformerStage` / `PerformerRecordedAction`（12 种语义动作）/ `PerformerReplayFrame` / `PerformerPlayerComponent` / `PerformerPlaybackFakePlayer` / `PerformerPlaybackManager` / `PerformerActionExecutor` / `PerformerServerHooks` / `PerformerProvider`。开局 30 秒冷却、录制 30 秒、**播放后 90 秒冷却**、强制打断补偿 50 金币、G 键服务端 4 tick 去抖。拥有 `ShopContent.getDefaultKnifeEntries()` 默认杀手商店。
6. **胆小鬼机制**：`CowardConstants` / `CowardThreatSnapshot`（用 `SREGameWorldComponent.isInnocent` 替代参考源码的 `Faction.CIVILIAN`）/ `CowardPlayerComponent` / `SedativePlayerComponent`（用 `ModEffects.MOOD_DRAIN_IMMUNITY` 替代不存在的 `setMoodDrainProtectionTicks`）/ `CowardGunCooldown` / `CowardProvider`。新增 `MoodDrainMixin`（`@WrapMethod` 挂 `ModEffects.getMoodDrainMultiplier`）、`ItemCooldownsMixin`（缩放全部枪冷却）、客户端 `CowardClientEffects` + `CowardFovMixin` + `CowardCameraMixin`。新增物品 `fengliang:sedative`（`SedativeItem` / `ModItems.SEDATIVE` / 模型 / 贴图 / 中英文词条）。
7. **统一 tick**：新增 `FengLiangRoleTicker`，用 `ServerTickEvents.END_SERVER_TICK` 驱动三个组件与 `PerformerPlaybackManager.tickServer()`；用 `ModdedRoleAssigned` / `ResetPlayerEvent` / `OnGameTrueStarted` / `OnGameEnd` 做角色分配初始化、硬重置与对局结束清场；每秒给刻印者刷一次 actionbar 状态栏。
8. **语言**：`zh_cn.json` / `en_us.json` 新增两角色名称、描述（占位符）、图鉴、消息与 HUD 键，以及 `item.fengliang.sedative`。`fengliang.mixins.json` 新增 7 个 common mixin 与 2 个 client mixin。
9. **与参考源码的取舍（重要）**：参考源码是 Wathe/Yarn + `dev.doctor4t.*` + `org.agmas.noellesroles.registry.*`，本工程是 SRE/Mojang + `io.wifi.starrailexpress.*`；`NoellesRoleRegistry`、`NoellesHudSupport`、`LimitedInventoryScreen`、`GameRecordManager`、`BayonetStabC2SPacket`、`MagicianPlaybackEntity` + renderer / EntityType 均不存在，无法整体挪用。因此按路线 B 重写为等价实现：**皮套改用原版盔甲架 + 皮肤头颅**（无需新增 renderer）、**头像选人改为 Shift+G 循环**（服务端权威解析，不新增按钮 / 界面）、**右下角 HUD 改为 actionbar 状态栏**、**回放事件里 `replay_actor` 身份覆写与时间回溯抑制未移植**。这几处是保真度的已知折损，其余玩法数值按用户确认口径保留。
10. **构建与产物**：Gradle 9.5.0（`gradlew` 指向的 9.6.1 无法下载，改用本机已缓存的 9.5.0 发行版）`compileJava` 与 `build` 均 `BUILD SUCCESSFUL`。根目录 `fengliang.jar` 与 `build/libs/fengliang-1.0.0.jar` 同为 **244895 字节**、SHA-256 `191f3e4b19724faf5d8d79e9f75e071e6db6882499ef18b7d42a5f80da68d303`，`unzip -t` 通过。`javap -v` 抽查产物：新 mixin 的方法描述符已正确重映射为 intermediary（`method_14256` / `method_12066` / `method_3196` 等），枪击 / 匕首包接收器的描述符保持 mod 原名；`fabric.mod.json` 与 `fengliang.mixins.json`、语言文件、模型与贴图均已打包。
11. **未执行** Minecraft 实机验证。需重点确认：① 两个新角色是否与其他七个角色一样正常刷新（尤其是 killer 池 / `RoleRosterManager` 名单）；② 三个新 CCA 组件 ID 与上游登记的组件无冲突；③ G 键边沿检测与上游技能键是否互相干扰；④ 回放皮套的可见性、命中打断与 90 秒冷却；⑤ san 动态倍率与枪冷却 ×0.5 的实际数值。

### 2026-11-12 凌晨 · 刻印者/胆小鬼机制精修 + 镇静试剂改防御药剂范式

依据用户逐条确认的口径（含「先与我确认事项，再动工」「镇静剂不可用直接使用，作用方式类似于防御药剂」），对 11-11 移植版做以下精修并重构建：

1. **刻印者播放冷却 90s → 45s**：`PerformerConstants.PLAYBACK_COOLDOWN_TICKS` 由 `getInTicks(1,30)` 改为 `getInTicks(0,45)`（900 tick）。
2. **胆小鬼职业色**：`CowardProvider.color` 由 `0xFF9BB8D3` 改为 `0xFFD0E88C`（rgb 208,232,140）。
3. **皮套生命值 + 击杀者阵营判定 + 生成对应皮肤尸体**：`PerformerPlaybackManager` 新增 `PUPPET_DISGUISE` 记录伪装名；命中武器时改调 `GameUtils.spawnBodyEntity(victim, attacker, TMMRoles.getRole(PerformerProvider.ID), deathReason)`（mod 特殊死亡，尸体职业显示刻印者、死因显示武器、皮肤套用伪装头颅）。击杀奖励改为按 `!attacker.getUUID().equals(ownerUuid) && !SREGameWorldComponent.isKillerTeamStatic(attacker)` 判定，奖励常量改名为 `PUPET_KILL_REWARD_COINS = 50`（被非本人 / 非杀手同伙击杀皮套时给 50 金币）。三个武器 mixin（`GunShootPayloadMixin`/`KnifeStabPayloadMixin`/`PlayerAttackMixin`）传入 `GameConstants.DeathReasons.GUN_SHOT`/`KNIFE`/`BAT`。
4. **背包内选头像（不新增按键）**：新增客户端 mixin `InventoryPerformerMixin`（`@Mixin(InventoryScreen.class)`，`init` 尾部为刻印者本人在背包界面加一排在线玩家头像按钮，点击发 `PerformerPickTargetC2SPayload`）。**用 `@Invoker("addRenderableWidget")` 调用 `Screen` 超类的 `addRenderableWidget(T)`**（一次调用即把按钮加入 `renderables`/`children`/`narratables` 三张列表，保证可见且可点击）。关键约束：本工程 Loom 配置下 **不能用 `@Shadow` 借 `Screen` 超类的任何成员**（字段或方法都会因 "not located in target class / No refMap loaded" 在客户端初始化崩溃），必须用 `@Invoker` 沿继承链解析；保留 Shift+G 循环作备选。新增 `PerformerPlayerComponent.isPerformer` 标记 + `PerformerProvider.onRoleAssigned` 置位、`PerformerProvider.pickTarget(name)` 按名解析在线玩家设为目标；`fengliang.mixins.json` 的 `client` 数组新增该 mixin。
5. **录制动作范围强行补齐**：`PerformerRecordedAction.Type` 新增 `GRENADE_THROW`/`POISON`/`DOOR_LOCK` 及工厂；`PerformerServerHooks.classifySpecial` 按物品 `descriptionId` 关键字（grenade/poison/lockpick/door_key/key）识别，`recordUse`/`recordUseBlock` 录为对应语义动作；`PerformerActionExecutor` 播放新类型（投掷/毒药→`performUse` 空手，`DOOR_LOCK`→对门方块 `performUse`）。
6. **镇静试剂改为防御药剂范式（不可直接当食物食用）**：移除 `SEDATIVE` 的 `.food()`（保留视觉上归入原版 `food_and_drinks` 标签页——`ModItems.register()` 仍以 `ItemGroupEvents.modifyEntriesEvent(FOOD_TAB)` 手动加入 `SEDATIVE`）。`SedativeItem` 仍用 `UseAnim.DRINK` + 自定义 `use()`/`finishUsingItem()` 的防御药剂范式（右键消耗、饮用后施加镇定效果）。修复误用的 `ItemUtils.startUsingItem` → `player.startUsingItem(hand)`。`PerformerPickTargetC2SPayload` 因 1.21.1 无 `ByteBufCodecs.UUID`，改为只携带 `String targetName`，服务端按名解析。
7. **左轮 cd 减半适用范围**：`CowardGunCooldown.scale()` 改为先判 `SEDATIVE.isActive()` 叠乘 `0.5`，再判 `CowardProvider.isActive()` 叠乘 `0.5`，两者独立可叠加（合计 ×0.25）。
8. **胆小鬼饮用直接解除恐惧**：`SedativePlayerComponent.start()` 与 `CowardPlayerComponent.tick()` 在镇定生效时强制 `removeEffect(ModEffects.TREMBLE)`（含手持左轮抖动/心跳抑制）。`CowardThreatSnapshot.collect()` 开头若 `hasEffect(ModEffects.SAFE_TIME)` 直接返回（安全时间内不检测恐惧）。
9. **最终角色描述文本**：`zh_cn.json`/`en_us.json` 写入用户提供的胆小鬼 / 刻印者完整中文描述（含 rgb 职业色、阵营、被动/主动、商店、镇定试剂机制、皮套尸体规则、45s 冷却等），替换此前占位符。
10. **编译与产物**：Gradle 9.5.0 `compileJava` 与 `build` 均 `BUILD SUCCESSFUL`（含 `remapJar`）。修复 `InventoryPerformerMixin` 编译错误：`Minecraft.level` 是字段非方法；payload 构造器只收 `String`；`addRenderableWidget`/`addWidget` 为 protected，改用 `@Shadow` 借用受保护列表字段（仅 unchecked 警告）。根目录 `fengliang.jar` 与 `build/libs/fengliang-1.0.0.jar` 同为 **253159 字节**、SHA-256 `ae23fe536396eedc3b75c3cde2fb4d0dd55f344b7c304c8d588d4a92f3ba0da2`，`unzip -t` 通过。旧根 jar 已备份至 `测试包备份/fengliang_20261112_000129.jar`。
11. **未执行** Minecraft 实机验证。新增待确认项：⑥ 背包界面头像按钮是否正常渲染/点击并切换皮套伪装；⑦ 镇静试剂右键消耗范式（非食用）与商店「托盘」取用是否一致；⑧ 皮套被武器击杀是否正确生成 mod 特殊死亡尸体（职业=刻印者、死因=武器、皮肤=伪装）并触发阵营奖励；⑨ 45s 播放冷却与 50 金币补偿。
12. **每 tick 检查降频**：胆小鬼威胁感知 `CowardThreatSnapshot.collect()` 原每 tick 扫描半径 15 内所有玩家，改为按 `CowardConstants.THREAT_SAMPLE_INTERVAL_TICKS`（=4，即 5Hz，用户确认）采样、其余 tick 复用缓存（`CowardPlayerComponent` 新增 `cachedThreat` / `threatSampleCooldown`，`reset()` 同步归零）。san 倍率/心跳间隔均为秒级概念，5Hz 无感且开销降为 1/4。回放帧推进、心跳脉冲计时、各倒计时、状态栏/同步（已每 5/20 tick）保持每 tick/已降频；刻印者录制 `captureFrame()` 经用户确认**保持每 tick**（动作按 `recordedTicks` 逐 tick 索引，降采样会让帧序号与动作错位、播放时长错乱，有正确性风险）。

### 2026-11-12 晚 · 客户端崩溃修复（InventoryPerformerMixin，两次迭代）

依据错误报告 `错误报告-2026-11-12_18.28.24/`（`latest.log` / `游戏崩溃前的输出.txt`，PCL 启动器加载 206 mod 后客户端初始化阶段崩溃）修复。**该 mixin 经历两次崩溃迭代，根因相同：**

1. **崩溃现象（两次一致）**：`Fabric Loader` 报 `Mixin transformation of net.minecraft.class_490 failed`（`class_490` = `InventoryScreen`）。第一次报 `@Shadow field field_33816 was not located ...`（我改后用 `0d1b838d…` 重建）；用户实测仍崩，第二次报 `@Shadow method method_37063(Lnet/minecraft/class_364;)Lnet/minecraft/class_364; was not located in the target class net.minecraft.class_490. No refMap loaded.`（`method_37063` = `addRenderableWidget`）。整个 mod 在客户端初始化即崩溃、游戏无法启动。
2. **真正根因**：本工程 Loom 配置（`useLegacyMixinAp=false`，无 refMap）下，mixin 的 `@Shadow` **只能解析「目标类自身」的成员**；凡是定义在 `Screen` 超类里的成员（无论是 `renderables` 字段，还是 `addRenderableWidget` 方法），Mixin 都只在 `InventoryScreen`(class_490) 自身查找 → 找不到 → 报 "not located / No refMap loaded"。`field_33816` 与 `method_37063` 两次失败是**同一系统性限制**，不是字段/方法的选择问题。与之对照：本项目另两个 mixin（`CowardCameraMixin`、`SREPlayerTaskComponentMixin`）shadow 的目标是**各自目标类自身**的方法，故正常。
3. **正确修复（`0d1b838d…` 仍崩后，最终用 `08436499…`）**：**弃用 `@Shadow`，改用 `@Invoker("addRenderableWidget")`**。`@Invoker` 不像 `@Shadow` 要求成员必须落在目标类，而是生成一条直接 `INVOKEVIRTUAL` 调用并沿继承链解析超类方法（这正是调用「继承自超类的 protected 方法」的标准做法），不受 "not located in target class" 限制。声明采用擦除后签名 `public abstract GuiEventListener fengliang$addRenderableWidget(GuiEventListener widget);`（与字节码描述符 `(GuiEventListener)GuiEventListener` 一致），按钮 `Button` 满足 `GuiEventListener`，一次调用即把按钮加入 `renderables`/`children`/`narratables` 三张列表（可见且可点击）。注入点仍为 `InventoryScreen.init` 尾部（目标类自身方法，可靠触发），保留 Shift+G 循环作备选。
4. **构建与产物**：Gradle 9.5.0 `compileJava` 与 `build` 均 `BUILD SUCCESSFUL`。最终根目录 `fengliang.jar`（= `build/libs/fengliang-1.0.0.jar`）SHA-256 `08436499db6a28e13223f19198d4176dfb097ff4a8f3ff87a078b42d207207ab`，`unzip -t` 通过，含修复后的 `InventoryPerformerMixin.class`。历史备份：`0d1b838d…`（@Shadow 方法版，仍崩）`测试包备份/fengliang_20261112_191227.jar` 实为 `9ffbcb45…` 误标、`fengliang_20261112_194149.jar`（`9ffbcb45…` 降频版）；`0d1b838d…` 备份为 `测试包备份/fengliang_20261112_194149.jar` 之后的版本——请以 SHA 为准。
5. **未执行** Minecraft 实机验证（无运行环境）。@Invoker 调用超类方法属标准用法，理论上可解决；建议进游戏确认：刻印者本人打开背包界面是否出现一排在线玩家头像按钮、点击后皮套伪装是否切换。若仍崩，退路为移除该 mixin、改用「按键打开独立选择界面 + Shift+G 循环」方案。

### 2026-11-12 晚 · 刻印者英文 id 更名（inscriber → performer）

按用户指令把刻印者（原 id `noellesroles:inscriber`）的英文技术 id 改为 `noellesroles:performer`：

1. **角色 id**：`PerformerProvider.KEY` / `PerformerProvider.ID`（`RoleKey.of(MOD_ID,"performer")`、`ResourceLocation.fromNamespaceAndPath(MOD_ID,"performer")`，`MOD_ID=noellesroles`）；`RoleRuntimeFix` 的 `id("inscriber")` → `id("performer")`（与角色 id 同一命名空间，spec 能对上）。
2. **CCA 组件 id**：`FengLiangComponents.PERFORMER` 注册与 `fabric.mod.json` 的 `custom.cardinal-components` 声明均由 `noellesroles:inscriber` → `noellesroles:performer`。
3. **语言键前缀**：`zh_cn.json` / `en_us.json` 中 `fengliang.inscriber.*`（role / book / message / hud 共 17 个键）整体重命名为 `fengliang.performer.*`，值（显示名「刻印者」/「Performer」与全部描述文本）保持不变；`PerformerProvider` 与 `PerformerPlaybackManager` 内对应的字符串字面量同步替换。
4. **未改动**：Java 类名（`PerformerProvider` 等）、网络包 id（`fengliang:inscriber_ability` / `inscriber_select_target` / `inscriber_pick_target`）、实体 tag `fengliang_inscriber_playback`，以及显示名「刻印者 / Performer」。这些不是角色 id；如希望彻底统一可再单独处理。
5. **构建与产物**：Gradle 9.5.0 `build` `BUILD SUCCESSFUL`。根目录 `fengliang.jar`（= `build/libs/fengliang-1.0.0.jar`）SHA-256 `5d68d5584789bbf12b94558c6ea401486ead3fb625b1806a9888bcdadd8fde3b`，`unzip -t` 通过。旧根 jar 已备份 `测试包备份/fengliang_20261112_194924.jar`。

### 2026-11-12 晚 · 刻印者显示名与描述更名（刻印者/Performer → 表演者/Performer）

用户在本节第 4 点「显示名保持不变」的基础上，进一步要求把**显示名与描述文本**也一并改为「表演者 / Performer」：

1. **中文显示名**：`role.fengliang.performer`（角色名）、`book.fengliang.performer.title`（书名）、`hud.fengliang.performer.status`（状态栏）三处 `"刻印者"` → `"表演者"`。
2. **英文显示名**：`role.fengliang.performer`、`book.fengliang.performer.title`、`hud.fengliang.performer.status` 三处 `"Performer"` → `"Performer"`。
3. **描述 / 目标 / 书页文本**（`role.fengliang.performer.description`、`objectives`、`book.fengliang.performer.body`，zh 与 en 同一段中文正文）：做四处精确替换 `职业：刻印者→职业：表演者`、`沿着刻印者所作→沿着表演者所作`、`给予刻印者→给予表演者`、`职业显示刻印者→职业显示表演者`；**末句「……奖励50金币给刻印者」按用户给定原文保留「刻印者」未改**（如需统一为「给表演者」可再单独处理）。
4. **未改动**：Java 类名（`PerformerProvider` 等）、CCA 组件 id `noellesroles:performer`、网络包 id（`fengliang:inscriber_ability` 等）、实体 tag `fengliang_inscriber_playback`；这些不是显示名/描述，维持不变。
5. **构建与产物**：Gradle 9.5.0 `build` `BUILD SUCCESSFUL`。根目录 `fengliang.jar`（= `build/libs/fengliang-1.0.0.jar`）SHA-256 `389d158df804adc8f24029a0389197c3a3bb22bf1ca806b6cfa0baa1d9fe2a1b`，`unzip -t` 通过。旧根 jar 已备份 `测试包备份/fengliang_20261112_195424.jar`。

### 2026-11-12 晚 · 统一残留 inscriber 标识符（描述末句 + 网络包 id + 实体 tag）

用户指令「进行统一」，把前两节标记为「如需彻底统一可再单独处理」的残留标识符一并改为 performer，使角色在玩家可见文本与内部 id 上完全一致：

1. **描述末句**：`zh_cn.json` / `en_us.json` 的 `role.fengliang.performer.description` / `objectives` / `book.fengliang.performer.body` 三处「……奖励50金币给刻印者」→「……奖励50金币给表演者」（replace_all）。
2. **网络包 id 字面量**（仅改字符串字面量，Java 类名与 `.ID` 字段名不变）：`PerformerAbilityPayload.ID` `fengliang:inscriber_ability` → `fengliang:performer_ability`；`PerformerSelectTargetC2SPayload.ID` `fengliang:inscriber_select_target` → `fengliang:performer_select_target`；`PerformerPickTargetC2SPayload.ID` `fengliang:inscriber_pick_target` → `fengliang:performer_pick_target`。
3. **实体 tag 字面量**：`PerformerConstants.PUPPET_TAG` `fengliang_inscriber_playback` → `fengliang_performer_playback`（仅改字符串字面量，常量名不变）。
4. **维持不变**：Java 类名（`PerformerProvider` / `PerformerAbilityPayload` 等）、`fengliang.mixins.json` 中的 mixin 条目名、`fabric.mod.json` 的 `custom.cardinal-components` 声明（已是 `noellesroles:performer`）、语言键前缀 `fengliang.performer.*`、显示名「表演者 / Performer」。
5. **构建与产物**：Gradle 9.5.0 `build` `BUILD SUCCESSFUL`。根目录 `fengliang.jar`（= `build/libs/fengliang-1.0.0.jar`）258470 字节，SHA-256 `32a8e22ea148fee3964ae08c161944fb113c2c59dff2f970f81c733c82cb7339`，`unzip -t` 通过。新包备份 `测试包备份/fengliang_20261112_2007.jar`。

### 2026-11-12 晚 · 源码注释「刻印者」统一为「表演者」

用户追加指令「注释也一并改为表演者」：

1. 把 `src/main/java` 下全部 18 个文件中 Javadoc / `//` 注释里残留的「刻印者」统一替换为「表演者」（等长 3 字替换，行号不变）。`{@link PerformerActionExecutor}` 等 **Java 类名**引用（英文 `Performer*`）不动，仅改中文注释文字。
2. 校验：`grep -r "刻印者" src/main/java` 已无匹配。
3. **构建与产物**：Gradle 9.5.0 `build` `BUILD SUCCESSFUL`；注释不进字节码，类文件功能不变，jar 哈希仅因条目时间戳/注释文本变动为 `03933902cbe6151e0505868c4a6cd27ffd073c4595327846e0d8d51e3d3a28c6`（与上一版 `32a8e22e…` 类内容一致）。新包备份 `测试包备份/fengliang_20261112_2012.jar`。

### 2026-11-12 晚 · Java 类名 Inscriber* → Performer*

用户追加指令「Java 类名也改为performer」：把此前一直保留的 `Inscriber*` 实现类统一更名为 `Performer*`，使代码与玩家可见名称完全一致。

1. **重命名 16 个类（文件 + 声明 + 全部引用）**：`InscriberProvider→PerformerProvider`、`InscriberPlayerComponent→PerformerPlayerComponent`、`InscriberActionExecutor→PerformerActionExecutor`、`InscriberPlaybackFakePlayer→PerformerPlaybackFakePlayer`、`InscriberConstants→PerformerConstants`、`InscriberPlaybackManager→PerformerPlaybackManager`、`InscriberReplayFrame→PerformerReplayFrame`、`InscriberRecordedAction→PerformerRecordedAction`、`InscriberStage→PerformerStage`、`InscriberServerHooks→PerformerServerHooks`、`InscriberAbilityPayload/InscriberSelectTargetC2SPayload/InscriberPickTargetC2SPayload→Performer*`、`InscriberInteractionMixin/InscriberPacketMixin/InventoryInscriberMixin→Performer*`（含 `mixin/client` 子包）。
2. **关联标识符同步**：`FengLiangComponents.INSCRIBER` 字段（含 `getOrCreate`、注册、`getNullable` 全部引用）改为 `PERFORMER`；`InscriberPlayerComponent.isInscriber` 字段/方法 → `isPerformer`；NBT 持久化键 `"isInscriber"` → `"isPerformer"`；回放假玩家 `GameProfile` 标签 `"[InscriberReplay] "` → `"[PerformerReplay] "`。`fengliang.mixins.json` 三项条目同步更名。
3. **未改**：包名 `com.fengliang`（不变）、CCA 组件 id `noellesroles:performer`（早已是 performer）、网络包 id `fengliang:performer_*`（上一轮已改）、实体 tag `fengliang_performer_playback`（上一轮已改）、语言键 `fengliang.performer.*`、显示名「表演者 / Performer」。
4. **校验**：`grep -rn "Inscriber\|INSCRIBER" src/main` 已无匹配；`unzip -l fengliang.jar | grep -i inscriber` 无旧类残留。
5. **构建与产物**：Gradle 9.5.0 `clean build` `BUILD SUCCESSFUL`；根目录 `fengliang.jar`（= `build/libs/fengliang-1.0.0.jar`）SHA-256 `72446e61f763d0c4d8d2aff0e446845ef55ed909ab20c5c20169c600d4d45a30`，`unzip -t` 通过。新包备份 `测试包备份/fengliang_20261112_2020.jar`。README 实现章节标题「刻印者 / Inscriber」已改为「表演者 / Performer」。（此前各节中「Java 类名未改动」的声明，至此均已被本步推翻。）

### 2026-11-12 晚 · jar 内残留 inscriber/刻印者 彻底清零

用户复查要求 fengliang.jar 内不得再出现「刻印者」与 `inscriber`。二次全量扫描（解包 jar 逐文件 + 二进制级 grep）发现两类残留并修复：

1. **源码内小写 `inscriber`/`inscriberRole` 标识符未替换**（此前仅做大小写敏感替换 `Inscriber→Performer`/`INSCRIBER→PERFORMER`，漏掉小写）：
   - `FengLiangRoleTicker.java`：局部变量 `inscriber`（`PerformerPlayerComponent`）→ `performer`；
   - `PerformerPlaybackManager.java`：局部变量 `inscriberRole`（`SRERole`）→ `performerRole`；
   - `PerformerProvider.java`：字段 `inscriberRole` 及其全部引用 → `performerRole`。
   这些被编译进 `.class`，是 jar 内 `inscriber` 的真实来源。
2. **开发者 README 被打包进 jar**：`build.gradle` 的 `jar { from("README.md") }` 把含历史变更记录的 README 打进成品，其中包含历史「刻印者」「inscriber」字样。改为**不再把 README 打进 mod jar**（保留仓库内 README 真实历史，避免改历史名造成时间线错乱）。

**校验（修复后）**：解包 jar 后 `grep -rl "刻印者"` 与 `grep -ril "inscriber"` 均无匹配；二进制级 `grep -rao -i inscriber fengliang.jar` 无输出；`unzip -l | grep readme` 已无 README.md。jar 体积由 ~258KB 降至 227124 字节（原 README 约占 30KB）。

3. **构建与产物**：Gradle 9.5.0 `clean build` `BUILD SUCCESSFUL`；根目录 `fengliang.jar`（= `build/libs/fengliang-1.0.0.jar`）= **227124 字节**，SHA-256 `d436b4dad521786fdbd888ed6a7ad85d3d45713c88b23e707d87d1a8e545535c`，`unzip -t` 通过。新包备份 `测试包备份/fengliang_20261112_2030.jar`。

> 说明：仓库内 `README.md` 的历史变更记录仍保留原始「刻印者 / Inscriber」字样（作为真实时间线），但**不再随 mod jar 分发**，故成品内已无任何旧角色名。

---

### 2026-11-12 20:53 · 修复客户端启动崩溃：`@Invoker` 必须落在方法声明所在的类

**现象**：错误报告 `错误报告-2026-11-12_18.28.24`（客户端在 `Main.main(239)` 阶段崩溃，无法进入标题界面）。

```
Mixin apply for mod noellesroles failed fengliang.mixins.json:client.InventoryPerformerMixin
  -> net.minecraft.class_490: InvalidAccessorException
No candidates were found matching method_37063(Lnet/minecraft/class_364;)Lnet/minecraft/class_364;
  in net/minecraft/class_490 for ...@Invoker[METHOD_PROXY]::fengliang$addRenderableWidget(...)
```

**根因**：`class_490` 是 `InventoryScreen`，而 `addRenderableWidget`（`method_37063`）实际声明在它的祖父类 `class_437`（`Screen`）里。Mixin 的 `@Invoker` / `@Shadow` **只解析「目标类自身声明」的成员，不沿继承链向上找**，所以"把 `@Invoker` 写在 InventoryScreen 的 mixin 里就能调超类方法"这个假设是错的——它编译能过（注解校验宽松），但运行时 APPLY 阶段直接抛 `InvalidAccessorException` 并中断客户端启动。上一版（`d436b4da…`）正是这个错。

**修复**：把 invoker 挪到「方法真正声明所在的类」上，用例新增一个接口 mixin：

- 新增 `src/main/java/com/fengliang/mixin/client/ScreenPerformerInvoker.java`
  ```java
  @Mixin(Screen.class)
  public interface ScreenPerformerInvoker {
      @Invoker("addRenderableWidget")
      GuiEventListener fengliang$addRenderableWidget(GuiEventListener widget);
  }
  ```
- `InventoryPerformerMixin` 删除原有的 `@Invoker` 声明，改为
  `((ScreenPerformerInvoker) (Object) this).fengliang$addRenderableWidget(button)`
  （InventoryScreen 是 Screen 的子类，mixin 把该接口织入 Screen 后造型必然成立）。
- `fengliang.mixins.json` 的 `client` 列表新增 `client.ScreenPerformerInvoker`。

**静态验证（不依赖实机）**：对成品 jar 内的 `ScreenPerformerInvoker` 做 `javap -v`，常量池为
`@Mixin(value = class_437)`、`@Invoker(value = "method_37063")`、描述符 `(Lclass_364;)Lclass_364;`；
而 `class_437` 的 `javap` 结果显示它确实以完全相同描述符声明了 `protected <T extends class_364 & class_4068 & class_6379> T method_37063(T)`。三者对齐，运行时必命中。

**顺带排查其它 mixin 是否有同类隐患**（全部通过）：
- `CowardCameraMixin` 的 5 个 `@Shadow`（`setup`/`setRotation`/`setPosition(Vec3)`/`getPosition`/`getXRot`/`getYRot`）经映射表核对，`method_19321/19322/19325/19326/19329/19330` 全部声明在 `Camera`（`class_4184`）自身。
- `SREPlayerTaskComponentMixin` 的 `@Shadow getPlayer()` 在 `SREPlayerTaskComponent` 自身声明（`javap` 已确认）。
- 全工程仅此一处 `@Invoker`；其余 mixin 只用 `@Inject`/`@Redirect`/`@ModifyVariable`。

**构建与产物**：Gradle 9.5.0 `clean build` `BUILD SUCCESSFUL`；根目录 `fengliang.jar`（= `build/libs/fengliang-1.0.0.jar`）= **227663 字节**，SHA-256 `f2d3e01517b4ce74013ed1cf384606681d2cce1026bfd0ca919ac73142151867`，`unzip -t` 通过。新包备份 `测试包备份/fengliang_20261112_2055.jar`。jar 内 `刻印者` / `inscriber`（任意大小写）仍为零残留。

**未实机验证**：本次修复基于报错栈与字节码描述符的静态对齐，仍需进游戏确认能进入标题界面并开局。

---

### 2026-11-12 21:20 · 修复服务端 tick 崩溃：`@WrapMethod` 漏转发参数

**现象**：错误报告 `错误报告-2026-11-12_18.28.24` 更新后（21:10–21:17 那局）。客户端已能正常进游戏、19 人开局也成功（`Registered ADD role noellesroles:performer / coward` 均出现），但开局约 30 秒后服务端抛异常并关服，最后看门狗报 `A single server tick took 60.00 seconds`：

```
[Server thread/ERROR]: Encountered an unexpected exception
net.minecraft.class_148: Ticking entity
Caused by: IncorrectArgumentCountException: Incorrect number of arguments passed to Operation::call!
  Expected 1 but got 0. Expected types were [net.minecraft.class_1309], actual types were [].
    at ModEffects.wrapMethod$cfm000$noellesroles$fengliang$cowardSanMultiplier(ModEffects.java:1325)
    at ModEffects.getMoodDrainMultiplier(ModEffects.java)
    at SREPlayerMoodComponent.serverTick(SREPlayerMoodComponent.java:195)
```

**根因**：`MoodDrainMixin` 用 MixinExtras 的 `@WrapMethod` 包裹 `ModEffects.getMoodDrainMultiplier(LivingEntity)`，处理函数里写成了 `original.call()`——**漏传被包裹方法的实参**。MixinExtras 在运行时会校验 `Operation::call` 的实参个数与类型，`getMoodDrainMultiplier` 形参为 1 个 `LivingEntity`（`class_1309`），实参 0 个 → 每次调用都抛 `IncorrectArgumentCountException`；因为它跑在 `SREPlayerMoodComponent.serverTick()` 里，异常直接把整个 tick 打崩，服务端随即关服（后续 60 秒 watchdog 是关服阶段卡住的连带结果，非独立问题）。

由于 `original.call(...)` 是处理函数的第一句，**所有玩家**（不只是胆小鬼）每 tick 都会触发，因此这局必崩。

**修复**：`original.call()` → `original.call(entity)`（`src/main/java/com/fengliang/mixin/MoodDrainMixin.java`），并在该处加注释说明「@WrapMethod 必须原样转发被包裹方法的实参」这一坑。

**同类排查**：全工程 4 处 MixinExtras 包装，其余 3 处参数正确——
- `PlayerBaseSpeedMixin`：`getSpeed()F` 是 0 参，`original.call()` 正确；
- `ItemCooldownsMixin`：`addCooldown(Item,int)`，`original.call(item, ticks)` 正确；
- `CowardFovMixin`：`getFov(Camera,float,boolean)`，`original.call(camera, partialTick, useFovSetting)` 正确。

**静态验证**：成品 jar 内对 `MoodDrainMixin` 做 `javap -c`，处理函数字节码为
`aload_1(Operation) → iconst_1 → anewarray Object → dup → iconst_0 → aload_0(LivingEntity) → aastore → Operation.call([Object])`，即恰好转发 1 个实参，与 `Expected types [class_1309]` 一致。

**构建与产物**：Gradle 9.5.0 `clean build` `BUILD SUCCESSFUL`；根目录 `fengliang.jar`（= `build/libs/fengliang-1.0.0.jar`）= **227668 字节**，SHA-256 `d086cdf9310a2ddff028c4a3f41280fa55ed837af70f4c523a7cedb131c4cfc0`，`unzip -t` 通过。新包备份 `测试包备份/fengliang_20261112_2125.jar`。

**下一步待验证**：进游戏开局后观察服务端 tick 是否稳定、胆小鬼的 san 倍率是否随威胁变化、以及关服流程是否还会卡 60 秒。

---

### 2026-11-12 22:58 · 皮套改用上游玩家模型实体，头顶不再显示名字

**反馈**：表演者的皮套不生效、看不到人物模型，而且头顶显示玩家 ID。

**根因**：
1. `PerformerPlaybackManager.ActivePlayback.create()` 里 `puppet.setInvisible(true)`——皮套是个**隐形**盔甲架，客户端只渲染它的装备层，所以只看到一个悬空的皮肤头颅，没有身体。
2. 同时 `setCustomName(Component.literal(name))` + `setCustomNameVisible(true)`，即头顶那串玩家 ID。

**修复**：把皮套从「隐形盔甲架 + 伪造皮肤头颅」换成上游现成的玩家模型实体 `ModEntities.PUPPETEER_BODY`（`org.agmas.noellesroles.content.entity.PuppeteerBodyEntity`）：

- 它自带 `PuppeteerBodyEntityRenderer`，用**正版玩家模型**（`TMMModelLayers.PLAYER_BODY` / `PLAYER_BODY_SLIM`）绘制，皮肤按 `getOwnerUuid()` 在客户端经 `ClientSkinCache` 解析；
- 它的 `renderNameTag` 被上游覆写成直接 `return`，天然没有头顶名字；
- `setPersistenceRequired()` 会让它的 `tick()` 在 `super.tick()` 之后立刻返回，不会被它自身的生命周期（`MAX_LIFETIME`）/ 主人逻辑干扰回放；
- 保留 `PUPPET_TAG`、`setNoGravity(true)`、逐帧位姿/装备同步；额外 `setInvulnerable(true)`，皮套只由本模组的武器命中逻辑结算。
- 皮肤来源：`setOwner(伪装玩家)` 会写入 `skinProfile` 并同步 `OWNER_UUID`；目标玩家离线时退回 `setOwner(表演者本人)`，避免默认皮肤。
- **去掉伪造皮肤头颅**：`PerformerReplayFrame.syncVisibleEquipmentTo()` 改为 `(LivingEntity)`，HEAD 槽改回录制时真正戴着的头盔（`armor[3]`），不再塞 `PLAYER_HEAD`。

**额外修补（这次的隐藏坑）**：上游 `RoleNameRenderer.renderHud()` 会给 `PuppeteerBodyEntity` **单独绘制头顶玩家名**（`getOwnerUuid()` → `SREClientUtils.getPlayerNameByUid`）。换成该实体后名字会重新冒出来，因此客户端在 `OnRenderRoleName.RENDER_PUPPETEER` 上注册监听：对本模组打了 `PUPPET_TAG` 的皮套返回 `TrueFalseResult.FALSE`（跳过绘制），其它角色（如提线木偶）的皮套返回 `PASS`，不受影响。

**改动文件**：`PerformerPlaybackManager`（皮套类型与创建逻辑）、`PerformerReplayFrame`（装备同步）、`PerformerActionExecutor` / `PerformerServerHooks`（类型由 `ArmorStand` 改为 `PuppeteerBodyEntity`）、`client/FengLiangClient`（事件拦截）。

**已知限制**：上游 `PuppeteerBodyEntityRenderer` 没有加 `ItemInHandLayer` / `HumanoidArmorLayer`，所以皮套**手上武器与身上盔甲不会绘制**（数据已同步到实体）。若需要连武器/盔甲一起显示，需自建同类渲染器补这两层。

**构建与产物**：Gradle 9.5.0 `clean build` `BUILD SUCCESSFUL`；根目录 `fengliang.jar`（= `build/libs/fengliang-1.0.0.jar`）= **228274 字节**，SHA-256 `ff0df753180031462d89206b1bf81417982556cae0cc7281fb72472127090aab`，`unzip -t` 通过。新包备份 `测试包备份/fengliang_20261112_2258.jar`。静态校验：成品 jar 内已无任何 `ArmorStand` 引用，`PuppeteerBodyEntity` 出现在 `PerformerPlaybackManager` / `PerformerActionExecutor` / `PerformerServerHooks` / `client.FengLiangClient` 中。

**未实机验证**：仍需进游戏确认皮套是否显示为伪装玩家的人形模型、头顶无字，以及被武器击杀后仍能生成对应皮肤的尸体。

---

### 2026-11-13 · 背包头像、三行 HUD、单次录像、皮套手持物与肢体动作

**反馈**：背包里没有出现选择玩家头像；要求 HUD 换成三行；要求录制时的手臂/腿部动作与播放一致；要求皮套手里显示刀 / 左轮 / 手榴弹 / 球棒且对应动作能击杀；要求一份录像只能播放一次。

#### 1. 背包头像为什么没出现（根因 + 修复）

旧版 `InventoryPerformerMixin` 用 `FengLiangComponents.PERFORMER.get(player).isPerformer` 做门槛。该字段只在 `ModdedRoleAssigned` 事件里由服务端写入并靠 CCA `AutoSyncedComponent` 同步；同步包未及时到达 / 事件口径变化时客户端一直是 false，整排按钮就被 `return` 掉了。而且旧版画的是**文字按钮**，不是"头像"。

- 新增 `PerformerStatusS2CPayload`（S2C）+ `PerformerStatusSync`：由服务端每 10 tick 给所有在线玩家权威下发「是否表演者 / 目标名 / 冷却 / 录制倒计时 / 播放倒计时 / 是否有可播放录像 / 在线玩家名单」。含非表演者，角色结束时客户端能立刻清状态。
- 新增 `client.PerformerClientState` 缓存；背包界面与 HUD 都只读它，不再依赖 CCA 同步时机。
- 新增 `client.PerformerHeadButton`：每个在线玩家一枚**皮肤头颅头像**（64×64 皮肤贴图的脸层 + 帽子层）+ 玩家名，当前目标用绿框标出；点击发 `PerformerPickTargetC2SPayload`。5 列网格排布，标题行注明"录像目标（点玩家头像更换）"。

#### 2. 屏幕下方三行 HUD

新增 `client.PerformerHud`（Fabric `HudRenderCallback`），取代原先每秒一次的 actionbar 单行 `PerformerProvider.tickStatus()`：

| 行 | 内容 |
|---|---|
| 1 | `录像已准备`；冷却未好时 `录像还剩 N 秒准备完毕` |
| 2 | 录制中 `录像剩余时间 N 秒`；有可播放录像 `已经可以播放录像`；播放中 `录像还剩 N 秒播放完毕` |
| 3 | `录像目标 <玩家名>`（背包点头像可改） |

> 三行文字目前内置中文（未走 lang 文件），如需英文版可再补键。

#### 3. 一份录像只能播放一次 + G 键优先级

- `startPlayback()` 改为返回 `boolean`；成功后立刻 `component.consumeRecording()` 清掉帧与动作（`ActivePlayback` 已拷走自己的副本），下次按 G 不会再取出同一份录像。
- `handleAbility()` 优先级：录制中 → 提前结束录制；播放中 → 提前结束播放；**有未播放录像 → 第一次按 G 先播放**；无录像且 CD 已好 → 新一轮录制。
- 判定"有未播放录像"新增 `component.hasUnplayedFrames()`，连同 `isReadyPlayback()` / `READY` 缓存一起判断。

#### 4. 皮套手持物与肢体动作

- **手持物**：上游 `PuppeteerBodyEntityRenderer` 覆写了 `render` 且没有 `addLayer(ItemInHandLayer)`，装备层永远不会被调用。新增 `client.PuppeteerBodyRenderMixin`，在该 `render` 的 TAIL 对本模组打了 `PUPPET_TAG` 的皮套直接画主手物品（`ItemRenderer.renderStatic` + `THIRD_PERSON_RIGHT_HAND`）。皮套每帧的 MAINHAND 来自录制时的背包快照，因此会显示为 `trainmurdermystery:knife` / `revolver` / `grenade` / `bat`（上游 `TMMItems` 已确认这四个 id 真实存在）。
- **手臂**：`ActivePlayback.tickAndShouldFinish()` 对每个录制动作调 `puppet.swing(hand, true)`，服务端广播原版动画包，客户端 `getAttackAnim` 驱动摆臂；覆盖 ATTACK / SWING / USE / GUN_SHOOT / KNIFE_STAB / GRENADE_THROW 等。
- **腿部**：上游 `doRender` 读的是 `entity.walkAnimation.speed(partialTick)` / `position(partialTick)`，而皮套是逐帧 `setPos` 搬过去的，客户端不会自己推进该状态。同一 mixin 在 `render` 的 HEAD 按「本客户端 tick 内观察到的位移」调 `walkAnimation.update(speed, 0.4F)`，每 tick 只推进一次。
- **击杀落地**：
  - 刀：录制时右键举刀蓄力、松手 `RELEASE_USE_ITEM` ≥10 tick → `performStab`（`DeathReasons.KNIFE`）。
  - 左轮：`GUN_SHOOT` → `performGunShoot`，沿录制视角 20 格内找目标（`DeathReasons.GUN_SHOT`）。
  - 球棒：`ATTACK` 且手持 `TMMItems.BAT` → `GameUtils.killPlayer`（`DeathReasons.BAT`）。
  - 手榴弹：新增 `performGrenadeThrow`，把原来"只走通用右键"的 `GRENADE_THROW` 改成沿视线 6 格落点、半径 4 格的爆炸结算（`DeathReasons.GRENADE`），并纳入同 tick 击杀去重。
  - 上述四件物品都会通过 `PerformerReplayFrame.syncVisibleEquipmentTo()` 同步到皮套实体槽位。

**新增/修改文件**：`network/PerformerStatusS2CPayload`、`PerformerStatusSync`、`client/PerformerClientState`、`client/PerformerHud`、`client/PerformerHeadButton`、`mixin/client/PuppeteerBodyRenderMixin`（新增）；`mixin/client/InventoryPerformerMixin`（重写）、`client/FengLiangClient`、`FengLiangNetwork`、`FengLiangRoleTicker`、`PerformerProvider`、`PerformerPlaybackManager`、`PerformerPlayerComponent`、`PerformerActionExecutor`、`fengliang.mixins.json`（修改）。

**构建与产物**：Gradle 9.5.0 `clean build` `BUILD SUCCESSFUL`；根目录 `fengliang.jar` = **242332 字节**，SHA-256 `86ece8047df2f1cc80fd87de3d551a5f140233cf81b7a92e9e1e19958fba7f95`，`unzip -t` 通过。新包备份 `测试包备份/fengliang_20261113_1318.jar`。静态校验：`fengliang.mixins.json` client 列表含 `client.PuppeteerBodyRenderMixin`；成品内两个 `@Inject(method=["render"], at=HEAD/TAIL)` 的处理函数参数已正确重映射为 `class_4587/class_4597`；新增 6 个类均在 jar 内；`刻印者` / `inscriber` 仍零残留。

**口径说明（如需调整请告知）**：
1. "录像目标"按**皮套伪装身份（被点选的玩家）**理解，不是表演者本人。
2. "录像正在播放时按 G"仍保留为**提前结束播放**（与角色描述"也可以提前结束播放"一致），而不是立刻开新一轮录制。
3. 手榴弹用服务端落点范围结算，没有生成真正飞行的手榴弹实体（SRE 未暴露可直接投掷的服务端 API）。

**未实机验证**：需进游戏确认头像行可见可点、三行 HUD 位置合适、录像只播一次、皮套手持物与摆臂/迈腿可见、四种武器的回放击杀生效。

## 2026-11-13 下午 · 镇静剂改为托盘下毒；表演者武器回放与背包头像修复

### 1. 镇静试剂：不能直接饮用，只能下到食物拼盘 / 饮料托盘
- **`SedativeItem`**：`getUseAnimation` 改 `NONE`、`getUseDuration` 改 0、`use()` 返回 `pass`、`useOn()` 返回 `PASS`；删除 `finishUsingItem` 的饮用结算。空挥右键不再消耗也不生效。
- **新增 `SedativePlacer`**：用 Fabric `UseBlockCallback` 在更外层拦截（`PlatterBlock.use` 会先消费右键，挂物品 `useOn` 拦不住）。手持镇静试剂对 `FoodPlatterBlock`（`DrinkTrayBlock` 继承它，故一个 `instanceof` 覆盖两种）右键时，给 `PlateTrayBlockEntity#getStoredItems()` 里**所有现存食物/饮料**写入 `custom_data` 标记（`fengliang_sedative` + 下药者名字），消耗 1 瓶，播放瓶子音效并提示。
- **新增 `mixin/SedativeFoodMixin`**：与上游 `FoodItemMixin` 同口径注入 `Item#finishUsingItem`（重映射 `method_7861`）HEAD；检测到标记即调用 `SedativePlayerComponent#start`，然后清标记。标记写在 ItemStack 的 `custom_data` 组件里，会随上游 `PlateTrayBlockEntity` 的 `Items` NBT 存档、并随拿取时的 `copy()` 带进玩家背包。
- **镇静效果早已落地**（用户问「若之前并没有落地」）：`SedativePlayerComponent` 施加上游 `ModEffects.MOOD_DRAIN_IMMUNITY` 药水效果 45 秒，另含解除胆小鬼恐惧、左轮冷却减半、重复摄入过量致死。本次未新增状态效果。
- 交互提示文本加入 `zh_cn.json` / `en_us.json`（需要托盘 / 托盘为空 / 已下过药 / 下药成功份数）。

### 2. 表演者：枪弹道、刀/球棒/手雷击杀、举手动作
- **刀杀不了人的根因**：旧 `performRelease` 依赖 `proxy.isUsingItem()`；上游刀是自建包/自定义长按流程，回放代理玩家常常根本没进入原版 use 状态 → 直接 `return`。现改为**松手时按主手物品语义直接结算**（`recordReleaseUse` 在刀上记 `KNIFE_STAB`、手雷记 `GRENADE_THROW`），不再看 `isUsingItem()`。
- **手雷「先爆炸再丢出」的根因**：旧版在**按下右键**就记 `GRENADE_THROW` 并立即结算爆炸，之后回放的 `releaseUsingItem()` 又让上游生成一颗延时爆炸的真实手雷。现按下只记 `SWING_MAIN_HAND`（举械视觉），回放 `performUse` 对刀/手雷直接跳过上游真实 `useItem`，松手才结算 AOE + 抛物/爆炸粒子，且**不调用** `releaseUsingItem()`。
- **枪无弹道**：`performGunShoot` / `performSniperShoot` 新增 `spawnBulletTrail`（沿录制视角每 0.5 格撒 `CRIT` 粒子）+ 枪口 `SMOKE`；手雷新增抛物 `SMOKE`、`FLAME`、`EXPLOSION_EMITTER` 与爆炸音效。
- **球棒/近战**：`performAttack` 统一走 `GameUtils.killPlayer`（按物品选 `BAT`/`KNIFE` 死因），不再依赖 fake player 的 `attack()`；`findTarget` 侧向容差由 1.35 放宽到 4.0（约 2 格），避免录制/回放角度微差导致落空。
- **「没有手部举起动作」的真正根因**：上游 `PuppeteerBodyEntityRenderer#getAttackAnim` 被**硬编码覆写成 `return 0.0F`**，所以服务端怎么 `swing()` 皮套右臂都不动。新增对 `getAttackAnim` 的 `@Inject(RETURN, cancellable)`，对本模组持械皮套保底返回 `0.55F`（右臂前举）并叠加真实挥臂值；手持物渲染位置同步抬到胸前。
- **客户端识别皮套的坑**：`Entity.getTags()` **不参与实体数据同步**，客户端永远是空集；旧渲染 mixin 与 `RENDER_PUPPETEER` 名字拦截都用 tag 判断，等于一直没命中。改为 `customName`（走 `SynchedEntityData`，配 `customNameVisible=false` 且上游 `renderNameTag` 直接 return），统一由 `PerformerConstants.isFengLiangPuppet(entity)` 判定。
- **手持物客户端读不到**：`LivingEntity` 装备槽不会自动同步。新增 `ActivePlayback#syncEquipmentToClients()`，装备变化时广播 `ClientboundSetEquipmentPacket`（只在变化时发），客户端渲染 mixin 才能拿到主手刀/枪/球棒/手雷。

### 3. 背包头像：参考上游巫毒师
- **根因**：SRE 把玩家背包界面替换成 `io.wifi.starrailexpress.client.gui.screen.ingame.LimitedInventoryScreen`（巫毒师的 `VoodooScreenMixin` 也注入这个类），而本模组旧 mixin 打在原版 `InventoryScreen`，玩家根本打不开那个界面。
- `client.InventoryPerformerMixin` 改注入 `LimitedInventoryScreen#init`（重映射 `method_25426`）TAIL；另建 `client.InventoryScreenPerformerMixin` 对原版背包做兜底。
- 新增 `client.PerformerHeadPicker`：照巫毒师口径遍历 `ClientPacketListener#getOnlinePlayers()` 拿 `PlayerInfo`，用 `PlayerSkin#texture()` 画皮肤头颅（脸层+帽子层），每页 10 个、`<`/`>` 翻页；翻页只更新按钮内容不重建界面（避免重置上游商店分页）。`PerformerHeadButton` 改为可复用（接收 `PlayerInfo` 的皮肤，不再按名字二次查找）。
- 按钮仍靠 `ScreenPerformerInvoker`（`addRenderableWidget` 声明在祖父类 `Screen`）加入三张列表。

### 4. 构建与产物
- Gradle 9.5.0 `clean build` → `BUILD SUCCESSFUL`，一次编译通过。
- 静态校验：`init`→`method_25426`、`finishUsingItem`→`method_7861`、`getAttackAnim` 注入带 `cancellable=true`；新类全部在 jar 内；`刻印者` / `inscriber`（任意大小写）零残留；语言 JSON 合法。
- 根目录 `fengliang.jar` = `build/libs/fengliang-1.0.0.jar` = **253097 字节 / SHA-256 `a45fbcf9ac475adcb484cb4b60ea0a5b7af927f1e55ba83c7c9a2e72de1b8c7b`**，`unzip -t` 通过；备份 `测试包备份/fengliang_20261113_1420.jar`。
- **未实机验证**：需进游戏确认镇静剂对拼盘/托盘右键下药→拿取进食后生效、背包头像出现且可点、皮套举手/持械、枪弹道、刀/球棒/手雷回放击杀、手雷不再先爆炸后丢出。

## 2026-11-13 15:00 · 巫毒师式选人 UI + 皮套举械/前摇（两轮选项确认后执行）

> 协作口径更新：用户要求「每次更改都需要和我确认，且每次更改都需要提供选项给我」，
> 已写入用户级 MEMORY.md 并**取消 README 免确认例外**。本轮先给 4 个选项、再就
 *「枪/球棒上游录不到前摇」* 这一实质分歧给第 2 轮选项，全部选定后才动手。

### 1. 删除自写选人 UI，完全复用上游巫毒师 helper
- 删除 `client/PerformerHeadPicker.java`、`client/PerformerHeadButton.java`、
  `mixin/client/InventoryScreenPerformerMixin.java`、`mixin/client/InventoryPerformerMixin.java`。
- 新增 `mixin/client/PerformerScreenMixin.java`：照 `VoodooScreenMixin` 结构注入
  `LimitedInventoryScreen`（`init`→`method_25426`、`render`→`method_25394`），
  用 `RoleScreenHelper<UUID>` + `PlayerPaginationHelper` 做分页与角色门槛，
  候选 UUID 取自 `ClientPacketListener#getOnlinePlayers()`。
- 新增 `client/PerformerPlayerWidget.java`：仿 `VoodooPlayerWidget`，用
  `PlayerSkin#texture()` 画脸层+帽子层头颅、当前目标绿框，点击发本模组
  `PerformerPickTargetC2SPayload`（上游巫毒师发的是 `MorphC2SPacket`）。
- `PerformerProvider.role()` 暴露注册得到的 `SRERole` 供 `RoleScreenHelper#isRoleActive()` 使用。
- `ScreenPerformerInvoker` 补 `@Invoker("removeWidget")` / `@Invoker("clearWidgets")`
  （重映射 `method_37066` / `method_37067`），供 `ScreenWithChildren` 桥接。
- **避免与上游 mixin 冲突**：`RoleScreenHelper#onInit/onRender` 会把传入的
  `ScreenWithChildren` 强转成 `Screen`，所以不能传独立适配器；改为把屏幕自身造型过去，
  直接复用上游 `VoodooScreenMixin` / `LengxiaoScreenMixin` 已经给
  `LimitedInventoryScreen` 实现的接口与三个桥接方法，本模组不再重复声明。
- 新增分页/提示语言键 `gui.fengliang.performer.*`。

### 2. 手臂抬不起来 + 前摇：新增皮套动作状态包
- **根因更正**（推翻 14:20 节的判断）：上游 `HumanoidModel.setupAttackAnimation`
  读 `attackTime` 没错，但它只做挥砍时的身体扭转与手臂位移，**并不会把右臂平举**；
  且客户端 `getMainHandItem()` / `Entity.getTags()` / swing 动画都不同步，
  所以「注入 `getAttackAnim` 返回 0.55」方向不足以做出举械姿态。
- 新增 `network/PerformerPuppetS2CPayload` + `client/PerformerClientPuppetState`：
  服务端按回放帧下发「皮套 entityId、主手物品 id、阶段（IDLE/RAISE/WINDUP/FIRE/RECOVER）、
  进度、动作类型、真实前摇 tick 数」；状态变化立即发，否则每 2 tick 保底，播放结束发 clear。
- **录制真实前摇**：`PerformerRecordedAction` 新增 `chargeTicks`；
  `PerformerPlayerComponent.beginCharge()` / `consumeCharge()` 记按下→松手的真实 tick 数；
  刀（`KnifeItem.getUseDuration=110`）与手雷（长按蓄力）据此还原蓄力过程。
- **枪/球棒严格零前摇**：上游 `RevolverItem.use()` 右键即算射线发 `GunShootPayload`、
  `BatItem` 左键即时攻击，服务端录不到按下时刻，真实前摇恒为 0。按用户选定口径，
  这两种武器不做前摇，只保持**常驻举械姿态**，生效帧做一次后坐/挥击。
- `PuppeteerBodyRenderMixin` 重写：
  - 在 `getWhiteOverlayProgress` 注入（上游 doRender 中 `setupAnim` 之后、
    `renderToBuffer` 之前，正是改模型角度不会被覆盖的窗口）直接设置
    `PlayerModel.rightArm.xRot/zRot`：常驻举械 `-1.15F`（枪 `-1.45F`）、
    WINDUP 按真实进度从 `-0.60F` 举到 `-1.90F`、FIRE 做下劈/瞄准/投掷、RECOVER 插值收回。
  - `getAttackAnim` 只在 FIRE/RECOVER 返回原版挥砍曲线（`0.85F` 递减），其余阶段为 0。
  - 手持物改用状态包下发的物品 id 构造 `ItemStack`，按阶段调整位置与俯仰，
    不再依赖实体装备同步；皮套判定优先用状态包 entityId，customName 仅作兜底。

### 3. 构建与产物
- Gradle 9.5.0 `clean build` → `BUILD SUCCESSFUL`（首次因上游 `PlayerWidgetCreator`
  返回 `Button` 而非 `AbstractWidget` 报 2 个类型错误，已修正）。
- 静态校验：`init`→`method_25426`、`render`→`method_25394(Lclass_332;IIF)V`、
  三个 `@Invoker`→`method_37063/37066/37067`、渲染 mixin 四个注入点正确；
  新类齐全、4 个旧 UI 类已从 jar 移除、JSON 合法、`刻印者`/`inscriber` 零残留。
- 根目录 `fengliang.jar` = **259954 字节 / SHA-256 `6259fd7386b229420246ba9ced7e8a63eb1fb72f90cd31bdd2fbf5e9cb8ffbb3`**，
  `unzip -t` 通过；备份 `测试包备份/fengliang_20261113_1500.jar`。
- **未实机验证**：需确认背包分页头像出现且可点、皮套常驻举械姿态、刀/手雷蓄力前摇按录制时长还原、生效帧挥臂、枪/球棒零前摇但常驻举枪/举棒。

## 2026-11-13 19:41 · 头像框去掉 ID 长条 + 假人改为变形者式整人渲染

> 用户要求「头像框缩小」「假人照变形者的假人来，并调用刀枪和手雷的位置」，且「有不确认的地方先确认再改」。
> 已先做只读调研（反编译 `MorphlingKnifeDummyRenderer`、`PlayerPaginationHelper`），
> 再经 `AskUserQuestion` 确认两处口径后才动手：头像框＝删掉为 ID 预留的长条背景；假人＝完全照变形者。

### 1. 头像框缩小：根因不是文字，而是控件宽度 88px
- **根因**：`PerformerScreenMixin` 创建头像控件时尺寸是 `88 × 20`，而 `PerformerPlayerWidget#renderWidget`
  的背景块按控件宽高 `graphics.fill(px, py, px + w, py + h, …)` 绘制。上游
  `PlayerPaginationHelper#addPageWidgets` 的布局是 **8 个/页、单行、横向步长仅 36px**
  （起点 `width/2 - n*36/2 + 9`，y = `(height-32)/2 + 80`），因此 88px 宽的控件会横跨两三个位置，
  相邻控件背景互相叠成一条长条——这正是「ID 文字删了但长条框还在」的真实原因。
- **修复**：`PerformerScreenMixin` 两处尺寸 `88, 20` → `20, 20`：
  - 真实头像控件 `new PerformerPlayerWidget(x, y, 20, 20, uuid, info)`；
  - 占位控件（凑位保持分页对齐）`Button.builder(...).pos(x, y).size(20, 20)`。
  20px 贴合 16×16 头像（脸层 `8,8` + 帽子层 `40,8`），且小于 36px 步长不再重叠。
- 名字文本上一轮已从 `PerformerPlayerWidget` 中删除，本轮不再涉及。

### 2. 假人改为「变形者式」整人渲染
- **变形者做法（反编译结论）**：上游 `MorphlingKnifeDummyRenderer` 是 `EntityRenderer<MorphlingKnifeDummyEntity>`
  而非 `LivingEntityRenderer`，它在 `render` 里造一个**临时 `RemotePlayer`**（皮肤取自
  `ClientSkinCache.getCachedPlayerInfo(uuid).getProfile()`），拷朝向 + 走路动画，`setItemInHand(MAIN_HAND, 刀)` +
  `startUsingItem(MAIN_HAND)`，再交给 `mc.getEntityRenderDispatcher().render(fake, 0, 0, 0, 0.0F, partialTick, …)` 整体绘制。
  好处是刀/枪/手雷全部走**原版右手持物层**，位置天然正确。
- **重写 `mixin/client/PuppeteerBodyRenderMixin`**（旧版「手动设右臂角度 + 手动 `ItemRenderer.renderStatic`」全部删除）：
  1. `@Inject(method = "render", at = HEAD, cancellable = true)`，先用 `PerformerConstants.isFengLiangPuppet` 过滤本模组皮套；
  2. 皮肤：`entity.getOwnerUuid()` → `ClientSkinCache.getCachedPlayerInfo(uuid).getProfile()`；
     退回 `entity.getSkinProfile()`；再退回 `new GameProfile(ownerUuid, ownerName/"Dummy")`。
     （`skinProfile` 字段**不同步到客户端**，不能直接用它；`getYBodyRot()` 也不存在，`yBodyRot` 是公有字段。）
  3. `new RemotePlayer(mc.level, profile)`，拷 `yRot/yRotO`、`yBodyRot/yBodyRotO`、`yHeadRot/yHeadRotO`、`xRot/xRotO`、潜行/疾跑，护甲四槽 `feet/legs/chest/head` 逐个 `setItemSlot`；
  4. 走路动画按 `(getX()-xOld, getZ()-zOld)` 算位移速度，同一 `gameTime` 只 `walkAnimation.update(speed, 0.4F)` 推一次（避免多帧重复推进导致腿抖）；
  5. 主手物品优先 `PerformerClientPuppetState.held`（网络包下发的权威物品），为空才退回 `entity.getMainHandItem()`；
  6. `PHASE_FIRE` 时补一次 `fake.swing(MAIN_HAND, true)` 做出生效帧挥击，随后 `startUsingItem(MAIN_HAND)` 保持举械；
  7. `mc.getEntityRenderDispatcher().render(...)` 后 `ci.cancel()` 跳过上游原渲染。
- **拿不到皮肤时不 cancel**，退回上游 `PuppeteerBodyEntity` 默认渲染（外观会是上游那套、无手持物），作为兜底而非崩溃。

### 3. 构建与产物
- Gradle 9.5.0 `clean build` → `BUILD SUCCESSFUL`（一次编译错误：`getYBodyRot()` 不存在，改公有字段 `entity.yBodyRot` 后通过）。
- 静态校验：`PuppeteerBodyRenderMixin` 注入描述符含 `PuppeteerBodyEntity`/`class_4587`/`class_4597`/`CallbackInfo`，
  字节码末尾有 `CallbackInfo.cancel()`，局部变量含 `class_310`(Minecraft)、`GameProfile`、`class_745`(RemotePlayer)；
  `PerformerScreenMixin` 出现两处 `bipush 20 / bipush 20`，旧的 `bipush 88` 已不存在。
- 根目录 `fengliang.jar` = `build/libs/fengliang-1.0.0.jar` = **265303 字节 / SHA-256 `611df743dfe6c63a0517ac17e3f900460dfbd68586d8a25035637604ee76082e`**，
  `unzip -t` 通过；备份 `测试包备份/fengliang_20261113_1955.jar`。
- **未实机验证**：需确认 ① 背包头像只剩贴合脸的小方框、点击命中区 20×20 手感可接受；
  ② 皮套整体外观与真人一致（皮肤正确、头顶无名字）、刀/枪/手雷持握位置正确、生效帧有挥击、走路腿部不抖；
  ③ 若某个皮套显示为上游默认外观，说明该玩家皮肤未进 `ClientSkinCache`（兜底路径生效）。

## 2026-11-13 19:52 · 皮套举械改为"按真人来"：仅蓄力窗口抬手 + 时间轴挥击

> 用户追问「举械能模仿真人吗」。先做只读反编译（原版 `HumanoidModel`/`PlayerRenderer`，
> 上游 `BipedEntityModelMixin`/`PlayerEntityRendererMixin`，以及刀/枪/手雷的 `UseAnim`），
> 确认"常驻举械"只对枪/球棒成立、对刀/手雷是错的，再经 `AskUserQuestion` 选定
> 「方案 A：按真实使用窗口 + 时间轴挥击」「待机完全照真人下垂」后才动手。

### 1. 反编译结论：真人到底怎么举
| 武器 | `UseAnim` | 上游是否特判 | 真人的手臂 |
|---|---|---|---|
| 左轮 / 枪 | 无覆写 = `NONE` | 是。`BipedEntityModelMixin`（`@Mixin(HumanoidModel)`，注入 `poseRightArm`/`poseLeftArm` 的 **TAIL**）调 `holdGun(右臂,左臂,头)`，条件是 `held_like_guns` 标签 或 `HeldLikeRevolver` 接口（`RevolverItem` 实现了） | **常驻双手持枪**，与是否按键无关 |
| 球棒 | `NONE` | 是。`PlayerEntityRendererMixin#getArmPose` 的 **TAIL**（`cancellable`）强制返回 `ArmPose.CROSSBOW_CHARGE`，条件是 `held_like_bat` 标签 或 `HeldLikeBat`（`BatItem` 实现了） | **常驻单手举棒** |
| 刀 | `SPEAR` | 否，只走原版 `PlayerRenderer#getArmPose` | 平时 `ITEM` 自然握持；**只有 `getUseItemRemainingTicks() > 0` 时**才 `THROW_SPEAR` |
| 手雷 | `BOW` | 否，同上 | 平时 `ITEM`；同上条件才 `BOW_AND_ARROW`（双手拉弓） |

- 两个上游特判都只看「手上拿的是什么」，**不看按键状态**；而假人已是一个装着刀/枪/棒的 `RemotePlayer`，所以 **枪与球棒自动命中上游逻辑、本来就与真人一致**。
- 反证：`KnifeItem.getUseDuration` 是 `return 110` 常量、`GrenadeItem` 是 `return 72000` 常量，**都不看实体身份**，所以假玩家 `startUsingItem` 后 `isUsingItem()` 必为真。

**因此旧实现的"持械即 `startUsingItem`"是错误的**：对枪是空操作（`UseAnim.NONE`）、对球棒是多余，而对刀/手雷会把它们**永久锁在 `THROW_SPEAR` / `BOW_AND_ARROW`**（假人不 tick，`useItemRemaining` 永不递减，姿势退不出去），与真人只在蓄力期间抬手不符。

### 2. 改法（仅改 `PuppeteerBodyRenderMixin`）
- **举械条件化**：只有 `phase == WINDUP`（服务端由录制到的真实 `chargeTicks` 窗口推出的蓄力阶段）才
  `setItemInHand(MAIN_HAND, held)` + `startUsingItem(MAIN_HAND)`；其余阶段一律 `stopUsingItem()`，
  回到原版 `ITEM` 握持。`IDLE` 时额外清空两张状态表并把 `attackAnim` 归零。
- **挥击改时间轴驱动**：删除每帧 `fake.swing(...)`。原因是 `swing()` 只把 `swingTime = -1` 并调一次
  `updateSwingTime()`，真正的 `attackAnim` 推进靠 `LivingEntity.tick()` 每 tick 调用——**假玩家从不 tick**，
  所以旧写法要么卡住要么被每帧重开。改为在「刚进入 FIRE 或 RECOVER」记一次时间戳，
  之后每帧把 `oAttackAnim` / `attackAnim` 同推到 `elapsed / 300ms`（原版一次挥击 = 6 tick = 300ms；
  `LivingEntity#getCurrentSwingDuration` 是 private，故取常量），到点归零。
  触发点同时接受 `RECOVER` 是因为 `FIRE` 只持续 1 tick，万一该帧的 S2C 被合并也能补上。
- **枪 / 球棒不碰**，交给上游，避免与 `holdGun` 和 `CROSSBOW_CHARGE` 打架。

### 3. 安全性核实
- `LivingEntity.stopUsingItem()` 在**客户端**只做 `useItem = EMPTY; useItemRemaining = 0`
  （`setLivingEntityFlag` 与 `GameEvent.ITEM_INTERACT_FINISH` 都在 `!isClientSide` 分支内），
  **不会调用 `releaseUsing`** → 每帧调用安全，不会在客户端误触发刀的投掷逻辑。
- `fake` 每渲染帧重建，`useItemRemaining` 天然为 0，所以"不调 `startUsingItem`"本身就等于原版 `ITEM` 姿态。

### 4. 构建与产物
- Gradle 9.5.0 `build --no-daemon` → `BUILD SUCCESSFUL`（33s），`unzip -t` 无错误。
- 静态校验（具名类 `build/classes/java/main` + 原版 jar）：`WINDUP` 分支内才出现
  `setItemInHand`(124) + `startUsingItem`(131)，`else` 分支 `stopUsingItem`(138)；
  `oAttackAnim`/`attackAnim` 在 77/82（IDLE 归零）与 290/314（挥击推值 / 到点归零）各写一次。
- 根目录 `fengliang.jar` = **265840 字节 / SHA-256 `439ed04d13c6804634736f39ff9f82ec526a2c29463c52f04d9d2be40d3053bd`**，
  `unzip -t` 通过；备份 `测试包备份/fengliang_20261113_1952.jar`。
- **未实机验证**：需确认 ① 刀/手雷待机时手臂自然下垂、蓄力窗口才抬起；② 刀砍/开枪那一帧有一次约 0.3 秒的完整挥臂而不是卡顿/抖动；③ 枪的双手持握与球棒的单手举棒保持原样。

## 2026-11-13 20:18 · 表演者 / 胆小鬼描述文案重写 + en_us 补齐英文

### 1. 中文文案（`src/main/resources/assets/fengliang/lang/zh_cn.json`）

每角色有 **3 个同内容键**，必须一起改，否则角色卡 / 目标栏 / 角色手册三处会不一致：

| 角色 | 键 |
|---|---|
| 表演者 | `role.fengliang.performer.description`、`role.fengliang.performer.objectives`、`book.fengliang.performer.body` |
| 胆小鬼 | `role.fengliang.coward.description`、`role.fengliang.coward.objectives`、`book.fengliang.coward.body` |

因三键内容完全相同，改法是把「值字符串」整体替换（`replace_all`），一次命中 3 处；校验用脚本比对三键 `==`。

**相对旧版删掉的三处**（按用户 2026-11-13 20:06 给的新文案原样落地）：

1. 表演者：`阵营杀手：` 这一行 → 改为不带阵营行，直接从 `performer` 接「主动技能」。
2. 表演者：「包括举刀，开枪，投掷手雷，下毒，锁门等」→「包括举刀，开枪，投掷手雷」。
3. 胆小鬼：删掉「可做任务获得50金币」整行。

**新增 / 保留**：
- 表演者末尾「冷却45s」→「**当已有的录制播放结束后**冷却45s」（明确是播放结束才进冷却，不是录制结束）。
- 胆小鬼末尾补「**（显示为毒药瓶击杀）**」，对应镇定剂过量致死的死亡消息来源。
- 胆小鬼「镇定试剂」段拆成两段（说明 + 过量警告），换行更接近原文语气。

一句话简介（`simple`）同步调整，与新描述对齐：
- 表演者：`杀手 · G键录制30秒自身行为，皮套复刻并可杀人；皮套可被对应武器击破留下尸体，结束后冷却45秒`
- 胆小鬼：`平民 · 身边持械玩家越多越恐惧（掉san最高×2）；商店100金币购镇定试剂解除恐惧`

### 2. 英文文案（`en_us.json`）

这 6 条描述键此前**直接是中文原文**（只有名字与消息是英文），不符合交付规矩「`en_us.json` 不许有汉字」。本轮全部重写为英文，沿用文件内既有风格（`Role:` / `Faction: Civilian` / 段落式），术语统一：

| 中文 | 英文 |
|---|---|
| 皮套 | `puppet` |
| san | `sanity` |
| 恐惧状态 | `fear state` |
| 托盘 | `tray` |
| 摄入过量 | `death from overdose` |

校验口径：用正则 `[\u4e00-\u9fff]` 扫全表，**含汉字的键数 = 0**。

### 3. 描述与代码实现的一致性核对

| 描述里写的 | 代码实际 | 结论 |
|---|---|---|
| 镇定试剂 100 金币 | `CowardConstants.SEDATIVE_PRICE = 100`（`CowardProvider.shopEntries()` 里 `ShopEntry.Type.POISON`） | 一致 |
| 恐惧最强 san ×2 / 最弱 ×0.5 | `MAX_SAN_MULTIPLIER = 2.0F`、`MIN_SAN_MULTIPLIER = 0.5F` | 一致 |
| 左轮 CD 减半（被动与试剂叠加） | `GUN_COOLDOWN_FACTOR = 0.5F`、`SEDATIVE_GUN_COOLDOWN_FACTOR = 0.5F` | 一致 |
| 表演者播放结束冷却 45s | `PLAYBACK_COOLDOWN_TICKS` = 45 秒（900 tick） | 一致 |
| 删掉的「可做任务获得50金币」 | 代码中**没有**对应发放逻辑（金币走上游任务系统，`CowardProvider` 只有 `canSeeCoin()` 可见性） | 删掉不会造成描述与实现不符 |
| 删掉的「下毒，锁门」 | `PerformerRecordedAction.Type` 仍含 `POISON`、`DOOR_LOCK` | **功能仍在，只是描述不再列出**（用户尚未决定是否彻底停用） |

### 4. 构建与产物

- `gradle build --no-daemon` → `BUILD SUCCESSFUL`（14s，资源改动，无 Java 变更）。
- 两份 JSON 均可解析：`zh_cn.json` 105 键 / `en_us.json` 81 键；三键一致性校验全部 `True`；旧文案（`下毒，锁门` / `可做任务获得50金币` / `阵营杀手`）在 lang 目录中残留数为 **0**。
- 根目录 `fengliang.jar` = **265548 字节 / SHA-256 `ae12f10a30fee98931bc7a78718b11f9ac64e86b782df914f7797bb5a60b4044`**，
  `unzip -t` 无错误；备份 `测试包备份/fengliang_20261113_2018.jar`。
- 已解包确认 jar 内 `assets/fengliang/lang/*.json` 为新文本（中文首行是「主动技能：…」、英文首行是 `Active skill: …`）。
- **未实机验证**：需确认角色卡、目标栏、角色手册三处都显示新文本，且换行位置与原文一致（`\n` 保留在 JSON 字符串里）。

## 2026-11-13 20:31 · 皮套腿部动画改为与真人一致（缓存实例 + 复刻原版走路）

### 1. 根因：两个 bug 叠加，缺一不可

反编译 1.21.1 `WalkAnimationState` 后算法是确定的：

```java
public void update(float target, float scale) {
    this.speedOld = this.speed;
    this.speed += (target - this.speed) * scale;   // scale = 0.4，平滑逼近
    this.position += this.speed;                   // 位置靠每 tick 累加
}
```

原版 `LivingEntity` 推进它的方式是 `calculateEntityAnimation(false)` + `updateWalkAnimation(float)`：
`distance = |(x - xOld, 0, z - zOld)|`（`false` 不计竖直位移）→ `update(min(distance * 4.0F, 1.0F), 0.4F)`。

对照旧实现，问题有两处：

1. **`fake` 每渲染帧都重新 `new RemotePlayer`** → `walkAnimation.position` 每帧从 0 重来，`update` 只推进一次，`position` 恒定停在 `0.4 × target` 附近。腿卡在固定小角度，叠加 `position(partialTick)` 的插值看起来是「抖」而不是「走」。
2. **速度系数用了 `× 2.0`**，原版是 `× 4.0`。即使修好累加，摆幅也只有真人一半、频率也不对。

变形者假人没暴露这个问题，因为它是站着不动的刀靶，`position` 本来不需要推进。

### 2. 改法（仅 `PuppeteerBodyRenderMixin`）

1. **假玩家实例按 entity id 跨帧复用**：新增 `FENGLIANG_FAKES` / `FENGLIANG_FAKE_PROFILES` / `FENGLIANG_FAKE_LEVELS` 三个 Map。皮肤变了（换皮套身份）或世界变了（换维度 / 重进）即重建，其余情况一直复用同一对象 —— 这样 `walkAnimation.position` 才能连续累加。顺带消掉「每帧 `new Entity` 推高 entityId 计数器」的隐患。缓存上限 16 个，超出整体清空（清空瞬间动画重置一次，属兜底路径）。
2. **走路推进完全复刻原版**：新的 `fengliang$stepWalk` 就是 `min(|Δxz| × 4.0, 1.0)` → `update(target, 0.4F)`，每 tick 只推一次（高帧率下不会超速）。起步有加速、停步有衰减。
3. **同时修呼吸/微动**：每 tick 执行 `fake.tickCount++`。`ageInTicks = tickCount + partialTick`，真人站立时手臂的轻微呼吸摆动、头部微动都靠它。
4. **注释更正**：对象不再每帧重建后，`useItemRemaining` 不会自己归零，非 WINDUP 阶段必须显式 `stopUsingItem()` —— 代码本来就有，原来注释写的「天然为 0」已改正。
5. **兜底也照顾**：`entity.walkAnimation` 同步推进，拿不到皮肤退回上游默认渲染时，那条路径的走路动画也正常。

### 3. 核验（编译产物字节码）

- `fengliang$stepWalk`：`Math.sqrt` → `ldc 4.0f` → `fconst_1` → `Math.min` → `ldc 0.4f` → `WalkAnimationState.update:(FF)V`，且 `RemotePlayer.walkAnimation` 与 `PuppeteerBodyEntity.walkAnimation` 各调一次。
- `fengliang$advanceAnimation`：`getGameTime` 去重判断 + `tickCount` 的 `getfield/putfield` 自增。
- `fengliang$fakeFor`：三个缓存 Map 齐备、`java.util.Objects.equals` 在、`new RemotePlayer(ClientLevel, GameProfile)` 只在缓存未命中时出现。
- remap 后字段名正确：`tickCount` → `field_6012`、`xOld`/`zOld` → `field_6038`/`field_5989`、`walkAnimation` → `field_42108`。

### 4. 构建与产物

- `gradle build --no-daemon` → `BUILD SUCCESSFUL`（16s）。
- 根目录 `fengliang.jar` = **266159 字节 / SHA-256 `fafd35fee7c060a4acb8184bc7fb354bd3337822ab581d4e4dc05ccbd58d1bf9`**，
  `unzip -t` 无错误；备份 `测试包备份/fengliang_20261113_2031.jar`。
- **未实机验证**：需确认 ① 皮套走动时双腿前后交替、步频与移速挂钩；② 停下后约 0.2–0.5 秒平滑回正；③ 空手走路摆臂、持枪仍是双手持枪、持棒仍是单手举棒；④ 静止时手臂有轻微起伏。
- 已知兜底行为：同屏皮套超过 16 个会触发整体清空，清空瞬间该皮套会「腿抖一下」。

## 2026-11-13 21:03 · 表演者改为无限体力

### 1. 反编译结论：体力就是 `sprintingTicks`

| 环节 | 位置 | 结论 |
|---|---|---|
| 存储 | 上游 `PlayerEntityMixin implements PlayerStaminaGetter`，`starrailexpress$getStamina()` 直接 `return this.sprintingTicks` | 体力 = `Player.sprintingTicks`（float） |
| 唯一扣减 / 限制点 | 同文件 `tmm$limitSprint`（注入 `aiStep`） | 冲刺时 `sprintingTicks -= 1`；不冲刺时 `+= 0.4 × 恢复倍率`；`<= 0` 即 `setSprinting(false)` |
| 短路条件 | 同上，方法开头 | `role == null` 跳过；**`maxSprintTime == Integer.MAX_VALUE` 直接 return**；`hasInfiniteStamina()` 也直接 return |

客户端另有一层专门兼容：`StaminaProvider.getStaminaPercentage()` 里写着

```java
if (maxStamina <= 0 || maxStamina == 2.14748365E9f) return 1.0F;
```

即 `maxSprintTime` 取 `Integer.MAX_VALUE` 时**体力条恒定满格**，不会出现除以 21 亿、NaN 或空条；`getMaxStamina()` 也直接把 MAX_VALUE 当「无限」返回。

### 2. 改法（仅 `PerformerProvider` 一行常量）

```java
// 原为 .maxSprintTime(200)（200 tick = 10 秒冲刺）
.maxSprintTime(Integer.MAX_VALUE)
```

`RoleDefinition$Builder.maxSprintTime(int)` 经反编译确认是**纯赋值、无任何参数校验**，MAX_VALUE 不会在 `build()` 阶段抛异常。本工程 `BetterDreamProvider` 早已使用同一写法，属已验证范式。

另一条被否掉的路（用户 2026-11-13 21:00 选择方案一）：常驻上游 `ModEffects.INFINITE_STAMINA` 效果同样能让 `tmm$limitSprint` 短路，但会占一个效果图标、且需要额外处理重生 / 换角色后的重新施加，不如角色级设置干净。

### 3. 构建与产物

- `gradle build --no-daemon` → `BUILD SUCCESSFUL`（20s）；字节码核验：`ldc int 2147483647` → `RoleDefinition$Builder.maxSprintTime(I)`，仅此一处。
- 根目录 `fengliang.jar` = **266166 字节 / SHA-256 `57d496c975a025b726037f1c78b1bd7052e3d7efd64d6478aaed32fc0aaaf253`**，
  `unzip -t` 无错误；备份 `测试包备份/fengliang_20261113_2103.jar`。
- 描述文案未改（用户 2026-11-13 21:00 选择「不改描述」）。
- **未实机验证**：需确认表演者可一直按住冲刺不衰减、HUD 体力条恒满，且换角色 / 重进对局 / 跨维度后仍保持。
- 注意：这是**无条件无限**（不区分录制 / 回放 / 待机）。皮套（`PuppeteerBodyEntity`）不是玩家，不走体力系统，不受影响。

## 2026-11-13 23:37 · 棉花搬运工商店新增「非常美味的炸鸡」「瓦特灭冷」

### 1. 前提：这个商店此前是空的

`CottonCarrierProvider` 原本**完全没有** `.economy(...)`。上游 `ShopContent.getShopEntries()` 的顺序是：

```
role.getShopEntries()        // SRERole 默认返回 null
→ customEntries 含该 id？    // 否
→ role.canUseKiller()？      // 平民，false
→ 返回 List.of()             // 空列表
```

平民角色没有「默认平民货物」可回退，因此棉花搬运工此前无任何商店条目。本轮新增的两样即其**全部**商品，不覆盖任何既有条目。

### 2. 改动

`src/main/java/com/fengliang/CottonCarrierProvider.java`：

1. 角色定义新增 `.economy(RoleEconomyProfile.builder().live(CottonCarrierProvider::shopEntries).build())`，用 `live` 供应避免物品注册顺序问题（与胆小鬼镇静试剂同写法）。
2. 新增 `shopEntries()`：

| 商店显示名 | 实际物品 | 价格 | 数量 | 类型 |
|---|---|---|---|---|
| 非常美味的炸鸡 | `Items.COOKED_CHICKEN`（熟鸡肉） | 100 | 1 | `ShopEntry.Type.TOOL` |
| 瓦特灭冷 | `Items.MELON_SLICE`（西瓜片） | 100 | 1 | `ShopEntry.Type.TOOL` |

3. 新增 `named(ItemStack, String)`：`stack.set(DataComponents.CUSTOM_NAME, Component.translatable(key))` —— 与上游 `RoleShopHandler` / `UndeadLordRole` 同一套写法。物品本身不变，吃下的仍是熟鸡肉 / 西瓜片。

`ShopEntry.Type` 只有 `WEAPON` / `POISON` / `TOOL` 三个取值，食物归 `TOOL`。

语言键（`zh_cn.json` 107 键 / `en_us.json` 83 键）：

| 键 | 中文 | 英文 |
|---|---|---|
| `item.fengliang.shop.fried_chicken` | 非常美味的炸鸡 | `Extra Delicious Fried Chicken` |
| `item.fengliang.shop.watermelon` | 瓦特灭冷 | `Watt-Exterminating Cold Watermelon` |

### 3. 与角色机制的衔接 + 默认行为核验

棉花搬运工的被动是「吃下熟鸡肉或西瓜片 → 速度升一级（I→II→III→IV→V），每次刷新 10 秒」，商店卖的就是它自己的加速素材，买来吃即直接叠速度。

`ShopEntry` 默认实现（反编译确认），不会出现「买了不显示 / 买不了」：

| 方法 | 默认行为 |
|---|---|
| `canDisplay(Player)` | 恒定 `true` |
| `canBuy(Player)` | 物品非空即 `true` |
| `isSafeTime(Player)` | 看玩家是否有 `SafeTime` 效果（上游统一规则） |
| `onBuy(Player)` | 未覆写，走默认发放 |

### 4. 构建与产物

- `gradle build --no-daemon` → `BUILD SUCCESSFUL`（39s）。
- 字节码核验：`shopEntries` 内 `Items.COOKED_CHICKEN` → `named("item.fengliang.shop.fried_chicken")` → `bipush 100` → `Type.TOOL`；`Items.MELON_SLICE` → `named("item.fengliang.shop.watermelon")` → `bipush 100` → `Type.TOOL`。`named()` 内 `DataComponents.CUSTOM_NAME` + `Component.translatable` + `ItemStack.set`。`register` 内 `RoleEconomyProfile.builder() → live(Supplier) → build() → RoleDefinition$Builder.economy(...)`。
- 两份 JSON 均可解析；`en_us.json` 含汉字的键数 = **0**。
- 根目录 `fengliang.jar` = **266919 字节 / SHA-256 `7ac1b2f1209651b009c9b5faa044f8afab0e1b5b245d3b49f747e2cc7e6fc50e`**，
  `unzip -t` 无错误；备份 `测试包备份/fengliang_20261113_2337.jar`。
- **未实机验证**：需确认 ① 商店内出现两格、均为 100 金币；② 买到手悬停显示自定义名（非「熟鸡肉」/「西瓜片」）且可正常食用；③ 吃下后速度正常升一级并刷新 10 秒。
- 观感提示：`CUSTOM_NAME` 是原版机制，显示时带**斜体**（上游自定义名商品同样如此）。若要正体需额外 `.withStyle(s -> s.withItalic(false))`。

## 2026-11-14 19:02 · 镇静剂价格/购买冷却/效果重做 + 栓绳收入上限

本轮先只读检查了 `胆小鬼与魔术师源码2.zip`（90 条目 / 52 个 `.java`），确认三项需求在参考源码里**都没有现成实现**，属纯新增。

### 0. 参考源码检查结论（供后续对照）

| 模块 | 文件数 | 内容 |
|---|---|---|
| 魔术师 `roles/magician` | 19 | 回放状态机、7 个录制 mixin、`MagicianPlaybackManager/FakePlayer/ActionExecutor`、刀/枪/手雷处理器 |
| 胆小鬼 `roles/coward` | 9 | `CowardConstants`、`CowardPlayerComponent`、`CowardThreatSnapshot`、`CowardShopHandler`、`SedativePlayerComponent`、`CowardGunCooldownHandler`、分配/重置钩子 |
| 客户端 | 24 | 魔术师渲染器 + 3 个 HUD、皮套选人 UI、胆小鬼 FOV/相机/枪口/托盘粒子 mixin |

两条渲染路线的差异：参考源码的皮套是**自建 `LivingEntityRenderer`**（手工搭 `PlayerEntityModel`、逐层挂护甲/手持/披风、反射取皮肤，Yarn 映射）；本移植版是 **Mixin 进上游 `PuppeteerBodyEntityRenderer` + 临时 `RemotePlayer` 交原版渲染器整人绘制**。观感等价，代码量与维护面小得多。角色配置方面参考源码走旧的 `NoellesRoleRegistry`，本工程走 habitrain v2 `RoleDefinition`。

### 1. 镇静剂：价格、购买冷却、时长、CD 归属

| 项 | 旧 | 新 |
|---|---|---|
| 售价 `SEDATIVE_PRICE` | 100 | **150** |
| 购买冷却 | 无 | **240 秒 / 每人独立** |
| 持续时间 `SEDATIVE_DURATION_TICKS` | 45 秒 | **20 秒** |
| 枪械 CD（普通玩家服药） | ×0.5 | ×0.5（不变） |
| 枪械 CD（胆小鬼服药） | 本职 ×0.5 **再叠乘**药效 ×0.5 = ×0.25 | **只保留本职 ×0.5**（不叠乘） |

**购买冷却的实现**（`CowardProvider`）：

- 上游购买链路是 `canDisplay → canBuy → isSafeTime → onBuy`，且 `setFailedMessage(null)` 在 `canBuy` 之前就执行——**覆写 `canBuy` 返回 false 时原版不给任何提示**。因此提示必须自己发。
- 做法：`shopEntries()` 里用匿名 `ShopEntry` 覆写 `canBuy`（检查冷却，未过则 actionbar 提示剩余秒并返回 false）与 `onBuy`（`super.onBuy` 成功后再记时间戳）。
- 冷却存 `Map<UUID, Long> SEDATIVE_PURCHASE_UNTIL`（`ConcurrentHashMap`），用 `System.currentTimeMillis() + 240_000L`。之所以不用 `level.getGameTime()`：跨维度/重进世界时不同 `ServerLevel` 的 gameTime 语义不一致，真实时间更稳。
- `OnGameStarted` / `OnGameEnd` 均调用 `clearPurchaseCooldowns()`，避免跨局残留。
- 条目在冷却期间**仍然显示**（`canDisplay` 保持默认 `true`），点击才提示——这样不需要把冷却状态同步到客户端。
- 新文案键 `message.fengliang.coward.sedative_cooldown`（带 `%s` 秒）。

**「20 秒内完全关闭恐惧」的实现**：无需改恐惧逻辑。`CowardPlayerComponent.tick` 里已有 `suppressed` 分支（镇静剂 `isActive()` 为真时把 `currentSanMultiplier` 置 1.0、`netPulse` 置 0、`pulseIntervalTicks` 置 0、`dangerActive` 置 false、`removeEffect(TREMBLE)` 后 return），因此只要把 `SEDATIVE_DURATION_TICKS` 改成 20 秒，心跳、FOV 脉冲、左轮抖动、san 加速会**同时**停 20 秒，到期自动恢复检测。

**CD 归属的实现**（`CowardGunCooldown.scale`）：由原来的「sedative 因子 × coward 因子」两个独立 `if` 改为**互斥**分支——是胆小鬼就只乘 `GUN_COOLDOWN_FACTOR`，否则才看镇静剂状态乘 `SEDATIVE_GUN_COOLDOWN_FACTOR`。字节码核对：`isActive(shooter)` 的 `ifeq` 直接跳到 sedative 判定处，是胆小鬼时不再进入那段。

### 2. 棉花管理员：每根栓绳收入上限 100 金币

- 计数写在**物品自己的 `CUSTOM_DATA`** 里（键 `fengliang_lead_income`），因为栓绳是 `stacksTo(1)`，每个 `ItemStack` 恰好就是独立的一根，可以精确到「每根」；买新的一根自动从 0 重新计。
- 新增 `grantLeadIncome(ServerPlayer, ItemStack)`：读 `earned` → `earned >= 100` 直接 return（**静默**不给钱，伤害与速度/缓慢效果照旧）→ 否则 `CustomData.update(...)` 写回 `earned + 1` 并 `addToBalance(1)`。
- 原实现是无条件 `addToBalance(1)`，位于 `onAttack` 里 `if (damaged)` 分支内。

### 3. 描述文案同步（三键 + simple，中英双份）

- 胆小鬼：价格 100→150、45s→20s、补「每次购买后需等待 240 秒」、把 CD 描述拆成「普通玩家获得枪械 cd 减半 / 胆小鬼不获得该加成（自身被动仍生效）」两行。
- 棉花管理员：「每次实际造成伤害获得 1 金币」→ 追加「（每根栓绳最多产出 100 金币，达到上限后不再获得金币）」。
- 两份 JSON 的 `description` / `objectives` / `book body` 三键仍保持完全一致；`en_us.json` 含汉字键数 = **0**。

### 4. 构建与产物

- `gradle build --no-daemon` → `BUILD SUCCESSFUL`（19s）。
- 字节码核验：`CowardConstants.<clinit>` 的 `SEDATIVE_DURATION_TICKS` 实参是 `bipush 20`；`shopEntries` 里 `sipush 150` 且构造的是匿名 `CowardProvider$1`；`CowardProvider$1.canBuy` 调 `remainingPurchaseCooldown` + `displayClientMessage`，`onBuy` 里 `System.currentTimeMillis() + ldc2_w 240000L`；`grantLeadIncome` 里 `CUSTOM_DATA → copyTag → getInt → bipush 100 → if_icmplt` → `CustomData.update` → `addToBalance(1)`。
- 两份 JSON 可解析：`zh_cn` 108 键 / `en_us` 84 键；旧文案（`价格100金币` / `45s内不会掉san` / `可与之叠加`）残留数 **0**。
- 根目录 `fengliang.jar` = **269718 字节 / SHA-256 `6ff16259c7b5fc2c418ef07f3d345b5ebbff57cbec3de72f8ffee28bc6fc4ad0`**，
  `unzip -t` 无错误；备份 `测试包备份/fengliang_20261114_1902.jar`。
- **未实机验证**：需确认 ① 商店镇静试剂显示 150 金币；② 买一次后立刻再点，actionbar 提示「还需等待约 240 秒」且不扣钱；③ 20 秒后药效结束（提示与 san 恢复）；④ 胆小鬼喝药后枪 CD 是 ×0.5 而非 ×0.25；⑤ 普通玩家喝药后枪 CD ×0.5；⑥ 栓绳刷满 100 金币后静默停发、换新栓绳恢复。

## 2026-11-14 19:51 · 镇静剂贴图替换 + 表演者手部动作与武器回放全面对齐

### 1. 镇静剂贴图

- `assets/fengliang/textures/item/sedative.png` 换成用户提供的新图（16×16 RGBA，351 字节）。
- 模型 `models/item/sedative.json` 未改（`layer0` 仍指向 `fengliang:item/sedative`），托盘 / 商店 / 手持共用同一张贴图，一处替换即全部生效。

### 2. 关键更正：`method_7840` 是 `releaseUsing`，不是 `onUseTick`

查 `loom.mappings` 确认上游物品方法的中介名对应关系：

| 中介名 | 官方名 |
|---|---|
| `method_7836` | `use`（右键按下） |
| `method_7840` | **`releaseUsing`（松手）** |
| `method_7853` | `getUseAnimation` |
| `method_7881` | `getUseDuration` |

刀、手雷、霰弹枪三者的真实效果全部写在 **`releaseUsing`** 里，也就是「按住蓄力、松手才生效」。此前按 `onUseTick` 推断的「每 tick 自动触发」是错的，已按松手口径重写录制与回放。

### 3. 手部动作：逐帧使用状态 + 挥动脉冲

旧版只有 `WINDUP` 相位会让客户端 `startUsingItem`，且写死主手，导致吃喝/格挡/弓/弩/望远镜/号角/刷子在皮套上都是自然下垂。

- `PerformerPuppetS2CPayload` 的编码从 6 段扩到 **11 段**，新增 `using`（0/1）、`activeHand`（M/O/-）、`useTimeLeft`、`swingSeq`、`swingHand`。
- 服务端 `ActivePlayback.computeVisual` 直接读 **录制帧**的 `usingItem / activeHand / itemUseTimeLeft` 下发，不再靠动作反推。
- 客户端 `PerformerPuppetEntity.fengliang$applyReplayState` 每 tick 对齐：需要使用时 `startUsingItem(hand)` 并写回 `useItemRemaining`（弓的拉弓进度因此正确），不需要时 `stopUsingItem()`；主副手都支持。
- 挥手：`swingSeq` 每次挥动自增并**立即**下发（不走 2 tick 节流）；客户端发现序号变化而自己没在挥手时本地补播一次，防止动画包被吞。
- `LivingEntity.stopUsingItem()` 已核对：客户端只会清 `useItem/useItemRemaining`，**不会**调用 `releaseUsing`，因此皮套不会误发刀刺包、也不会误生成手雷实体。

### 4. 挥手规则修正（不再「开枪抡手」）

`applyArmSwing` 只对真人确实会挥手的动作补挥动：左键普攻、空挥、下刀、投雷、方块交互。
枪击 / 狙击 / 霰弹枪开火 / 松手 / 长按类物品（刀、手雷、霰弹枪、弓、弩…）一律不补。

### 5. 刀：一刺一路由 + 左键改回原版攻击

- **录制**：刺击只认「松手」这一时刻（`KnifeItem.releaseUsing` 在客户端蓄满后找到目标才发 `KnifeStabPayload`，服务端再按 3 格结算）。`recordReleaseUse` 在 `charge >= 4` 时记一条带真实蓄力时长的 `KNIFE_STAB`；**录制时面前没人也照记**，回放时由执行器重新找目标（口径：举了刀就算一次下刀）。
- `KnifeStabPayloadMixin` 只保留「打到皮套就强制结束播放」，删除重复的 `BAYONET_STAB` 记录——同一次举刀不会再杀两个人，`charge=0` 抢位导致「举刀前摇丢失」的问题一并消失。
- **左键**：`performAttack` 按手持物分流。球棒 → 直接击杀（BAT 死因 + 球棒命中音效）；刀与其它物品 → `proxy.attack(target)` 走上游玩家攻击链（原版伤害 + 击退）。旧版对任何非球棒物品都无条件播 `ITEM_BAT_HIT` 再击杀，这就是「刀被误演成球棒伤害」的根因。

### 6. 手榴弹：真实投掷（角度 + 蓄力速度）

- 回放改为直接调上游 `GrenadeItem.releaseUsing(stack, level, proxy, maxUse - charge)`，由上游自己生成 `GrenadeEntity`：
  `power = 0.4 + 0.75 × (charge / 20)`，`shootFromRotation(thrower, yaw, pitch, 0, power, 1)`。
- 抛射位置与朝向取自代理玩家（每 tick 已被摆到录制轨迹上），因此角度等于录制时刻的视线；落点爆炸由实体自身结算，不再是「视线 6 格即时爆炸」。

### 7. 霰弹枪（`noellesroles:short_shotgun`）

- 新增动作 `SHOTGUN_FIRE`：录制在松手时记一条，`chargeTicks` = 已使用 tick，`>= 4` 才记（与上游 `releaseUsing` 门槛一致）。
- 回放调 `ShortShotgunItem.releaseUsing`，35° 扇面、射程随蓄力增长、火光粒子与枪声全部原样。
- 名称更正：霰弹枪注册名是 **`noellesroles:short_shotgun`**；刀 / 球棒 / 左轮 / 手雷 / 开锁器 / 撬棍在 `trainmurdermystery:` 下。

### 8. 构建与产物

- `gradle build --no-daemon` → `BUILD SUCCESSFUL`（33s）。
- 字节码核验：`encode` 描述符 11 参；`computeVisual` 调 `usingItem/activeHand/itemUseTimeLeft`；`applyArmSwing` 调 `isChargeWeapon`；皮套 `isUsingItem/startUsingItem/stopUsingItem/swing` + `useItemRemaining` 写回；`performAttack` 的 `held.is(BAT)` 分支后分别走 `Player.attack` 与 `killPlayer(BAT)+音效`；两处 `Item.releaseUsing` 调用的描述符为 `(ItemStack, Level, LivingEntity, I)`。
- 根目录 `fengliang.jar` = **275420 字节 / SHA-256 `aec98128948a511e290710db3e728dde4f228316e907c14e4687334e11082c1e`**。
- **未实机验证**：需确认 ① 皮套吃/喝/格挡/望远镜/弓/弩时手臂与真人一致；② 举刀时手臂抬起、松手落刀；③ 刀左键只击退、无球棒音效；④ 球棒左键击杀；⑤ 手雷按录制角度与蓄力飞出并爆炸；⑥ 霰弹枪松手开火、扇面击杀；⑦ 开锁器/撬棍挥手；⑧ 枪击不再附带挥手；⑨ 镇静剂新贴图在物品栏/手持/托盘三处显示正常。

## 2026-11-14 20:27 · 皮套手持物 / 手部挥动 / 音效 / 方块交互修复

### 1. 手持物与护甲不显示：上游把装备槽写成了黑洞

反编译上游 `PuppeteerBodyEntity` 后确认三个方法全是「假实现」：

| 方法 | 上游实现 |
|---|---|
| `getItemBySlot(EquipmentSlot)` | 恒返回 `ItemStack.EMPTY` |
| `setItemSlot(EquipmentSlot, ItemStack)` | 方法体只有一个 `return`，写了直接丢 |
| `getArmorSlots()` | 返回空表 |

因此早前每帧 `puppet.setItemSlot(...)` 加 `ClientboundSetEquipmentPacket` 广播全部无效：
客户端 `ItemInHandLayer` 拿到的永远是空栈，`PerformerPuppetRenderer.armPose()` 也恒为 `EMPTY`。
这就是「枪 / 刀 / 手雷 / 撬棍 / 开锁器 在皮套手上不显示」以及「手臂一直自然下垂」的直接原因。

**修法**（照参考源码 `MagicianPlaybackEntity`）：`PerformerPuppetEntity` 自管 6 个装备槽，
覆写 `getItemBySlot` / `setItemSlot` / `getArmorSlots` / `getHandSlots`。

- 槽位用 `EnumMap`（`EquipmentSlot` 含 `BODY`，数组会错位）。
- 字段**延迟初始化**：父类构造期若回调 `getItemBySlot`，字段初始化还没跑完会 NPE。
- `setItemSlot` 内部 `copy()`：录制帧之后可能继续改同一个 `ItemStack` 实例。

字节码核验：`method_6118` / `method_5673` / `method_5661` / `method_5877` 四个覆写均在产物中。

### 2. 手部不挥动：`updateSwingTime()` 根本没人调

`LivingEntity.updateSwingTime()` 会推进 `swingTime → attackAnim`，但**只有 `Player` 与 `Monster`
主动调用它**，普通 `LivingEntity` 从不调用。所以即使服务端 `puppet.swing(...)` 广播了动画包、
客户端 `swinging` 也置了 true，`attackAnim` 依旧恒为 0 → 模型上看不到任何挥动。

**修法**：`PerformerPuppetEntity.tick()` 的客户端分支补一句 `this.updateSwingTime()`，
位置放在 `super.tick()` 之后 —— `baseTick()` 已经把上一帧值存进 `oAttackAnim`，
这里推进本帧值，插值顺序与原版玩家完全一致。

另外保留一层「序号脉冲 + 渲染兜底」：

- 视觉包里的 `swingSeq` 变化时，客户端**无条件**重起一次本地 `swing(hand)`（不再等 `!swinging`），
  同时把本地计时器归零。
- 覆写 `getAttackAnim(float)` 返回 `max(原版, 本地进度)`。
  `LivingEntityRenderer.render` 正是用 `getAttackAnim(entity, partialTick)` 写
  `model.attackTime`，所以这一个覆写同时覆盖模型攻击动画与第三方渲染；
  动画包被动作优化类模组吞掉时，靠本地那一路兜住。

### 3. 使用状态在客户端根本不生效：`startUsingItem` 靠不住

反编译确认：

- `isUsingItem()` 读的是 `DATA_LIVING_ENTITY_FLAGS` 的**位 1**；
- `getUsedItemHand()` 读的是同一位段的**位 2**；
- 而 `startUsingItem()` 里那句 `setLivingEntityFlag(1, true)` 被 `!level().isClientSide` 包着 ——
  客户端调用时标志位根本不会置上。

后果是：上一版客户端虽然调了 `startUsingItem`，但 `isUsingItem()` 恒为 `false`，
`updatingUsingItem()` 每 tick 走 `stopUsingItem()` 分支把 `useItem` 清空。
于是渲染器的 `armPose()` 永远拿到 `EMPTY`，**吃 / 喝 / 格挡 / 弓 / 弩 / 举刀 / 举雷全都不抬手臂**。

**修法**：不再调 `startUsingItem`，直接写字段与标志位：

```java
this.useItem = getItemInHand(hand);
this.useItemRemaining = Math.max(1, useTimeLeft);
this.setLivingEntityFlag(1, true);                            // 正在使用
this.setLivingEntityFlag(2, hand == InteractionHand.OFF_HAND); // 用的是副手
```

退出时三个一起清。已核对的副作用：

- `updateUsingItem` 里 `completeUsingItem()`（会走 `releaseUsing` / `finishUsingItem`）
  被 `!level().isClientSide` 挡住，客户端即使剩余 tick 归零也不会误触发；
- `useItemRemaining` 每 tick 从录制值重写，`shouldTriggerItemUseEffects()` 因此按真实节奏
  输出咀嚼 / 饮用声与粒子。

### 4. 音效补齐

| 音效 | 之前 | 现在 |
|---|---|---|
| 左轮击锤咔哒 `ITEM_REVOLVER_CLICK` | 缺 | 补上，0.5F + 随机音高（与上游 `GunShootPayload$Receiver` 一致） |
| 近战命中 `PLAYER_ATTACK_STRONG` | 缺 | 补上：SRE 会拦下对玩家的伤害，`Player.attack` 里那段命中声只在 `hurt()` 真返回 true 时才走得到，实际只剩 `NODAMAGE` 闷响。现在攻击后比对血量，没掉血就补一记命中声 |
| 举刀 `ITEM_KNIFE_PREPARE` | 缺 | 补上：视觉相位**首次**进入 `WINDUP` 且 `fireType=KNIFE` 时播一次（用 `lastPhase` 去重） |
| 吃 / 喝 | 缺 | 装备修复后自动恢复：原版使用状态真的置上了（见 §3），`updatingUsingItem` → `triggerItemUseEffects` 自己播咀嚼/饮用声与粒子 |
| 门 / 活板门 / 栅栏门开关声 | 缺 | 由方块自身在 `useWithoutItem` 里播（见下节兜底） |
| 撬棍 `ITEM_CROWBAR_PRY` / 开锁器 `ITEM_LOCKPICK_DOOR` | 缺 | 由物品自身 `useOn` 播（见下节兜底） |

### 5. 方块交互兜底（空手开关门 / 撬棍 / 开锁器）

`ServerPlayerGameMode.useItemOn` 对「不在世界里的代理玩家」有一连串前置校验
（交互距离确认、模式判定、连接回包），任一环节不满足就返回 `PASS` ——
表现就是「门不开、撬棍不撬、一声不响」。

`performUse` 现在检查返回值，只有真的**没有** `consumesAction()` 时才走兜底：

- **空手** → `BlockState.useWithoutItem(level, proxy, hit)`：门 / 活板门 / 栅栏门 / 按钮 / 拉杆
  全部覆盖，双格同步与开关音效都由方块自己处理；
- **手持物品** → `ItemStack.useOn(new UseOnContext(proxy, hand, hit))`：
  撬棍、开锁器的效果与音效全部原样。

因为只在第一次失败时才走，不会重复开门。字节码核验：
`class_2680.method_55781`（`useWithoutItem`）与 `class_1799.method_7981`（`useOn`）。

### 6. 装备包广播改为全槽比较

`syncEquipmentToClients()` 原来只比较主手 / 副手，护甲变化不会补发。
现在维护 `Map<EquipmentSlot, ItemStack> lastSyncedEquipment` 全槽快照，任一槽变化就整包广播。

### 7. 构建与产物

- `gradle build --no-daemon` → `BUILD SUCCESSFUL`（14s / 12s / 14s，三轮）。
- 字节码核验：`method_6119 = updateSwingTime` 已在 `tick` 中调用；`method_6055 = getAttackAnim`
  已覆写且为 `max` 语义；`field_6277 = useItem`、`field_6222 = useItemRemaining`、
  `method_6085 = setLivingEntityFlag` 均已直接写入；执行器中 `ITEM_REVOLVER_CLICK` /
  `PLAYER_ATTACK_STRONG`（`class_3417.field_14840`）/ `useWithoutItem`（`class_2680.method_55781`）/
  `useOn`（`class_1799.method_7981`）均存在；
  `ActivePlayback.playPhaseSound` 引用了 `ITEM_KNIFE_PREPARE`。
- 根目录 `fengliang.jar` = **277805 字节 / SHA-256 `1972c11a3539aa902864fe3b0f5c36c9d271e2d8d2fff8d2870171944be026e7`**。
- **未实机验证**，进游戏需确认：
  ① 皮套手上显示刀 / 左轮 / 手雷 / 球棒 / 撬棍 / 开锁器 / 霰弹枪，护甲也对；
  ② 空手、持物、开枪时手臂动作与真人一致，挥动看得见；
  ③ 左轮先咔哒再枪响；
  ④ 举刀有「唰」的一声，落刀有刺击声；
  ⑤ 刀左键只有命中声与击退、无球棒音效；
  ⑥ 空手右键门能开关且有声音；
  ⑦ 撬棍撬门、开锁器开锁都生效并有各自音效；
  ⑧ 吃 / 喝时皮套有咀嚼声与粒子，且**没有**真的被「吃掉」（物品数量不变、无下游效果）。

---

### 2026-11-14 21:41 · 总根因：上游把皮套渲染器整个换掉了（手持物 / 抬臂 / 挥手全中）

**现象**（上一版实测）：枪只有抬臂没有模型、刀蓄力手不抬、手雷与霰弹枪没有模型，但声音与粒子都正常，护甲却显示正常。

**根因**：上游 `io.wifi.starrailexpress.mixin.client.EntityRendererDispatchMixin`（注册在
`starrailexpress.mixins.json`，`required=true`）在 `EntityRenderDispatcher.getRenderer`
（`method_3953`）的 `HEAD` 上注入且 `cancellable=true`：只要
`entity instanceof PuppeteerBodyEntity`，就 `setReturnValue(上游自己的 PuppeteerBodyEntityRenderer)`
并取消原方法。它按 `skinProfile` 的粗细模型从私有静态表里取实例，**完全不查
`EntityRenderers` 注册表** —— 因此 `PerformerPuppetRenderer` 自注册以来一次都没被执行过。

上游那个渲染器的两个决定性特征（字节码核验）：

1. 构造函数里 **0 个 `addLayer`**：人形是手写 `render → renderBody → doRender` 画的，
   没有 `ItemInHandLayer`，护甲也是它自己画的 —— 所以只有护甲"看起来没坏"；
2. 它自己覆写了 `getAttackAnim` 并恒返回 0 —— 把实体上的挥手进度整个吞掉。

四个症状因此一一对上：持物层不存在（无模型）、我们的 `armPose()`（`SPEAR → THROW_SPEAR`）
没跑（刀不抬臂）、`getAttackAnim` 被上游置 0（看不见挥手）；枪会抬臂是因为上游
`BipedEntityModelMixin` 注入的是 `HumanoidModel`，与渲染器无关。

**改法（方案 A）**：新增 `mixin/client/PuppeteerRendererDelegateMixin`，注入
`PuppeteerBodyEntityRenderer.render` 的 `HEAD`（`cancellable`），命中 `PerformerPuppetEntity`
就 `cancel()` 并转调 `PerformerPuppetRenderer.instance().render(...)`。

- **为什么不去抢 `getRenderer`**：那是同一个 `HEAD` 点上两个 `cancellable` 注入器争先后，
  取决于 mixin 应用顺序，结果不确定；上游渲染器的 `render` 入口只有它自己的注入器，
  没有竞争，确定性最强。
- **为什么保留继承 `PuppeteerBodyEntity`**：上游 `RoleNameRenderer` 的伪装名 HUD、
  `InstinctManager` 高亮、枪 / 刀对皮套的命中判定、回合结束清理全部靠 `instanceof` 生效，
  继承关系一动就会集体失效（参考源码 `MagicianPlaybackEntity` 正是 `extends LivingEntity`，
  代价是自己写 `MagicianPlaybackNameHud`）。
- `PerformerPuppetRenderer` 增加 `private static volatile instance` 与
  `public static PerformerPuppetRenderer instance()`；实例由
  `EntityRendererRegistry.register` 的工厂在 `EntityRenderDispatcher.reload()` 时构造并写下，
  资源重载会刷新；尚未构造时 `return` 退回上游渲染，不出黑块。
- `fengliang.mixins.json` 的 `client` 段注册 `client.PuppeteerRendererDelegateMixin`。

**字节码核验**：

- 上游生产包 `PuppeteerBodyEntityRenderer` 同时存在
  `render(Lorg/agmas/noellesroles/content/entity/PuppeteerBodyEntity;FFLclass_4587;Lclass_4597;I)V`
  与桥接 `method_4054(class_1309,FF,...)V`，注入按名字 `render` 命中具体那个，无歧义；
- 构建产物里 `@Inject(method=["render"], at=HEAD, cancellable=true)`、
  `@Mixin(value=PuppeteerBodyEntityRenderer)` 均保留；
- 回调描述符已完整重映射为
  `(Lorg/agmas/noellesroles/content/entity/PuppeteerBodyEntity;FFLnet/minecraft/class_4587;Lnet/minecraft/class_4597;I)V`，
  与本模组调用 `PerformerPuppetRenderer.render(...,class_4587,class_4597,I)` 一致。

**构建与产物**：`gradle build --no-daemon` `BUILD SUCCESSFUL`。
根目录 `fengliang.jar` = **286258 字节 / SHA-256 `881ffeb285eb17c6ae02137b7f6e0655657fa5b2b55b1e5c1fafbfc0277cfc31`**，
备份 `测试包备份/fengliang_20261114_2140.jar`。

**未实机验证**，进游戏需确认：① 枪 / 手雷 / 刀 / 开锁器 / 撬棍在皮套手上出现；
② 刀蓄力时手臂抬起（`THROW_SPEAR`）、手雷蓄力（`BOW_AND_ARROW`）；③ 挥刀 / 撬门看得见挥动；
④ 护甲仍显示且不重复叠画；⑤ 皮肤与伪装名正常；⑥ 状态包里的服务端 / 客户端两行诊断值对得上。

---

## 2026-11-14 22:35 · 皮套尸体「一直扭着头」：添加实体包用的是入世界前的朝向快照

**现象**：皮套被武器击杀后留下的尸体，头部与身体朝向永久错开（扭着头，且不会自愈）。
玩家死亡留下的普通尸体正常。

**根因（字节码级）**：

1. `ClientboundAddEntityPacket(entity, serverEntity)` 里的位置与朝向**不取实体实时值**，而是取
   `ServerEntity` 缓存的快照 —— `getPositionBase()` / `getLastSentXRot()` / `getLastSentYRot()` /
   `getLastSentYHeadRot()`：
   ```
   61: invokevirtual ServerEntity.getLastSentXRot()F
   63: invokevirtual ServerEntity.getLastSentYRot()F
   70: invokevirtual ServerEntity.getLastSentYHeadRot()F
   ```
   而 `ServerEntity` 的构造函数在 `addFreshEntity` **内部**就把
   `lastSentYRot / lastSentYHeadRot = entity.getYRot() / getYHeadRot()` 记下了。
2. 旧代码调 `GameUtils.spawnBodyEntity(...)`（内部已完成 `addFreshEntity`），
   **之后**才 `body.absMoveTo(..., headYaw, 0)` + `body.setYHeadRot(headYaw)`，
   所以快照里留的是「伪装玩家当时的朝向」。
3. 客户端收包时 `LivingEntity.recreateFromPacket` 把 `yBodyRot / yBodyRotO / yHeadRot / yHeadRotO`
   **四个字段全写成包里的 `getYHeadRot()`**。
4. 下一 tick `ServerEntity.sendChanges()` 发现头朝向与快照不同，补发
   `ClientboundRotateHeadPacket`，把客户端 `yHeadRot` 改成皮套朝向；但 **`yBodyRot` 没有任何
   数据包能再改**（只有添加实体包能写一次）。
5. `PlayerBodyEntityRenderer.render` 取 `netHeadYaw = lerp(yHeadRotO,yHeadRot) - lerp(yBodyRotO,yBodyRot)`，
   于是恒为 `皮套头部朝向 − 伪装玩家朝向`。而尸体静止时 `LivingEntity.tick()` 里
   `tickHeadTurn` 的目标就是自身 `yBodyRot`（只有移动 / `attackAnim>0` 才改），
   所以这个偏差**永久存在**。

**改法（方案 E：自建尸体，入世界前定朝向）**：

- 不再调 `GameUtils.spawnBodyEntity`，新增 `PerformerPlaybackManager.spawnPuppetCorpse(...)`：
  用 `TMMEntities.PLAYER_BODY.create(level)` 自建，复刻上游字段
  （`Attributes.SCALE` 体型、`setKillerUuid`、`setDeathReason`、`setPlayerUuid`、
  `setOwnerName(scoreboardName)`、`playerRole` + `component.sync()`），
  但把 `moveTo(x,y,z,yaw,0)` / `setYRot(yaw)` / `setYHeadRot(yaw)` / `setYBodyRot(yaw)`
  **全部放到 `addFreshEntity` 之前** —— 快照一开始就是死亡姿态，客户端 `yBodyRot` 与
  `yHeadRot` 同值，头部与身体自然对齐。
- 朝向取 `puppet.getYRot()`（录制帧的 `yaw`，即视线 yaw），与上游对真人尸体用
  `player.getYRot()` 的口径一致；不再用会把头拧歪的 `getYHeadRot()`。
- 顺带修掉「尸体先在伪装玩家身边闪一帧再瞬移」的跳变（位置也进了快照）。
- **故意不调 `setCorpseInventoryFromPlayerInventory`**：上游那条路径是「玩家真的死了」，
  而这里的 victim 是**活着**的伪装目标，把活人背包装进尸体等于开一个「掏活人背包」的漏洞。
  另外 `SREConfig` 依赖 autoconfig，编译期不在 classpath，也不该为此引入新依赖。

**字节码核验**（`javap -p -c build/classes/.../PerformerPlaybackManager.class`）：

```
109: PlayerBodyEntity.moveTo(DDDFF)V
116: PlayerBodyEntity.setYRot(F)V
123: PlayerBodyEntity.setYHeadRot(F)V
130: PlayerBodyEntity.setYBodyRot(F)V
136: ServerLevel.addFreshEntity(Entity)Z      ← 顺序确认：先定朝向，再入世界
163: SRERole.identifier() → putfield PlayerBodyEntityComponent.playerRole
171: PlayerBodyEntityComponent.sync()V
```

**构建与产物**：`gradle build --no-daemon` `BUILD SUCCESSFUL`。
根目录 `fengliang.jar` = **284457 字节 / SHA-256 `761505594fc43cd2cac32122ca769252965b7402155c4e4b7c599bbe2d0ec5f3`**，
备份 `测试包备份/fengliang_20261114_2235.jar`。

**未实机验证**，进游戏需确认：① 皮套尸体头部与身体朝向一致、不再扭头；
② 尸体躺在皮套死亡位置（死亡帧坐标 + 视线前移 1 格），不再先闪一帧再瞬移；
③ 尸体皮肤 = 伪装目标、职业显示表演者、死因显示击杀武器；
④ 普通玩家死亡留下的尸体外观未受影响。

## 2026-11-14 22:50 · 表演者 HUD 从「屏幕中下方三行」改为「右下角 Dream 式状态块」

**需求**：删掉屏幕下方那三行字，改到右下角（即更好的 Dream 技能 HUD 的位置），字体与颜色和 Dream 一致；
第一行 `当前选择玩家:%s`，第二行按状态切换，第三行只在录制/播放中出现。

**位置 / 字体 / 颜色口径**（对上游 `org.agmas.noellesroles.client.hud.UnifiedSkillHud` 字节码实测，
Dream 与更好的 Dream 的 `showOnHud(true)` 技能都走它）：

```
右边缘              = guiWidth - 6
最后一行文字底边    = guiHeight - 20     （整块底部锚定，多出第三行时整体上移）
行距                = 13                 （ROW_H）
字体                = mc.font 默认字号，drawString(..., true) 带阴影
TEXT   = 0xFFFFF4DC   正文米白
MUTED  = 0xFF9E8B6E   次要灰
GOLD   = 0xFFD4AF37   强调金（录制中 / 播放中）
GREEN  = 0xFF72C17B   就绪绿（可录制 / 可播放）
BLUE   = 0xFF5EB7D8   冷却蓝
```

**文案与状态优先级**（与服务端 `PerformerProvider.handleAbility` 完全一致，
否则会出现「实际在播录像、HUD 却提示去录制」的错位）：

| 优先级 | 条件 | 第二行 | 第三行 |
|---|---|---|---|
| 1 | `recordSeconds > 0` | `录制中，剩余 %s 秒后结束`（金） | `按下 %s 键以提前结束录制`（灰） |
| 2 | `playbackSeconds > 0` | `播放中，剩余 %s 秒后结束`（金） | `按下 %s 键以提前结束播放`（灰） |
| 3 | `hasReadyRecording` | `按下 %s 键以进行播放`（绿） | — |
| 4 | `cooldownSeconds > 0` | `能力在 %s 秒后可用`（蓝） | — |
| 5 | 其余 | `按下 %s 键以进行录制`（绿） | — |

第一行固定 `当前选择玩家:` + 伪装目标名（未选时显示「未选择」），正文色。
`%s` 取自 `NoellesrolesClient.abilityBind.getTranslatedKeyMessage()`（上游默认 **G**），
取不到时回退字面 `G`；表演者不新增 KeyMapping。

**顺带清理**：`PerformerProvider.tickStatus(...)` 是死代码（全项目 0 个调用点，
那条每秒动作栏 `表演者 | 目标 X | 录制中 | N 秒` 早已不会出现），方法连同只被它使用的
5 条 lang key（`hud.fengliang.performer.status/recording/playing/ready/idle`）一并删除。

**改动文件**：`client/PerformerHud.java`、`PerformerProvider.java`、`lang/zh_cn.json`、`lang/en_us.json`。
旁观/创造视角的 `[皮套]` 标签绘制（`renderPuppetLabels`）未动。

**构建与产物**：`gradle build --no-daemon` `BUILD SUCCESSFUL`。
根目录 `fengliang.jar` = **284969 字节 / SHA-256 `7ba1e043f69ace67db0a49e8b665b29334c34ddf19b96c36caa525316cff012f`**，
备份 `测试包备份/fengliang_20261114_2245.jar`。

**未实机验证**，进游戏需确认：① 屏幕中下方旧三行消失；② 冷却期第二行为蓝色「能力在 N 秒后可用」；
③ 冷却走完变绿「按下 G 键以进行录制」；④ 录制中三行、第二行金色倒计时；
⑤ 录完显示绿色「按下 G 键以进行播放」（即使冷却仍在也应显示播放提示）；
⑥ 播放中三行；⑦ 播完回到蓝色冷却；⑧ 大 GUI 缩放下右下角与快捷栏是否贴边过挤。

---

## 2026-11-15 · 胆小鬼 / 表演者完整文案与「联动」页签

用户提供了两个角色的完整文案（名称、开场公告、简介、详细介绍、商店、故事），并要求**新增一栏「联动」**。经逐项确认后执行，未改动任何机制代码。

1. **介绍界面从 1 页扩到 3 页**：`CowardProvider` / `PerformerProvider` 的 `.book(RoleBookContent.of(...))` 由单页改为三页 —— 「角色名」页（`book.<role>.title` + `body`）、「故事」页（`book.<role>.story.*`）、「联动」页（`book.<role>.collab.*`）。habitrain_core 的 `RoleIntroduceScreenMixin` 把每个 `RoleBookPage` 变成一个 `RoleBookTextTab`，页签顺序即数组顺序。
2. **每个角色新增 6 个键**：`book.<role>.title/body`、`book.<role>.story.title/body`、`book.<role>.collab.title/body`；联动页标题中文「联动」、英文「Crossover」。
3. **公告键补齐**：`announcement.star.role.<path>` / `announcement.star.goals.<path>`（链路 `AnnouncementWelcomePayload` → `RoleAnnouncementTexts.getFromName` → `RoundTextRenderer.startWelcome`，固定 280 tick）。**此前九个附属角色的这两个键全为空**，本次只补这两个角色，其余七个仍空。
4. **各处文案同源**：`role.<role>.description` / `.simple` / `.objectives` 与 `book.<role>.body` 写同一段全文（保留空行分段），角色列表、审判书、介绍界面三处一致；既有句子（含「球棒」那句）的字面按用户要求原样保留。
5. **语言文件规模**：`zh_cn.json` 103 → **115** 键，`en_us.json` 79 → **91** 键；保持 UTF-8 无 BOM、CRLF 写回，写完全文 json 解析 + diff 复核，无乱码、无键丢失。
6. 替换前备份 `测试包备份/fengliang_20261115_1415_v2lang_before.jar`。

**未实机验证**，进游戏需确认：① 两个角色介绍界面各 3 个页签，切换与滚动到底正常；② 开局公告显示角色名与目标句；③ 英文环境下「Story / Crossover」不被截断。

---

## 2026-11-15 · 球棒左键击杀补记（录制侧）

**现象**：录像里表演者挥球棒把人打死，回放时只有挥手、没有人死。

**根因**（字节码级）：上游 `PlayerEntityMixin` 用 `@WrapMethod("attack")` 把整个 `Player.attack` 包住；`ServerPlayerEntityMixin` 在包裹层里对「主手球棒 + 蓄力满 + 目标是玩家」直接 `killPlayer(..., DeathReasons.BAT)` 后**不再调用原方法**（真人听到的球棒命中音也是那一层播的）。录制钩子挂在 `Player.attack` 的 HEAD，于是这次攻击永远收不到，录像里只剩 `SWING_MAIN_HAND`，回放自然没人死。

**改法**：新增 `mixin/GameUtilsKillMixin`，注入 `GameUtils.killPlayer(Player, boolean, Player, ResourceLocation)` 的 HEAD，由 `PerformerServerHooks.recordBatKill` 在「击杀者正在录制 + 死因 == `DeathReasons.BAT` + 主手确实拿 `TMMItems.BAT`」时补记一条 `ATTACK`，`PerformerPlayerComponent.recordAttackOnce()` 负责同 tick 去重（5 参重载最终也转到 4 参，重复触发由去重挡住）。

**只认 BAT**：枪 / 刀 / 霰弹枪的击杀各有专属动作（`GUN_SHOOT` / `KNIFE_STAB` / `SHOTGUN_FIRE`），在这里一并记 `ATTACK` 会让回放把同一次击杀结算两遍。`fengliang.mixins.json` 登记 `GameUtilsKillMixin`。

---

## 2026-11-15 23:43 · 皮套真枪械弹道 + 披风（含 EMF）+ 表演者可见对局时间

### 一、弹道改成上游真弹道

**现象**：皮套开枪喷的是一串粒子（旧的 `spawnBulletTrail`，用 `ParticleTypes.CRIT` 连点），不是上游那种粗线弹道。

**上游真实链路**：`GunFireTracerMixin` / `SniperFireTracerMixin` 在 `GunShootPayload` / `SniperShootPayload` 接收器 HEAD 上调用 `GunTracers.broadcast(shooter, target, 射程)`，服务端组一个 `GunTracerS2CPacket(shooterId, x, y, z)` 只发给 `PlayerLookup.tracking(shooter)`；客户端 `GunTracerRenderer.onPacket` 用 `level.getEntity(shooterId)` 的眼睛位置画 `THICK_LINES` 粗线，8 tick 淡出，**找不到实体直接 return**。它根本不是抛射物。

**改法**：删掉粒子轨迹，新增 `PerformerActionExecutor#broadcastGunTracer` 直接组包发送，`shooterId` 填**皮套实体 id**。不能直接调 `GunTracers.broadcast`：它第一个参数是 `ServerPlayer`，而回放用的 `PerformerPlaybackFakePlayer` 没有入世界，客户端按 id 找不到实体就一条线都画不出来。落点与上游一致：有目标取目标包围盒中心，没目标沿视线走兜底射程（左轮 30 格、狙击 200 格）。收件人是 `PlayerLookup.tracking(puppet)`，表演者本人不在集合里时补发一份，避免同一发画出两条线。开关读上游 `NoellesRolesConfig.instance().gunTracerEffect` —— 该配置类 implements `me.shedaniel.autoconfig.ConfigData`，Cloth Config 不在编译类路径，只能反射；反射失败按「开」处理（与上游默认一致）。

### 二、披风

- **为什么不能直接用原版 `CapeLayer`**：它泛型写死 `AbstractClientPlayer`，皮套塞不进去。新增 `client/PuppetCapeLayer`，把原版 `CapeLayer.render` 的数学逐行搬过来（cloak 阻尼滞后、按 `yBodyRot` 摆、`walkDist` 正弦、bob），皮肤取与身体同一份 `resolveSkin().capeTexture()`；原版四个提前返回全部保留（不可见 / 没披风 / 胸甲是鞘翅）。
- `PerformerPuppetEntity` 新增 cloak 滞后坐标、`bob`、`walkDist/walkDistO`，在 `tick` 里维护，口径与上游 `AbstractClientPlayer` 一致。
- **EMF 适配**（`client/EmfCapeSupport`）：EMF 2.0.2 起支持只含 `cloak` 一个部件的 `player_cape.jem`，命中时在 `PlayerModel.renderCloak` 的 HEAD **cancel 原版**改画自己那份；但 `MixinCapeModels.emf$RenderCustomModelOnly` 第一件事就是 `EMFState.emfEntity() instanceof Player`，皮套不是 Player → 「装了 EMF + 资源包带 `player_cape.jem`」时披风**整片消失**（原版被 cancel、EMF 又不画），这才是「披风不适配 EMF」的真实原因。这里按 EMF 自己的构造参数反调 `EMFManager#injectIntoModelRootGetter(模型层 minecraft:player / cape, 默认根)`，只有返回的根**确实是 `EMFModelPartRoot`** 才取 `cloak` 子部件 —— 少了这层校验，EMF 的默认包装根也会命中，结果反而是「装了 EMF 但没有自定义披风」的玩家失去原版摆动。EMF 是客户端可选依赖，全程 `Class.forName` + `Method.invoke`，任何一步失败静默退回原版披风。
- `mixin/client/PlayerModelCloakAccessor`：EMF 命中时会把原版 cloak 的绘制整段 cancel，用它取 `cloak` 部件绕过去。
- `PerformerPuppetRenderer` 构造函数（`EntityRenderDispatcher.reload()` 时重建）里调 `EmfCapeSupport.invalidate()`，避免资源重载后还拿着重载前的 `ModelPart`。
- **已知妥协**：这样画的是 EMF 的**静态**披风模型；EMF 的自定义披风动画依赖它自己的渲染状态栈（`ETFState` 里塞一个 Player），非 Player 实体拿不到，要动画得伪造那份状态，风险远高于收益，暂不做。

### 三、对局时间

v2 的 `RoleCompatibilityProfile` 没有 `canSeeTime` 项，杀手阵营默认 `false`，表演者一直看不到对局时间。拿到 `SRERole` 后直接 `performerRole.setCanSeeTime(true)`。

**改动文件**：`PerformerProvider`、`PerformerActionExecutor`、`PerformerPuppetEntity`、`client/PuppetCapeLayer`（新增）、`client/EmfCapeSupport`（新增）、`mixin/client/PlayerModelCloakAccessor`（新增）、`client/PerformerPuppetRenderer`、`fengliang.mixins.json`。替换前备份 `测试包备份/fengliang_20261115_2343_before_cape.jar`。

**未实机验证**，需确认：① 皮套开枪有粗线弹道、起点在皮套眼睛位置；② 关掉上游 `gunTracerEffect` 后既无弹道也无残留粒子；③ 皮套有披风、走动会摆、坐下不穿模；④ 装 EMF + 带 `player_cape.jem` 的资源包时披风仍在（静态）；⑤ 卸掉 EMF 的客户端走原版摆动披风；⑥ 表演者屏幕上能看到对局时间。

---

## 2026-11-16 00:08 · 皮套姿态与碰撞箱对齐录制帧

**现象**：皮套游泳 / 坐在船或座位上 / 趴下时是「竖直站着摆手脚」；蹲下与趴下时碰撞箱仍是 0.6×1.8，既打得中、也挡得住。

三条根因彼此独立：

1. **游泳**：原版这段数学只存在于 `PlayerRenderer.setupRotations` 的游泳分支；`LivingEntityRenderer.setupRotations` 只有「颤抖 / 死亡 / 旋转攻击 / 睡觉 / 倒吊」，**完全没有 SWIMMING 分支**，而皮套的父渲染器正是后者。四肢由 `swimAmount` 驱动是对的，整个身体却没趴下去。
2. **坐姿**：`LivingEntityRenderer.render` 在 `setupAnim` 之前写 `model.riding = entity.isPassenger()`，而皮套只是复刻轨迹、从不是真正的乘客。
3. **碰撞箱**：`Entity.getDimensions(Pose)` 是 `final`，唯一可介入点是 `getDefaultDimensions(Pose)`，而 `LivingEntity` 的实现压根不看 pose，直接返回 EntityType 的固定尺寸（注册的 0.6×1.8）。

**改法**：

- **姿态写入口**：新增 `PerformerPuppetEntity#setReplayPose(Pose)` —— 不能只调 `setPose`，那个方法只往 `entityData` 写值，服务端本端的 `dimensions` 不会跟着变（客户端要靠 `onSyncedDataUpdated` 才 refresh），服务端每 tick 直接摆坐标就会一直用旧包围盒，命中判定也跟着错。所以 pose 真正变化时补一次 `refreshDimensions()`。
- **游泳 / 爬行**：`PerformerPuppetRenderer#setupRotations` 逐行照抄原版 —— `swimAmount` 平滑到 `-90 - 俯仰`（水里，跟视线抬头低头）或固定 `-90`（爬行），`isVisuallySwimming()` 时再下移 1 格、后移 0.3 格，把模型对准碰撞箱中心。
- **坐姿**：新增内部类 `PuppetPlayerModel extends PlayerModel`，在 `setupAnim` 里按录制帧的 sitting 覆盖 `riding`（当时渲染用的还是自烘模型）。
- **碰撞箱**：录制帧新增 `width / height / eyeHeight`，`capture` 取 `player.getDimensions(pose)` 的**实际值**（不是 EntityType 固定值）；覆写 `getDefaultDimensions(Pose)` 返回录制值，`Pose.SLEEPING` 由原版特判（0.2×0.2）自己处理；`setReplayDimensions` 在尺寸变化时 `refreshDimensions()`。皮套 scale 恒为 1，存原值不会被二次缩放。
- **同步**：`PerformerPuppetS2CPayload` 在既有字段尾部追加 `sitting` 与宽 / 高 / 眼高（千分之一格取整，避免浮点文本跨平台差异），`PerformerClientPuppetState` 解析后由 `PerformerPuppetEntity#tick` 的客户端分支写入实体。本模组客户端强校验，不需要兼容旧客户端。
- `PerformerPlaybackManager#applyEntityFrame` 改为调 `setReplayPose` / `setReplaySitting` / `setReplayDimensions`（`puppet` 字段类型是上游父类，需 `instanceof` 造型）。

**已知妥协**：坐姿只是把腿折叠，不真的骑乘，不会贴合船体 / 座位模型；睡觉朝向缺数据时退回原版默认朝向。

替换前备份 `测试包备份/fengliang_20261116_0008_before_pose.jar`。

**未实机验证**，需确认：① 皮套游泳时身体平趴、爬行同姿态；② 坐船 / 坐座位时双腿折叠；③ 蹲下 / 趴下时碰撞箱与真人一致（能打到、能挤过 1 格高缝隙）；④ 姿态来回切换不闪、不抖。

---

## 2026-11-16 21:35 · 皮套透视统一平民色 + 3D 皮肤层改用真人模型

### 一、透视配色

**口径（用户最终确认）**：皮套一律按**平民阵营**上色，表演者本人、在场玩家、死亡旁观者看到的是同一个颜色，伪装成杀手也不翻红。

**为什么需要新类**：上游 `InstinctManager.getInstinctHighlight` 的着色主分支是 `target instanceof Player`，皮套不是 Player，永远落到兜底，拿不到与真人同源的配色。

**为什么不写 mixin**：上游已留扩展点 —— `CommonInstinctEvents.ALIVE_COMMON_BEFORE_EVENT` 与 `SPECTATOR_COMMON_EVENT`；`getCommonAliveInstinct` 拿到 `BEFORE` 的第一个结果后，只要 `isCustom()` 就**立即返回**，不再走任何默认判定。新增 `client/PerformerInstinctColor`，命中 `PerformerPuppetEntity` 就返回 `custom(TMMRoles.CIVILIAN.color())`；平民职业取不到色时兜底 `0xFF55FF55`。颜色直接取上游平民职业的 `color()`，上游以后调平民配色，皮套自动跟着变。

### 二、3D 皮肤层

**现象**：皮套皮肤始终是扁平的原版模型；资源包 `FA+Player-v1.0.zip`（FreshLX Player Add-on，CEM 模型 + `.jpm` 动画）的立体皮肤层与换装对真人有效、对皮套无效。

**根因**：立体皮肤层与全套 CEM 动画都挂在 `ModelLayers.PLAYER` 烘焙出来的那份模型上，而这份模型被 EMF 在 `EntityModelSet.bakeLayer` 的 RETURN 替换成自己的 `EMFModelPartRoot`。我们自烘走的虽然也是同一条路，但只要有偏差（EMF 的层创建次数上限、资源重载时序、另一份实例的 variant 状态）拿到的就是原版扁平模型。另外上游皮套用的是 `TMMModelLayers.PLAYER_BODY / PLAYER_BODY_SLIM`，EMF 找 `player_body.jem` 找不到也会回落原版 —— 这是 3D 层「一直缺失」的真因。

**改法**：不再自烘，改为**借真人那一份模型**。`PerformerPuppetRenderer#borrowPlayerModel` 从 `minecraft.level.players()` 里挑皮肤粗细（`skin.model()`）相同的真人，经 `EntityRenderDispatcher.getRenderer` 取他的 `PlayerRenderer.getModel()` 直接复用；换世界（含退出到主菜单、重连）时与 `minecraft.level` 比对后清缓存重借，借不到（单人 / 全场同一粗细）才回落自烘。共用一个模型是原版常态 —— 同粗细的玩家本来就共用 `playerRenderers` 里同一个 `PlayerRenderer` 与同一个 `PlayerModel`，每帧 `selectPlayerModel` + `setupAnim` 都会把姿态重设一遍，不引入新问题。

**连带修正**：模型不再是我们的 `PlayerModel` 子类，原先靠子类覆写的 `riding`（坐姿）失效 → 抽出 `mixin/client/PlayerModelRidingMixin`，在 `PlayerModel.setupAnim` 的 HEAD 里对皮套写 `riding`。取 HEAD 而不是 TAIL：方法内先做 `jacket/sleeve/pants/hat.copyFrom(...)` 再调 `super.setupAnim` 摆腿，只有在此之前写入，腿才会折叠。`riding` 声明在 `EntityModel` 且是 `public`（`HumanoidModel` / `PlayerModel` 没有重新声明），因此不用 `@Shadow`（它只解析目标类自身声明的成员），直接造型访问即可。原 `PuppetPlayerModel` 内部类随之删除。

**改动文件**：`client/PerformerInstinctColor`（新增）、`client/PerformerPuppetRenderer`、`mixin/client/PlayerModelRidingMixin`（新增）、`fengliang.mixins.json`。

**产物**：`gradle build --no-daemon` `BUILD SUCCESSFUL`；根目录 `fengliang.jar` = **308599 字节 / SHA-256 `9aed2716ba2c069807268b269d1f7666da7a2cfa09cebdade8d29399e7eb4e19`**（与 `build/libs/fengliang-1.0.0.jar` 一致），替换前备份 `测试包备份/fengliang_20261116_2135_before_emfmodel.jar`。

**未实机验证**，需确认：① 皮套透视一律平民绿、杀手伪装时不翻红、旁观者同色；② 皮套皮肤有立体层（帽子 / 外套 / 袖口厚度）且与真人一致；③ 装 EMF + `FA+Player-v1.0.zip` 时皮套与真人外观相同；④ 借模型后不出现「皮套套用别人皮肤 / 粗细」的错配；⑤ 坐姿仍正常（riding mixin 生效）。

---

## 2026-11-17 · 七个角色出生概率 75% → 80% + 皮套行走动画按真实位移推进

两个互不相关的改动，均经用户逐项选定后执行。

### 一、出生概率 75% → 80%（只七个角色）

用户口径：**只把七个 75% 的角色抬到 80%**；静默猎手保持 40%，更好的 Dream 保持「无条件进池」；King 的 `occupiedRoleCount = 0` 补抽机制不动（保留「有 King 的对局警长总数 = 杀手 + 1」）。

1. `FengLiangMod.SPAWN_ENABLE_CHANCE` 7500 → **8000**。该常量是 `applySpawnFix()` 写回 `SpawnInfoConfig` 时七个角色共用的默认概率，改一处即覆盖配置写回。
2. 七个 Provider 的 `RoleSpawnProfile.enableChance(7500)` 全部改为 8000：`NunProvider` / `KingProvider` / `IceCreamLiProvider` / `CottonAdminProvider` / `CottonCarrierProvider` / `PerformerProvider` / `CowardProvider`。
3. `RoleRuntimeFix.SPECS` 里这七个角色的 `chance` 同步 7500 → 8000；`silent_hunter` 仍 `4000`、`better_dream` 仍 `-1`。
4. **未改动**：`occupiedRoleCount`（King 仍为 0）、每局强制写回与 `unblock()`、人数门槛（`minEnabledPlayer / maxEnabledPlayer = -1`）、静默猎手与更好的 Dream 的刷新路径。

### 二、皮套行走动画（装材质包时「脚在滑行」）

**现象**：装 `FA+Player-v1.0.zip`（CEM 模型 + `.jpm` 动画）后，皮套跑步时腿摆得比身体移动慢，脚像踩滑了；不装材质包看不出问题。

**根因**：原版 `LivingEntity.calculateEntityAnimation` 量的是 `getX() - xo`（`xo` 由 `baseTick` / `absMoveTo` 写），再交给 `updateWalkAnimation`。皮套不是靠输入走路的，它每 tick 被 `PerformerPlaybackManager#applyFrame` 用 `setPos` 直接摆到录制坐标上，位移包落到客户端的时机与应用帧的先后都不固定，量出来的位移偏小 → limbSwing 推进慢。原版 `PlayerModel` 只做 `cos(limbSwing * 0.6662)`，偏一点只是幅度小些；而 CEM 的走跑循环直接读 `limb_swing`（`var.ls = (limb_swing + ls_offset) * 0.58 + pi/2`），并且要 `limb_speed > 0.63` 才切到 run 姿态，误差因此被放大成「滑步」。

**改法**：`PerformerPuppetEntity` 自己记上一 tick 坐标，在 `tick()` 里按真实水平位移推进同一条 `walkAnimation`，公式与原版完全一致（`min(位移 × 4, 1)`，再按 0.4 平滑）；同时把 `updateWalkAnimation(float)` 覆写成空实现，避免同一 tick 被推两次。双端都推：服务端坐标由回放驱动、客户端由位移包驱动，各自量到的都是本 tick 的真实位移。

**改动文件**：`PerformerPuppetEntity`、`FengLiangMod`、`RoleRuntimeFix`、七个 Provider、`README.md` 正文四处出生概率。

**产物**：`gradle build --no-daemon` `BUILD SUCCESSFUL`；根目录 `fengliang.jar` = **308953 字节 / SHA-256 `648f695901a19fb3fe5be69262760d320fa2c81875da41b93b6f703006c6e4fa`**（与 `build/libs/fengliang-1.0.0.jar` 一致），替换前备份 `测试包备份/fengliang_20261117_2135_before_walkanim_80pct.jar`。`javap` 核对：七个 Provider 各含 `sipush 8000`、`FengLiangMod` 内联七处 8000、`RoleRuntimeFix` 七处 8000 且 `4000` / `-1` 未变；`PerformerPuppetEntity` 含 `fengliang$tickReplayWalkAnimation` 与 `updateWalkAnimation` 覆写。

**未实机验证**，需确认：① 装材质包后皮套跑步腿频与真人一致、不再滑步；② 不装材质包时原版摆动未被改坏；③ 站立不动时腿能停住（不抖）；④ 多人局统计七个角色出现率接近 80%，静默猎手仍约 40%、更好的 Dream 仍每局进池。

## 2026-11-18 · 胆小鬼界面照乘务员重排：简介 / 详细介绍 / 故事 / 联动 + 补回商店与初始物品

用户口径（两轮选项确认）：参照乘务员 `noellesroles:attendant` 的介绍界面，把胆小鬼改成 **1 简介、2 详细介绍、3 故事、4 联动**四页，并**把上游的「商店」「初始物品」两个原生页签一并保留**；简介页正文照原样，不删其中的联动小节。

### 一、根因：`.book(...)` 会把原生九个页签全部清空

`habitrain_core` 的 `RoleIntroduceScreenMixin#habitrain$applyRoleBookPages` 在 `buildTabs()` 返回时执行：只要 `RoleBookView.isEmpty() == false` 且 `replaceAll() == true`（`.book(...)` 即如此），就先 `tabs.clear()` 再把每个 `RoleBookPage` 变成 `RoleBookTextTab`。所以胆小鬼界面此前只有「胆小鬼 / 故事 / 联动」三页 —— 除了页签数量不对，**连商店里 150 金币的镇静试剂都看不到**。

### 二、改法

1. **`CowardProvider.book(...)` 由 3 页改为 4 页**：`简介`（`book.fengliang.coward.intro.title` + 正文复用 `role.fengliang.coward.simple`）、`详细介绍`（`book.fengliang.coward.detail.title` + 正文复用 `role.fengliang.coward.description`）、`故事`、`联动`。正文直接引用 presentation 的 `simpleDescriptionKey` / `descriptionKey`，不再维护第二份同文。
2. **新增 `mixin/client/RoleIntroduceScreenShopTabsMixin`**：注入 `RoleIntroduceScreen#onSelectionChanged(I)V` 的 `RETURN`，仅在当前选中角色是胆小鬼（`CowardProvider.isAssigned`）时，按类名反射实例化上游的私有内部类 `RoleIntroduceScreen$ShopTab` / `$InitialItemTab` 并追加到 `tabs`，随后调一次 `onSwitchTo()`。没有商店条目 / 没有初始物品时上游的 `isVisible()` 自身返回 `false`，此时不追加。
3. **注入点为什么不选 `buildTabs` 的 RETURN**：habitrain 的注入点就在那里，两个回调的执行先后取决于 mixin priority；一旦我们先跑，刚加进去的页签会被随后的 `tabs.clear()` 抹掉。注入调用者 `onSelectionChanged(int)` 的 RETURN，时间上必然晚于 `buildTabs()` 内部的一切注入，不用赌优先级。
4. **失败即降级**：反射整段包在 `catch (Throwable)` 里，上游改内部类名或构造签名时只是退回四个书页，不会崩客户端。
5. **语言键**：删除已无引用的 `book.fengliang.coward.title`（`胆小鬼`）与 `book.fengliang.coward.body`（与 `role.fengliang.coward.description` 完全同文的重复拷贝），新增 `book.fengliang.coward.intro.title` = `简介` / `Introduction`、`book.fengliang.coward.detail.title` = `详细介绍` / `Details`。中英各 115 / 91 键，数量不变；UTF-8 无 BOM、CRLF 未变。
6. 页签宽度：`renderDetailTabBar` 每帧先统计 `isVisible()` 为真的页签数再均分宽度，6 页时每页约 78px，跳过不可见项后自动变宽，不会截断。

**改动文件**：`CowardProvider`、新增 `mixin/client/RoleIntroduceScreenShopTabsMixin`、`fengliang.mixins.json`（client 段注册）、`zh_cn.json`、`en_us.json`、`README.md`。

**产物**：`gradle build --no-daemon` `BUILD SUCCESSFUL`；根目录 `fengliang.jar` = **311020 字节 / SHA-256 `d438ea927f921a492d4ae2857ae6927c0c23bd6588f3a4ec754ab95598da9e96`**（与 `build/libs/fengliang-1.0.0.jar` 一致，`unzip -t` 通过），替换前备份 `测试包备份/fengliang_20261118_1300_before_coward_book4.jar`（308953 / `648f6959…`）。

**未实机验证**，需确认：① 胆小鬼界面出现 简介 / 详细介绍 / 故事 / 联动 / 商店 五页（初始物品页仅在角色有初始物品清单时出现，胆小鬼目前没有专属初始物品，按上游逻辑隐藏）；② 商店页能看到镇静试剂与 150 金币价格；③ 切换页签、滚动到底正常；④ 切到其他角色再切回胆小鬼，页签不重复、不丢失；⑤ 其他角色（修女 / King / 表演者等）的界面未被影响。

## 2026-11-18 稍后 · 表演者界面同步四页 + 文案更新

用户口径：表演者按同一套排版改成 **简介 / 详细介绍 / 故事 / 联动**，**商店页一并补回**（表演者是杀手阵营，商店页自动展示上游默认杀手商店：刀 / 左轮 / 手雷 / 短霰弹，因此文案里省略不写）；「播放皮套中途闭包切换皮肤」的「闭包」确认是「背包」的笔误，已改。

### 一、文案逐字比对结果

「详细介绍」「故事」「联动」三段与用户新给的文案**一字不差**，未作改动；实际差异只有两处：

1. 简介的「介绍」小节下新增一行「杀手阵营」（`role.fengliang.performer.simple`，英文同步补 `Killer`）。
2. 详细介绍与 `objectives` 里 `播放皮套中途闭包切换皮肤` → `播放皮套中途背包切换皮肤`（两键同文，一起改）。

### 二、结构改动

1. `PerformerProvider.book(...)` 由 3 页改为 4 页：「简介」（`book.fengliang.performer.intro.title` + 正文复用 `role.fengliang.performer.simple`）、「详细介绍」（`book.fengliang.performer.detail.title` + 正文复用 `role.fengliang.performer.description`）、「故事」、「联动」。与胆小鬼同一范式，正文不再维护第二份同文。
2. `RoleIntroduceScreenShopTabsMixin` 的生效条件由「只对胆小鬼」扩展为「胆小鬼 **或** 表演者」（`CowardProvider.isAssigned(role) || PerformerProvider.isAssigned(role)`），注入点与反射补页逻辑不变：仍是在 `onSelectionChanged(I)V` 的 RETURN 追加 `ShopTab` / `InitialItemTab`，`isVisible()` 为真才加。
3. 语言键：删除已无引用的 `book.fengliang.performer.title`（`表演者`）与 `book.fengliang.performer.body`（与 `role.fengliang.performer.description` 同文的重复拷贝），新增 `book.fengliang.performer.intro.title` = `简介` / `Introduction`、`book.fengliang.performer.detail.title` = `详细介绍` / `Details`。中英仍各 115 / 91 键，UTF-8 无 BOM、CRLF 未变。

**改动文件**：`PerformerProvider`、`mixin/client/RoleIntroduceScreenShopTabsMixin`、`zh_cn.json`、`en_us.json`、`README.md`。

**产物**：`gradle build --no-daemon` `BUILD SUCCESSFUL`；根目录 `fengliang.jar` = **310975 字节 / SHA-256 `c2decdec06e8fb2d1e7609d35b29e32adf88b7df201b1e5c3693b0c5afc691de`**（与 `build/libs/fengliang-1.0.0.jar` 一致，`unzip -t` 通过），替换前备份 `测试包备份/fengliang_20261118_1305_before_performer_book4.jar`（311020 / `d438ea92…`）。

**未实机验证**，需确认：① 表演者界面出现 简介 / 详细介绍 / 故事 / 联动 / 商店（初始物品页视上游清单有无决定）；② 商店页显示默认杀手商店条目；③ 简介第 9 行「杀手阵营」正常显示、不串行；④ 与胆小鬼之间来回切换，页签不重复、不丢失。

## 2026-11-18 21:56 · 修女：自然经济不再平分 + 九个角色恢复可禁用

用户口径（两问两答后定稿）：① 系统白给的收入（被动工资、警长被动）**都不参与**修女祷告的 50% 平分，击杀等主动收入照常平分；② 不再强制启用本附属包角色，`unblock()` **整体删除**，九个角色都能被配置界面 / `/role` / 区域禁用；③ 每局把概率写回 80%、`maxSpawn` 写回 1 的逻辑**保持不动**。

> 说明：本节对应的改动此前一轮曾编译成功但源码与根目录 jar 被回退（只剩 `build/libs` 里的旧编译产物），本轮重新落地到源码并重建，源码与产物现已一致。

### 一、平分自然经济只挡了一半

平分入口是 `SREPlayerShopComponentMixin` 拦 `SREPlayerShopComponent.addToBalance` 的 HEAD → `NunPrayerManager.split()`。而谋杀模式 `SREMurderGameMode.tickServerGameLoop` 里的 `addToBalance` 只有两处（字节码核对）：

| ordinal | 条件 | 内容 |
|---|---|---|
| 0 | `canAutoAddMoney(player)` + `GameConstants.getPassiveMoneyTicker()` | 定时被动工资 |
| 1 | `TMMRoles.VIGILANTE` 且 `gameTime % 300 == 0` | 警长被动 +5 |

原 `SREMurderGameModeMixin` 只有一个 `@Redirect(ordinal = 0)`，所以警长每 15 秒 +5 仍被平分 —— 修女最常祷告的对象正是警长，观感就是「自然经济还在平分」。

改法：补第二个 `@Redirect(ordinal = 1)`，两处共用私有静态方法 `fangliang$addAsNaturalIncome`（`beginNaturalIncome()` → `addToBalance` → `finally endNaturalIncome()`）。击杀奖励、角色技能奖励、红包等定时奖励**仍在平分范围内**。

### 二、修女无法禁用：三个机制同时在抵消

`SREDisableManager.isRoleDisabled` 的服务端判定链是 `AreasWorldComponent.disabledRoles` → `config.disabled` → `RoleRosterManager.isRoleEnabled`。

1. `RoleRuntimeFix.unblock()` 每局执行**两次**（`OnGameInitialized` 与 `GameInitializeEvent`），对九个角色把 `config.disabled` 与区域 `disabledRoles` 里的条目直接 `remove` —— 禁用后下一局开场即被撤销，这是主因。
2. `FengLiangMod.applySpawnFix()` 每局把 `enableChance` 写回 8000、`maxSpawn` 写回 1，启动时 `saveSpawnConfig()` 落盘 —— 用「概率设 0」禁用同样无效。
3. `RoleRuntimeFix.resetRoleMaximumBaseline()` 开场把 `ROLE_MAX ≤ 0` 抬回 1（影响较小，随后上游 `autoRoleMaxCount()` 会按概率重算）。

改法：删除 `unblock()` 与其调用的 `clearAreaDisabled()`、两处调用点，以及随之失效的 `SRE` / `AreasWorldComponent` / `SREDisableManager` / `ServerLevel` / `Collection` 导入；类注释改为「不再清理禁用集合，启用/禁用完全交回上游」。第 2、3 项按用户口径保留。

**副作用须知**：以前被强制清掉的禁用条目不会自动回来；如果服务器配置里还留着历史禁用项，进游戏后这些角色会真的不刷新，需要手动在配置界面/命令里启用一次。

**改动文件**：`mixin/SREMurderGameModeMixin`、`RoleRuntimeFix`、`README.md`。

**产物**：`gradle build --no-daemon` `BUILD SUCCESSFUL`；根目录 `fengliang.jar` = **310249 字节 / SHA-256 `64d4e7757e8555f24ffbc4a02c72049f7419fe197e3e8c0b9b1e2aae6c04401b`**（与 `build/libs/fengliang-1.0.0.jar` 一致，`unzip -t` 通过），替换前备份 `测试包备份/fengliang_20261118_2156_before_nun_passive_disable_all.jar`（310975 / `c2decdec…`）。产物内已核对：mixin 含 `fengliang$skipKillerPassiveSplit`(ordinal 0) + `fengliang$skipVigilantePassiveSplit`(ordinal 1)，`RoleRuntimeFix` 已无 `unblock` / `clearAreaDisabled` / `isDisableExempt`。

**未实机验证**，需确认：① 修女祷告期间，双方被动工资与警长每 300 tick 的 +5 不再被平分；② 击杀奖励、角色技能奖励仍正常各分一半；③ 配置界面禁用修女后本局立即不刷新、且重开一局仍保持禁用；④ `/role` 命令与区域禁用的效果一致；⑤ 其余八个角色同样可以被禁用（行为变化，确认是否符合预期）；⑥ 已存在的 `config.disabled` 历史条目会导致对应角色不刷新，需人工确认清单。

## 2026-11-18 22:15 · King 恢复「不占警长位」：补抽无牌可抽的兜底

用户口径：King 是**不占用警长位置**的警长（有 King 的对局警长总数 = 杀手数 + 1）。

### 一、先排除了「占位数被写回 1」

`KingProvider` 的 `.occupiedRoleCount(0)`、`RoleRuntimeFix.SPECS` 里 king 的 `0`、以及 jar 内 `ManagedSRERole` 的编译结果都确认是 0，声明层面没坏。

### 二、真因：上游补抽时警长池里没有第二张牌

上游 `SREMurderGameMode.getAllRoles` 的零占位补偿逻辑是：先按配额抽杀手 / 警长 / 中立，再统计各池里 `getOccupiedRoleCount() <= 0` 的个数（`lambda$getAllRoles$10/11/12`），**从同一个池里补抽同等数量**。King 的 `occupied=0` 就是靠这一步换来额外一个警长。

问题在于「同一个池」里有什么可抽。警长池谓词 `lambda$getAllRoles$7` 为：

```
!Harpymodloader.VANNILA_ROLES.contains(role)
  && role.isVigilanteTeam() && !role.isOtherModeRole() && !(role instanceof RepairRole)
```

原版警长被 `VANNILA_ROLES` 排除，因此警长池里只有本附属包的两张牌：**King** 与 **静默猎手**。静默猎手是 40% 概率、`maxSpawn = 1`；当它本局没掷中（60%），或已被基础配额抽走时，`pool.selectRoles(1)` 返回空，补抽等于没发生 → 警长总数 = 杀手数，表现就是「King 占了一个警长位」。人数越多、警长配额越大越容易触发。

### 三、改法：`getAllRoles` 返回处做确定性兜底

新增 `mixin/SREMurderGameModeKingSlotMixin`：

1. `@Inject` 到 `getAllRoles(IIIIILorg/agmas/harpymodloader/modded_murder/RoleAssignmentPool;×4;ZI)Ljava/util/List;` 的 `RETURN`（11 参重载，即真正产出 RoleInstance 列表的那个）。
2. 统计结果里的 killers（`canUseKiller`）、vigilantes（`isVigilanteTeam`，King 自己算一个）、是否含 King。
3. 若含 King 且 `vigilantes < killers + 1`，从列表尾部把等量的**平民** `RoleInstance` 换成 `new RoleInstance(原 uuid, TMMRoles.VIGILANTE)`。
4. 只换不增：列表长度不变，因此与「上游按剩余人数补平民」的口径一致，不会出现角色数多于玩家。
5. 整段 `catch (Throwable)`，上游改结构时保持原分配、不阻断开局。

**改动文件**：新增 `mixin/SREMurderGameModeKingSlotMixin.java`，`fengliang.mixins.json` 注册一项，`README.md`。

**产物**：`gradle build --no-daemon` `BUILD SUCCESSFUL`；根目录 `fengliang.jar` = **312316 字节 / SHA-256 `5e83d1078f8cf44254998c6b87b3af1f21d18a0e9f6a80a1c2be6567edf6029a`**（与 `build/libs/fengliang-1.0.0.jar` 一致，`unzip -t` 通过），替换前备份 `测试包备份/fengliang_20261118_2215_before_king_slot_fix.jar`（310249 / `64d4e775…`）。产物内已核对：`fengliang.mixins.json` 含 `SREMurderGameModeKingSlotMixin`，注入目标与 `RETURN` 注解未被 remap。

**未实机验证**，需确认：① 有 King 的小局（6 人）警长数 = 杀手数 + 1，且 King 之外还能看到一名原版警长；② King 与静默猎手同时在场时不重复补位（`vigilantes` 已达标则不动）；③ 8~12 人局警长配额更大时同样成立；④ 没有 King 的对局分配结果完全不变；⑤ 被换掉的平民不会出现「角色数多于玩家 / 有人没分到角色」；⑥ 启动日志无 mixin 注入失败。

## 2026-11-18 22:35 · 修女：技能冷却 60s → 150s，且开局即进入冷却

用户口径：① 修女技能 CD 改成 150 秒；② 追加要求「修女改为开局直接进入 cd」，开局 CD 时长经选项确认为 **150 秒**（与技能 CD 一致）。

### 一、技能冷却 150 秒

`NunProvider` 把原先的字面量 60 抽成常量并改为 150：

```java
private static final int SKILL_COOLDOWN_SECONDS = 150;
...
.cooldownSeconds(SKILL_COOLDOWN_SECONDS)
```

上游 `RoleSkill$Builder.cooldownSeconds(int)` 内部执行 `cooldownTicks(seconds * 20)`，所以实际是 **3000 tick**。全项目只有这一处设置修女冷却，无第二处硬编码需要同步。

### 二、开局即进入冷却

新增 `NunProvider.applyInitialCooldown(ServerPlayer)`：

```java
ability.setSkillCooldown(SKILL_ID, INITIAL_COOLDOWN_TICKS); // 3000
ability.setCooldown(INITIAL_COOLDOWN_TICKS);                // 3000
```

技能级冷却与全局冷却**双写**，与静默猎手（`SilentHunterProvider` 的 `setSkillCooldown` + `setCooldown`）口径一致；`SREAbilityPlayerComponent` 确实同时存在这两套读数，只写一套会留下「技能图标可点但放不出」或反过来的缝隙。

调用点两处：

1. `handleAssigned`（角色分配，`onAssigned`）；
2. `handleGameStart`（`onGameTrueStart`）—— 冷却读数在准备阶段也会递减，正式开局再写一次才能保证从开局那一刻起满 150 秒。

**改动文件**：`NunProvider.java`（新增常量、`applyInitialCooldown`、两处调用、`SREAbilityPlayerComponent` 导入），`README.md`（第 47 行概述、技能章节、本条变更记录）。

**产物**：`gradle build --no-daemon` `BUILD SUCCESSFUL`；根目录 `fengliang.jar` = **312544 字节 / SHA-256 `e3a493edf13ef892c81cbd669c321146c4a3a604809955c52f5babcd8f94fc94`**（与 `build/libs/fengliang-1.0.0.jar` 一致，zip 校验通过），替换前备份 `测试包备份/fengliang_20261118_2225_before_nun_cd_150.jar`（312316 / `5e83d107…`）。产物内已核对：`cooldownSeconds` 入参为 `sipush 150`，`applyInitialCooldown` 两处 `sipush 3000`，并在 `handleAssigned` / `handleGameStart` 各被调用一次。

**未实机验证**，需确认：① 开局后修女技能 HUD 显示冷却中、150 秒内按 G 无反应；② 冷却走完（约 150 秒）后能正常选中目标祷告；③ 祷告结束后重新进入 150 秒冷却，而不是回到 60 秒；④ 准备阶段掉掉的读数在正式开局被补满（不会出现开局只剩几十秒）；⑤ 中途被改成修女（换角色）时同样从 150 秒起算；⑥ 静默猎手的冷却行为未被这次改动影响。

**文档更正（同一轮，用户确认）**：修女章节原有「**杀手定时被动工资不参与平分**；其他自动收入仍按当前 SRE 逻辑处理」是 2026-11-18 21:56 改动前的旧口径。已按实际实现更正为「系统白给的收入不参与平分 —— `canAutoAddMoney` 的定时被动工资与警长每 300 tick 的 +5 都排除；击杀奖励、角色技能奖励、红包等其他收入仍照常平分」。仅文档，未改代码与产物。

## 2026-11-19 00:05 · 修女：技能冷却 150s → 75s，开局冷却 150s → 30s

用户口径：技能冷却 **75 秒**，开局冷却 **30 秒**（两者不再绑定，开局 CD 只是「第一次祷告前的等待」，不等于整段技能 CD）。

### 数值调整

`NunProvider` 两个常量拆开：

```java
private static final int SKILL_COOLDOWN_SECONDS   = 75;                 // 1500 tick
private static final int INITIAL_COOLDOWN_SECONDS = 30;                 // 600 tick
private static final int INITIAL_COOLDOWN_TICKS   = INITIAL_COOLDOWN_SECONDS * 20;
```

上一版 `INITIAL_COOLDOWN_TICKS = SKILL_COOLDOWN_SECONDS * 20` 的绑定关系已解除 —— 开局冷却从此是独立配置项，后续单独调其中一个不会再连带改另一个。

`applyInitialCooldown` 的调用点、双写口径（`setSkillCooldown` + `setCooldown`）均未改，只是写入值变成 600。

**改动文件**：`NunProvider.java`（两处常量），`README.md`（第 47 行概述、技能章节、本条变更记录）。

**产物**：`gradle build --no-daemon` `BUILD SUCCESSFUL`；根目录 `fengliang.jar` = **312559 字节 / SHA-256 `5322d97b91315744c46eb361897acfa56b54d6c929bbacb85eb720a79644d2dc`**（与 `build/libs/fengliang-1.0.0.jar` 一致，zip 校验通过），替换前备份 `测试包备份/fengliang_20261119_0005_before_nun_cd_75.jar`（312544 / `e3a493ed…`）。产物内已核对：`cooldownSeconds` 入参为 `bipush 75`，`applyInitialCooldown` 内两处写入 `600`，调用点仍为 `handleAssigned` / `handleGameStart` 各一次。

**未实机验证**，需确认：① 开局只能等 30 秒，之后立刻可祷告；② 祷告结束进入 75 秒冷却（不是 150 秒）；③ 技能 HUD 显示剩余秒数与 75 秒量级一致；④ 准备阶段读数在正式开局被重置为 600 tick（不会出现开局就已冷却好）；⑤ 中途被改成修女时也从 30 秒起算。

## 2026-11-19 21:55 · 皮套透视色修正：不再常驻绿光，按观察者自己的透视规则上色

用户报告：皮套在**没有开透视**时也一直发绿光。要求「绿色按平民角色来，有相对应正确透视的才可以看见」。

**根因**：上游 `InstinctManager.getInstinctHighlight` 的判定顺序是

```
先跑 ALIVE_COMMON_BEFORE_EVENT / SPECTATOR_COMMON_EVENT
  → 结果为 custom 就立刻返回该颜色
  → 结果为 false 返回 empty
  → 都没命中才走到 if (!isInstinctEnabled()) return empty   ← 透视开关闸门
```

`PerformerInstinctColor` 原先在 BEFORE 事件里**无条件** `return custom(平民绿)`，等于把最后那道 `isInstinctEnabled` 闸门整个绕过，所以所有人任何状态下都看得到绿光。

**改法**：`client/PerformerInstinctColor` 重写为「先过闸门，再按观察者自己的透视规则算颜色」：

1. 目标不是皮套 → `pass()`；
2. **`instinctOn == false`（透视没开）→ `pass()`**，交还上游让 `isInstinctEnabled` 闸门生效 → 无高亮；
3. 透视开启时，取观察者职业（`SREClient.gameComponent.getRole(viewer)`）与 `getToggledOnInstinctType()`，把皮套当成「职业 = 平民」的真人跑同一条规则：
   - `NONE` → `no()`（看不见）；
   - `OBSERVER_ROLE_COLOR` → 观察者自己的职业色（例：小丑 jester 是 `Color(186,85,211)` 紫）；
   - `CUSTOM` → `InstinctType.getColor()`；
   - `TARGET_ROLE_COLOR` / `KILLER_INSTINCT` / `DEFAULT` / 其余 → `TMMRoles.CIVILIAN.color()`（皮套固定按平民，杀手看到的也是平民色）；
4. `customWithFunction` 需要真实 target 参与计算，皮套不是 Player，用 `null` 试算并 `try/catch`，失败回落平民色；观察者无职业信息时按「能看平民」处理。

**与 2026-11-16 口径的差异**：那一版是「所有人任何状态一律平民绿」，本版改为「仅在开透视时按各自规则显示」。用户已确认小丑**跟随上游**（紫色），不做灰色特判。

**改动文件**：`client/PerformerInstinctColor.java`（整体重写），`README.md`。

**产物**：`gradle build --no-daemon` `BUILD SUCCESSFUL`；根目录 `fengliang.jar` = **313194 字节 / SHA-256 `26fcd2d7e2b3606f4ed901ebc611292432ce60f66aed60440036f51118a9bbf0`**（与 `build/libs/fengliang-1.0.0.jar` 一致，zip 校验通过），替换前备份 `测试包备份/fengliang_20261119_2150_before_puppet_instinct_fix.jar`（312559 / `5322d97b…`）。产物内已核对：`resolve` 先 `pass()`（非皮套 / 透视关），再 `getToggledOnInstinctType` → `isNone/no()` / `isObserverRoleColor` / `isCustom` / 平民色兜底，且引用 `SREClient.gameComponent.getRole`。

**未实机验证**，需确认：① 关掉透视时皮套完全不高亮；② 普通平民开透视看到皮套是平民绿；③ 杀手开透视看皮套同样是平民绿，伪装成杀手也不翻红；④ 小丑开透视看到的是小丑紫；⑤ 死亡旁观者开透视时同样按平民色显示（关掉则无高亮）；⑥ 其他角色（修女 / King / 静默猎手等）的透视表现未被影响；⑦ 客户端无 `NoClassDefFoundError` / NPE 日志。

---

## 2026-11-24 13:35 新增词条「雨爱」

**用户需求**：新增默认不可见的词条「雨爱」（描述「只剩你一人了，会赢吗」），15% 出现、每局最多 1 人、只出现在平民/警长/杀手身上；持有者所属阵营只剩自己时，词条显示并播放 `雨爱.mp3` 一遍。经多轮确认：平民与警长算同一阵营；整局只一次；触发后词条**仅持有者**可见；播放范围是全场所有玩家（含旁观者）；黑警分支取消，词条不再出现在中立角色上。

**实现**：
1. `YuaiModifier`（新增）：注册 `noellesroles:yuai`，雨蓝 `0xFF4A7DBF`，`setHidden(true)`、`setDefaultEnableChance(1500)`、`setDefaultMax(1)`、`setDefaultEnableNeededPlayerCount(-1)`（不限人数）。`refreshApplicableRoles()` 遍历 `TMMRoles.ROLES`，把 `isInnocent() / isVigilanteTeam() / isKillerTeam()` 的角色塞进 `canOnlyBeAppliedTo`，每局开局刷新一次。
2. 触发：`ServerTickEvents.END_SERVER_TICK` 每 10 tick 统计存活好人（平民 + 警长）与杀手人数；持有者存活且 `好人 == 1`（或 `杀手 == 1`）时触发，`TRIGGERED` 集合保证整局一次。
3. 播放：新增 `FengLiangSounds.YUAI`（`fengliang:yuai`，`SoundEvent.createVariableRangeEvent`）+ `assets/fengliang/sounds/yuai.ogg` + `sounds.json`（`stream=true`）。触发时遍历 `server.getPlayerList().getPlayers()`，给每人发 `ClientboundSoundPacket`，坐标用**听众自己的位置**，保证旁观者、跨维度玩家都满音量听到、无距离衰减。
4. 可见性：新增 `YuaiRevealS2CPayload`（空包，`StreamCodec.unit`），只发给持有者；客户端 `YuaiClientReveal.reveal()` 在本地对同一份 `SREModifier` 实例 `setHidden(false)`，因此只有他的词条列表出现「雨爱」。每局开始由 `OnGameStartedClient` 调 `reset()` 恢复隐藏，服务端 `OnGameStarted` 也同步恢复。
5. 音频：用户提供的 `雨爱.mp3`（57.2 秒、AAC 48kHz 立体声、含一条 h264 视频轨）经 `ffmpeg` 去掉视频轨转码为 `yuai.ogg`（vorbis 48kHz 立体声），产物 476975 字节。

**改动文件**：新增 `YuaiModifier.java`、`FengLiangSounds.java`、`network/YuaiRevealS2CPayload.java`、`client/YuaiClientReveal.java`、`assets/fengliang/sounds.json`、`assets/fengliang/sounds/yuai.ogg`；修改 `FengLiangMod.java`（注册入口）、`FengLiangNetwork.java`（S2C 注册）、`client/FengLiangClient.java`（接收 + 开局重置）、`lang/zh_cn.json` / `lang/en_us.json`（各 +3 键）、`README.md`。

**产物**：`gradle build --no-daemon` `BUILD SUCCESSFUL`；根目录 `fengliang.jar` = **766063 字节 / SHA-256 `8fd406bd8d36ec49a455248585f8eac551bee545b34d8c093c21119925941b09`**，与 `build/libs/fengliang-1.0.0.jar` 一致。替换前备份 `测试包备份/fengliang_20261124_1335_before_yuai.jar`（313194 / `26fcd2d7…`）。产物内已核：`sounds.json` 的 `fengliang:yuai` + `stream=true`、`yuai.ogg` 存在、三个新类存在、`YuaiModifier` 常量 `sipush 1500` / `iconst_m1` / `setHidden(true)` / 颜色 `-11895361`（`0xFF4A7DBF`）、语言键三段齐全。

**未实机验证**，需确认：① 词条列表默认看不到「雨爱」；② 15% 左右出现、每局最多一人、不会落到中立角色上；③ 好人只剩自己（含自己曾是警长、最后只剩自己）时触发一次；④ 杀手只剩自己时触发；⑤ 音乐全场都能听到，旁观者、其他维度也能听到且音量一致；⑥ 触发后只有持有者的词条列表出现「雨爱」，其他人看不到；⑦ 下一局重新变回隐藏、且新持有者能再次触发；⑧ 客户端无 `NoClassDefFoundError` / 缺音效日志。

---

## 2026-11-28 15:55 「退出死亡语音频道」失效修复：加每秒自愈轮询

用户报告：按反斜杠后**弹出「已退出语音频道」提示，但随即又被拉回**死亡频道，等于功能失效。

**根因**：之前只靠 `DeathChannelGuardMixin` 拦 `TrainVoicePlugin.addPlayer` 的 HEAD。但 SRE 里让人回到「Train Spectators」组的路径不止 `addPlayer` —— 以下模块都直接调 `VoicechatConnection.setGroup`，绕过 mixin 拦截：

```
io.wifi.starrailexpress.compat.TrainVoicePlugin          （本体，已被拦）
net.exmo.sre.meeting.MeetingVoice                        （会议语音）
org.agmas.noellesroles.voice.NoellesrolesVoiceChatPlugin  （上游语音插件）
pro.fazeclan.river...necromancer.RevivalSelectionHandler  （死灵法师复活选择）
```

所以「提示已退出 → 被 `setGroup` 静默塞回」完全对得上，客户端提示没有骗人，是服务端状态被覆盖了。

**改法**：`DeathChannelManager` 新增 `enforceOptOutChannel()`，挂在已有的 20 tick（1 秒）低频循环里 —— 即**自愈轮询**，不去猜是哪条路径把人拉回去：

1. 对 `OPT_OUT` 集合里每个玩家，反射取 `ServerApi.getConnectionOf(uuid).getGroup().getId()`；
2. 只与 `TrainVoicePlugin.GROUP_ID`（死亡组 id）比对，**命中才 `resetPlayer(uuid)`**；
3. 全程走 `VoicechatServerApi` / `VoicechatConnection` / `Group` 三个**公开接口**的 `Method`，因为 SVC 实现类不是 public，对着实现类反射会触发访问检查；
4. 分层降级：单玩家反射出错（`InvocationTargetException`，连接正在销毁等）只跳过该玩家；反射链整体失效才把 `broken` 置真并整段停用，不刷日志、不拖 tick；`SERVER_API` 或死亡组还没建好时 `tryCreate()` 返回 null，下一轮再试；
5. `OPT_OUT` 为空直接 return，零开销。

**为什么不用 `isPlayerInGroup(uuid)`**：它内部是 `connection.isInGroup()`，只回答「在不在某个组里」，会把会议语音组、复活选择组一起算进去，那样会把玩家从正常语音组里误踢。本实现比对的是**组 id**，其他组一律不干预。

`DeathChannelGuardMixin` 原样保留，现在是「`addPlayer` 拦截 + 组状态自愈」双层；`toggle()` 的重新加入分支仍先 `OPT_OUT.remove(id)` 再调 `addPlayer`，不会被自己的 mixin 拦住。

**改动文件**：`DeathChannelManager.java`（新增 `BRIDGE` 字段、`enforceOptOutChannel()`、内部类 `VoiceBridge`，import `Method` / `InvocationTargetException`），`README.md`。

**产物**：`gradle build --no-daemon` `BUILD SUCCESSFUL`；根目录 `fengliang.jar` = **768286 字节 / SHA-256 `d5ef346f99af27a10d467aa7fec7a88f18b7cf5c62636acab07a8e013fb74530`**（与 `build/libs/fengliang-1.0.0.jar` 一致），替换前备份 `fengliang.jar.bak_20261128_155447`（766063 / `8fd406bd…`，即 11-24 雨爱版）。产物内已核：`com/fengliang/DeathChannelManager$VoiceBridge.class` 存在（3394 字节），含 `VoicechatServerApi` / `VoicechatConnection` / `Group` / `TrainVoicePlugin` 四个反射目标字符串与 `InvocationTargetException` 引用；`fengliang.mixins.json` 仍含 `DeathChannelGuardMixin`；remap 已确认（`class_` 前缀，无 `net/minecraft/server/level/ServerPlayer` 明文）。

**未实机验证**，需确认：① 死亡变旁观后按反斜杠，提示「已退出语音频道」；② 等 3～5 秒不操作，**不再被拉回**；③ 再次按反斜杠能正常重新加入；④ 会议语音、复活选择发生时退出状态仍保持；⑤ 复活后不会卡在死亡组里（组 id 比对不会误踢其他组）；⑥ 服务端日志无反射异常刷屏。

**部署提醒**：`ToggleDeathChannelPayload` 是双端注册，服务端与客户端的 `mods/fengliang.jar` 必须同时替换。

---

## 2026-11-29 13:38 新增角色「清洁工」（杀手中立）＋ 裹尸袋 30s 购买 / 60s 使用冷却

**用户需求**：新增角色「清洁工」，杀手中立阵营，**只能透视杀手阵营玩家**，初始自带一把扫帚；手持扫帚右键尸体需**站桩 3 秒**（打断不扣耐久）完成清理，完成后每位杀手 25 金币；每把扫帚 5 次耐久，用刷子代替，指针悬停可见剩余耐久。商店：扫帚 200 金币、裹尸袋 50 金币。补充要求：阵营要「如同秃鹫那般」；裹尸袋**购买冷却 30 秒、使用冷却 60 秒**。

角色本体于 2026-11-28 19:27 建成（jar 779650 / `4adccf42…`），当时未单独登记；本条连同 11-29 的阵营对齐与冷却改动一并归档，当前状态以本条为准。

### 一、角色定义

| 项 | 值 |
|---|---|
| ID | `noellesroles:cleaner`（`RoleKey.of(MOD_ID, "cleaner")`） |
| 阵营 | 杀手中立，与上游 `ModRoles.VULTURE`（秃鹫）四字段完全一致：`isInnocent=false`、`canUseKiller=false`、`isNeutralForKiller=true`、`isNeutrals=true` |
| 角色色 | 血红 `0xFFB03A2E` |
| 刷新 | 需 80%→实测取 **40%、max 1**（`RoleRuntimeFix.SPECS` 与 `FengLiangMod.applySpawnFix()` 均写 4000） |
| 初始物品 | 1 把扫帚 |
| 商店 | 扫帚 200 金币、裹尸袋 50 金币 |
| 透视 | 常驻，仅杀手阵营，按目标职业色 |

**阵营为什么不能写 `killer()`**：`SRERole.isKiller()` 要求 `!isInnocent && !isNeutrals && !isNeutralForKiller && canUseKiller`，一旦 `isNeutralForKiller` 为真必然返回 false，所以不会拿到刀；而 `isKillerTeam()` 只看 `isNeutralForKiller || canUseKiller`，仍为 true，阵营判定、透视、金币归属全按杀手方走。两层都要写，避免「书中显示」与「运行时」不一致：

- v2 定义：`RoleFactionProfile.builder().neutral().neutralForKiller()`；
- 运行时兜底：`RoleRuntimeFix.Spec` 新增 `neutrals` 字段，cleaner 行 = `(innocent=false, killer=false, neutralForKiller=true, neutrals=true, vigilanteTeam=false, occupied=1, chance=4000)`。

`isNeutrals=true` 的实际效果：`TeamKillViolationHandler` 开头判 `isNeutrals` 直接 return —— **杀手误杀清洁工不再算队友误杀**、不累计违规；结算与统计归「中立」。

**撤回一条错误判断**：先前称「清洁工会进杀手池、挤掉一个持刀杀手」是错的。上游杀手池谓词为 `!isNeutrals() && !isNeutralForKiller() && canUseKiller() …`，清洁工本来就进不去（抽取池是中立池），不占杀手位。

### 二、扫帚与站桩清理

- **扫帚**：不注册新物品 ID，直接用原版 `Items.BRUSH` + `CUSTOM_NAME` + `MAX_DAMAGE=5`，耐久条由原版按 `DAMAGE/MAX_DAMAGE` 画在图标下（指针悬停即可看到剩余次数），不需要模型贴图。认领条件是 `is(Items.BRUSH) && getMaxDamage()==5`，玩家自备的原版刷子（耐久 64）不会误触发。
- **站桩**：右键尸体写入 `SESSIONS` 会话，`ServerTickEvents.END_SERVER_TICK` 每 tick 校验五件事，任一失败立即中断并提示「清理被打断」，**不扣耐久**：① 手持仍是同一把扫帚（对象引用比较）；② 水平位移 ≤ 0.15 格；③ `hurtTime == 0`（未受伤）；④ 尸体仍存在且距离 ≤ 4.5 格；⑤ 进度满 60 tick（3 秒）。进度提示每 5 tick 发一次 actionbar，避免每 tick 发包。
- **完成**：尸体 `discard()`、扫帚 `hurtAndBreak` 扣 1 耐久（用尽按原版规则损坏消失）、遍历全服 `isKillerTeam` 且存活的玩家各 `addToBalance(25)`（**含清洁工自己**）。
- 裹尸袋走原版 `BodyBagItem` 的瞬间清理，属纯工具，**不给金币**（用户确认）。

### 三、裹尸袋 30s 购买 / 60s 使用

**购买冷却 30s**：商店条目换成 `CleanerProvider$BodyBagShopEntry`（继承上游 `ShopEntry`）。上游 `tryBuy` 顺序是 `余额 → canDisplay → canBuy → isSafeTime → onBuy → 扣钱`，冷却判定塞在 `canBuy` 内，扣钱之前就拦住，并把 `failedMessage` 设为「裹尸袋购买冷却中，还需 X 秒」，复用上游现成的「购买失败：%s」提示通道。计时按玩家 UUID + 墙钟毫秒（`BODY_BAG_BUY_TIMES`），每局开始清空。

**使用冷却 60s**：不改字节码、不重写物品。

1. 冷却中右键尸体 → 直接拦下并提示剩余秒数；
2. 不在冷却 → 放行给原版（尸体消失、音效、消耗 1 个全由 `BodyBagItem` 完成），然后在**同一 tick 结束**用 `ItemCooldowns.addCooldown(BODY_BAG, 1200)` 把原版刚写的 40 tick 覆盖成 60 秒，物品图标出现 60 秒扫过动画。

**必须同时拦客户端预测**：`BodyBagItem.interactLivingEntity` 第一步就是 `body.discard()`，客户端也会先执行。只在服务端拦会造成「本地尸体已消失、服务端还留着」。因此客户端侧加同样判定（`isLocalCleaner(player)` + `isOnCooldown`），冷却时连本地预测一起拦掉；冷却包由服务端 `ClientboundCooldownPacket` 下发，客户端能拿到准确秒数。

两条计时**只对清洁工生效**，其他角色手里的裹尸袋仍是原版 2 秒。

### 四、透视

`client/CleanerInstinctColor` 挂 `ALIVE_COMMON_BEFORE_EVENT` + `SPECTATOR_COMMON_EVENT`：观察者是清洁工时，对杀手阵营（`isKillerTeam`）返回目标职业色，其他人返回 `no()`；不是清洁工一律 `pass()` 交还上游。走事件而非 mixin，绕开上游 `isInstinctEnabled()` 那道依赖玩家偏好的闸门，因此是**常驻**透视，不需要按键。

### 五、改动文件

**新增**：`CleanerProvider.java`（22,659 字节，含内部类 `BodyBagShopEntry`）、`client/CleanerInstinctColor.java`（3,117 字节）。

**修改**：`FengLiangProvider.java`（注册第十个角色、注释改「十个角色」）、`RoleRuntimeFix.java`（`Spec` 加 `neutrals` 字段 + cleaner 行）、`FengLiangMod.java`（`applySpawnFix` 加 cleaner 4000）、`client/FengLiangClient.java`（注册透视事件）、`mixin/client/RoleIntroduceScreenShopTabsMixin.java`（给清洁工补回「商店 / 初始物品」两个原生页签）、`lang/zh_cn.json` / `lang/en_us.json`（新增 `cleaner.*` 与 `item.fengliang.cleaner.broom`、`message.fengliang.cleaner.*`，含 `bag_cooldown` / `bag_buy_cooldown`）、`README.md`。

### 六、产物

`gradle build --no-daemon` `BUILD SUCCESSFUL`；根目录 `fengliang.jar` = **782,281 字节 / SHA-256 `30709b2b88c4ced1237be106b00ccd1c773f355e64e7de325d3843f07750a176`**，与 `build/libs/fengliang-1.0.0.jar` 一致。

| 备份 | 内容 |
|---|---|
| `fengliang.jar.bak_20261128_192759` | 768,286 / `d5ef346f…`（11-28 死亡频道版，制作清洁工前） |
| `fengliang.jar.bak_20261129_133848` | 779,650 / `4adccf42…`（清洁工首版，本轮冷却/阵营改动前） |

产物内已核：`CleanerProvider.class`、`CleanerProvider$BodyBagShopEntry.class`、`client/CleanerInstinctColor.class` 均存在；`CleanerProvider` 含 `neutral` / `body_bag_*` / `isLocalCleaner` 字符串与 `method_7906`（`addCooldown` remap 后）引用、含 `BODY_BAG`；`RoleRuntimeFix` 含 `setNeutrals`；remap 已确认（`class_` 前缀，无 `ServerPlayer` 明文）；两份语言文件 JSON 均可解析。

### 七、未实机验证

需上服跑一局确认：① 清洁工不掉刀，且杀手杀他不弹队友误杀惩罚；② 结算归「中立」；③ 角色书里能看到「商店 / 初始物品」页签且条目正确；④ 初始扫帚耐久显示 5、悬停可见；⑤ 右键尸体开始 3 秒倒计时，移动/受伤/换手立即中断且**不扣耐久**；⑥ 完成后尸体消失、扫帚耐久 -1、全场杀手阵营各 +25（含自己）；⑦ 第 5 次用完后扫帚损坏消失；⑧ 连买两次裹尸袋，第二次提示剩余秒数；⑨ 用完裹尸袋 60 秒内再点尸体被拦、图标扫过约 60 秒、且**客户端尸体不会先消失**；⑩ 其他角色裹尸袋仍是 2 秒；⑪ 清洁工常驻能看见杀手阵营高亮、看不见平民。

**文案待补**：`book.cleaner.story.body` / `collab.body` 目前是「（待补充）」，其余介绍文案为先写版本。

## 2026-11-30 13:05 补登记：胆小鬼改为「按是否带刀/带枪」判定恐惧，不再看阵营

**用户需求**（2026-11-30）：「胆小鬼的机制仍然有问题，你应该检测周围的带刀与带枪玩家，而不是笼统检测阵营。」

**旧判定错在哪**：`CowardThreatSnapshot` 原来是

```java
boolean threat = !game.isInnocent(other) || carriesGun(other);
```

两个方向都偏：清洁工（杀手中立、手里只有扫帚）和空手杀手照样制造恐惧；反过来，平民捡到左轮、拿刀、拎球棒完全不吓人。判定应该看**手里/背包里有没有能杀人的东西**，而不是对方是什么身份。

### 一、新增武器索引 `CowardWeaponIndex`

刀没有标签可用（id 里带 `sword` / `blade` 的混了背饰 `hats:pifu_brave_sword_back`、剑载核心 `qihai:blitz_core_sword`、厨刀 `refurbished_furniture:knife`），关键字扫必然误报，所以**刀走 id 白名单**（`trainmurdermystery:knife` / `wathe:knife` / 老兵短刀 / 苦无 / 潜行者主副手刀 / 飞刀 / 黑白之剑 / Dream 钻石剑 / 连环之刃 / 悬念 / DNF 飞刀 ×2 / 袖剑 / 制式小刀 / 沃芬太刀 / 三真剑，加 4 把「外观一致」的假刀：`fake_knife`、`scapegoat_knife`、`drone_fake_knife` 等）。

不算的（用户逐项确认）：勇剑沃柏尔背饰、战神之刃、剑载核心、厨刀、**仁之剑**（只造 1 点伤害并扣 san，杀不了人）。

- 球棒 / 弓弩：直接吃上游标签 `TMMItemTags.HELD_LIKE_BAT_ITEMS` / `BOWS`，**含假球棒**。
- 枪：沿用上游 `isGunStack` + id 关键字（`gun` / `revolver` / `rifle` / `shotgun` / `derringer` / `pistol`），排掉 `magazine` / `broken_gun` / `maintenance` / `ammo` / `bullet` / `craft`（弹匣、破损的枪、枪械保养工具）。
- 扫描范围与原来一致：主手、副手、背包全部格子、护甲槽。

### 二、判定替换

`CowardThreatSnapshot` 里那一行改成

```java
boolean threat = carriesWeapon(other);
```

`carriesGun` 更名为 `carriesWeapon`，内部改为 `CowardWeaponIndex.isWeapon(stack)`；其余（距离、san 倍率曲线、TREMBLE + 心跳、客户端 FOV/相机抖动）**一律不动**。

### 三、边界

`isGunStack` 本身没有改，所以「**所有枪冷却 ×0.5**」（`CowardGunCooldown`）仍是原来那套（标签 + 17 把硬编码）——本次新纳入识别的 qihai 系枪只参与「是否吓人」，不会连带改冷却。

### 四、改动文件与产物

**新增**：`CowardWeaponIndex.java`。

**修改**：`CowardThreatSnapshot.java`（判定行 + `carriesGun` → `carriesWeapon`）。

产物：根 `fengliang.jar` = **784,511 字节 / SHA-256 `ea003bdaebd09e3c090e5154e81a41fa997c71e9951a589d3633dbfcf1544d81`**（该版本已归档为 `fengliang.jar.bak_20261130_1320`）。

### 五、未实机验证

需上服确认：① 清洁工靠近不再让胆小鬼恐惧；② 空手杀手靠近不再恐惧；③ 平民拿刀 / 球棒 / 左轮靠近会触发恐惧；④ 刀或枪只放在背包里也照样触发；⑤ 假刀、假球棒也算；⑥ 仁之剑 / 背饰 / 厨刀不算；⑦ 恐惧时的 san 倍率、心跳、FOV 与改动前一致。

## 2026-11-30 13:20 新增角色「旱冰运动员」（平民）

**用户需求**：平民职业「旱冰运动员」。开局描述「在你眼里，任何地方都能滑冰！」；描述「作为一名旱冰运动的爱好者，你的旱冰鞋几乎和你融为了一体，你走在哪都不会脱掉你的旱冰鞋。常年的旱冰滑行也让你练就了熟练的特技技巧。」被动「旱冰」：**两倍体力上限**，且**所有材质地面都像冰块**；主动「快速滑行」：站在地面按技能键向前突进并保留一定惯性，撞到人**双方眩晕、无法进行任何操作**。

### 一、用户逐项选定的口径

| 项 | 选定值 |
|---|---|
| 内部 ID | `noellesroles:roller_skater` |
| 阵营 / 主色 | 平民 / 冰蓝 `0xFF7FD8F0` |
| 刷新 | **60%**（`enableChance=6000`）、最多 **1** 个、占 1 个平民位 |
| 体力上限 | 400 tick（平民基线 200 的两倍） |
| 冰面强度 | **0.98**（等同蓝冰；普通地面 0.6） |
| 突进 | 速度 **1.5 格/tick** × **6 tick**（≈9 格），结束后保留 **70%** 惯性 |
| 冷却 | **15 秒**（300 tick） |
| 体力消耗 | 每次 **100 tick**（上限的 1/4）；不足 100 时**放不出**并提示 |
| 撞人判定 | **身体碰撞箱重叠**才算，同一次滑行对同一目标只生效一次 |
| 眩晕 | 双方各 **2 秒**，**移动 / 转向 / 攻击使用全禁** |
| 反馈 | actionbar 文字（冷却剩余秒数 / 体力不足 / 不在地面 / 撞上） |
| 介绍页签 | 四页：简介 / 详细介绍 / 故事 / 联动（**不补商店页**） |

### 二、被动「旱冰」为什么必须写在客户端

玩家移动是**客户端权威**计算：原版 `LivingEntity.travel` 里读 `Block#getFriction()`，只影响客户端本地位移，服务端即便改了也会被客户端覆盖。所以：

- 体力上限：角色定义 `.maxSprintTime(400)`，上游 HUD 体力条按角色上限自动拉长，不需要另写 UI。
- 冰面摩擦：`mixin/client/RollerSkaterFrictionMixin` 用 `@WrapOperation` 只包 `travel` 里那一次 `Block#getFriction()` 调用 —— **不**去给 `Block#getFriction` 打全局补丁（那个方法没有实体参数，全局改会把同客户端上所有生物一起变滑）。仅当 `this` 是本地玩家且角色是旱冰运动员时返回 `0.98`，其余走 `original.call(block)`。
- 副作用（正是要的手感）：`travel` 里同一个摩擦值既算移动阻力也算起步加速，所以起步慢半拍、停下要滑一段。速度不会超过正常冰面，不触发任何服务端校验。

### 三、主动「快速滑行」

- **触发**：沿用上游默认 G（`NoellesrolesClient.abilityBind` 边沿检测），不新增按键。客户端先判「我是不是旱冰运动员」，是则发 `RollerSkaterDashPayload`（C2S），否则仍走表演者对 G 的处理，两条互不干扰。
- **服务端校验**（全部在服务端，客户端不预测位移）：角色存活 → 不在冷却 → 未在滑行中 → `onGround` 且不在水/岩浆/骑乘/滑翔 → 体力 ≥ 100。
- **推进**：滑行 6 tick，每 tick 把水平速度写回 `方向 × 1.5`（方向取施放瞬间的视线水平投影，抬头看天时水平分量为 0 直接退回），并 `hurtMarked = true` 下发速度包；第 6 tick 结束把速度收到 `方向 × 1.5 × 0.7`，剩下交给冰面摩擦自然滑停。
- **撞人**：滑行期间每 tick 用 `AABB.intersects` 做**碰撞箱重叠**判定（玩家之间本来就能重叠，所以必须自己判），命中即双方立刻刹停（水平速度归零）、结束本次滑行；`DashState.hitTargets` 保证同一目标只吃一次。
- **眩晕**：直接复用上游三件套 `MOVE_BANED`（WASD / 跳跃 / 潜行 / 疾跑）+ `TURN_BANED`（鼠标转向与点击）+ `USED_BANED`，各 40 tick，`MobEffectKeyMixin` / `MobEffectMouseHandleSuppressMixin` 已经把这三种输入拦干净，不需要自己写锁操作代码。
- **提示**：冷却中按 G → 「快速滑行冷却中… 还需 X 秒」；体力不足 → 「体力不足，滑不动了」；不在地面 → 「只能站在地面上发动快速滑行」；撞上 → 双方都收到「撞上了！双方都滑倒在地」。

### 四、体力口径的坑：双端各自推进、没有同步包

上游体力就是 `PlayerEntityMixin.sprintingTicks`，客户端与服务端**各算各的**，全库没有任何体力同步包（HUD 直接读本地玩家的字段）。因此：

- 服务端用 `StaminaCommand.setStamina(player, value)` 扣自己那份，用于真正的门槛判定；
- 扣完通过 `RollerSkaterDashResultS2CPayload(stamina, cooldownTicks, success)` 回给本人，客户端写回本地副本，**体力条才会立刻缩短**；
- 失败时也回包（带当前体力），客户端据此校正，避免两端数值越飘越远。

### 五、改动文件

**新增**：`RollerSkaterProvider.java`（角色定义 + 滑行状态机 + 撞人眩晕）、`client/RollerSkaterClient.java`（G 键请求 / 体力回写 / 本地角色判定）、`network/RollerSkaterDashPayload.java`、`network/RollerSkaterDashResultS2CPayload.java`、`mixin/client/RollerSkaterFrictionMixin.java`。

**修改**：`FengLiangProvider.java`（注册第十一个角色、注释改「十一个角色」）、`FengLiangNetwork.java`（注册 C2S/S2C 包 + receiver）、`client/FengLiangClient.java`（G 键分支 + S2C 接收）、`RoleRuntimeFix.java`（`SPECS` 加 `roller_skater=(true,false,false,false,false,1,6000)`）、`FengLiangMod.java`（`applySpawnFix` 加 6000/max 1）、`fengliang.mixins.json`（client 段加 `client.RollerSkaterFrictionMixin`）、`lang/zh_cn.json` / `lang/en_us.json`（`role.fengliang.roller_skater.*`、`book.fengliang.roller_skater.*`、`message.fengliang.roller_skater.*`）、`README.md`。

### 六、产物

`gradle build --no-daemon` `BUILD SUCCESSFUL`；根 `fengliang.jar` = **798,774 字节 / SHA-256 `397b2526fcfa529c11f324a84beff71bf75a689f2ae391f1a68ec0397d2cd3c8`**，与 `build/libs/fengliang-1.0.0.jar` 一致。

| 备份 | 内容 |
|---|---|
| `fengliang.jar.bak_20261130_124619` | 782,281 / `30709b2b…`（11-29 清洁工版） |
| `fengliang.jar.bak_20261130_1320` | 784,511 / `ea003bda…`（胆小鬼武器判定版，制作旱冰运动员前） |

产物内已核：`RollerSkaterProvider` / `$DashState` / `client.RollerSkaterClient` / 两个 payload / `mixin.client.RollerSkaterFrictionMixin` 均在；`fengliang.mixins.json` 的 client 段含 `client.RollerSkaterFrictionMixin`；mixin 已 remap（`method_6091` = `travel`、`method_9499` = `getFriction`，owner `class_2248` = `Block`）；两份语言文件均可解析（zh_cn 共 149 键）。

### 七、未实机验证

需上服确认：① 角色书中四页齐全、颜色为冰蓝；② 体力条长度是其他平民的两倍；③ 站在任何方块上走路都明显打滑、起步慢、停下要滑一段；④ 站地面按 G 沿视线方向滑出约 9 格并保留惯性；⑤ 空中 / 水里 / 骑乘时按 G 被拦并提示；⑥ 冷却中按 G 提示剩余秒数；⑦ 滑行 6 次把体力耗到 100 以下后技能被拦、体力条同步缩短（**重点验双端体力是否一致**）；⑧ 撞到人双方同时被判眩晕 2 秒，期间不能移动、不能转视角、不能攻击或使用物品；⑨ 同一次滑行撞第二个人仍会触发（不同目标各一次）；⑩ 撞人后双方都停下且不再继续滑行；⑪ 与表演者同局时，表演者按 G 仍是原能力、Shift+G 仍是切人。

**文案待补**：`book.fengliang.roller_skater.story.body` / `collab.body` 目前是「（待补充）」。

## 2026-11-30 13:38 旱冰运动员手感调整（蓝冰 / 6 格 / 25s / 撞击门限 / HUD）+ 轻灵联动

用户 13:28 反馈「不够滑」并追加轻灵联动，逐项选定后重做。改动全部在旱冰运动员自身，未触碰其它角色。

### 一、数值与判定

| 项 | 旧 | 新 | 位置 |
|---|---|---|---|
| 地面摩擦 | `0.98`（普通冰） | **`0.989`（蓝冰）** | `RollerSkaterProvider.ICE_FRICTION`，客户端 `RollerSkaterFrictionMixin` |
| 惯性比例 | 70% | **90%** | `INERTIA_RATIO`（推进结束速度 1.8 格/tick） |
| 冲刺 | 1.5 格/tick × 6 tick ≈ 9 格 | **2.0 格/tick × 3 tick = 6 格** | `DASH_SPEED` / `DASH_TICKS` |
| 冷却 | 15 秒 | **25 秒** | `DASH_COOLDOWN_TICKS`（改为 `public`，客户端 HUD 复用） |
| 撞人生效条件 | 无（滑行中碰到就晕） | **实际水平速度 ≥ 0.34 格/tick**（疾跑 0.28 的 1.2 倍） | `IMPACT_SPEED` |
| 撞击惩罚 | 归零水平动量 + 2 秒三禁 | **归零 + 清 Speed 药水 + 清空移动速度属性修改器 + 2 秒缓慢 I + 2 秒三禁** | `stun()` |

- 速度取 `max(本 tick 位置差, deltaMovement 水平长度)`：位置差反映客户端真实位移，deltaMovement 兜住服务端首 tick 还没收到位置包的情况。
- 滑行生命周期改成两段：`pushEndTick` 前每 tick 强推 2.0；之后由 `inertiaApplied` 标记只设一次 1.8，靠蓝冰摩擦自然衰减。惯性段**继续检测撞击**，直到速度掉到门限以下或 `pushEnd + 40 tick` 保险线。
- 因此「撞墙被削速后再蹭到人」不会眩晕，符合「速度够快才算撞」的字面口径。
- 已知副作用：`AttributeInstance.removeModifiers()` 会清掉该玩家移动速度属性上的**全部**修改器（含装备/词条带来的加成）。装备类 modifier 由上游在装备变化时重算，通常 2 秒内恢复；若有词条靠 modifier 常驻加速，会一并被清。此项是用户选定「解除所有移速」的直接结果。

### 二、右下角技能 HUD

新增 `client/RollerSkaterHud.java`（`HudRenderCallback`），与表演者 HUD 同一像素口径（右边缘 6px、底边 20px、行距 13px、默认字体带阴影）：

- 第一行「快速滑行」（米白 `0xFFFFF4DC`）
- 第二行：冷却中「冷却中：X 秒」（蓝 `0xFF5EB7D8`）／就绪「就绪：按 G 滑行」（绿 `0xFF72C17B`）

倒计时用**客户端 tick**（`RollerSkaterClient.tickClient()`）而不是墙钟：服务端按 tick 扣冷却，TPS 波动时毫秒换算会对不上。`OnGameStartedClient` 时清零，避免跨局残留。

### 三、轻灵联动

上游「轻灵」= `stupid_express:feather`（`SEModifiers.FEATHER`，游戏内说明「你没有碰撞体积」），默认随机概率为 0，所以不会与本次 15% 叠加。

- **15% 概率**：角色分配回调 `ModdedRoleAssigned` → `RollerSkaterProvider.onRoleAssigned` → 掷骰 `FEATHER_CHANCE = 0.15`，用 `HMLModifiers.getModifier("stupid_express:feather")` 按 id 反查（避免依赖上游初始化时序），再 `WorldModifierComponent.addModifier(uuid, feather)` 授予（该方法内部 `sync()`，客户端词条列表会显示）。
- **撞人豁免**：`hitSomeone` 开头判撞击者、循环内判被撞者，**任一方带轻灵都直接跳过**。理由：轻灵就是没有碰撞体积，两边都穿不过去。
- 之所以要显式判：轻灵只跳过实体推挤，**AABB 仍然存在**，不判的话 `box.intersects` 照样命中。
- 词条与其它全局词条可共存（用户口径「额外的」）。

### 四、产物

| 项 | 值 |
|---|---|
| 构建 | `gradle build --no-daemon` → BUILD SUCCESSFUL |
| 产物 | `fengliang.jar` = **802,490 字节 / `1de102d4…`**，与 `build/libs` 一致 |
| 备份 | `fengliang.jar.bak_20261130_1336`（798,774 / `397b2526…`，旱冰运动员首版） |

产物内已核：`RollerSkaterProvider` / `$DashState` / `client.RollerSkaterClient` / `client.RollerSkaterHud` / 两个 payload / `mixin.client.RollerSkaterFrictionMixin` 均在；两份语言文件均可解析（zh_cn 149 键 / en_us 125 键）。

### 五、未实机验证

① 任何地面上滑行距离明显变长、松手后能滑很远；② 技能滑出 6 格后继续滑行约 10~15 格才停；③ 右下角常显「快速滑行 / 就绪」两行，放完后变「冷却中：25 秒」并逐秒递减；④ 冷却 25 秒后恢复就绪；⑤ 撞人双方眩晕 2 秒、不能移动/转视角/攻击，且速度药水被清；⑥ 惯性末段（速度已慢）蹭到人不眩晕；⑦ 撞墙减速后蹭到人不眩晕；⑧ 带轻灵时滑行穿过人不产生任何眩晕，HUD 与冲刺本身仍正常；⑨ 15% 概率抽样（多次开局）能看到词条出现在角色书/词条栏。

## 2026-11-30 13:47 旱冰运动员：惯性拉满 100%

用户 13:44 反馈「惯性太小」，选定 A 档。

- `INERTIA_RATIO` **0.9 → 1.0**：推进 3 tick（6 格）结束后不再减速，直接以 2.0 格/tick 进入惯性段，之后全靠蓝冰摩擦（每 tick ×0.9）自然衰减。
- 实际总位移从约 21 格提到约 **26 格**（6 格推进 + 约 20 格惯性）。上限受原版「地面移动每 tick 至少 ×0.91」的固定乘数限制，单靠调比例已到顶，再想更远只能改摩擦或让服务端托管惯性。
- 介绍页（中/英）同步改为「结束后不减速，带着全部惯性继续滑行」。
- 产物 `fengliang.jar` = **802,487 字节 / `c0c31e1a…`**，备份 `fengliang.jar.bak_20261130_1347`（802,490 / `1de102d4…`）。

**未实机验证**：① 推进停止后速度是否完全不断档、能一路滑到约 20 格；② 刹车/转向在惯性段是否仍可控；③ 惯性段撞人（速度 ≥0.34）是否照常眩晕。

## 2026-11-30 22:55 旱冰运动员：冲刺降速 + 地速 +25%

用户 22:52 反馈「冲刺太快」「基础地速拉不上去」，逐项确认后调整。

### 一、冲刺降速

- `DASH_SPEED` **2.0 → 1.2 格/tick**，`DASH_TICKS` 保持 3 → 推进段从 6 格变为 **3.6 格**（用户明确选择不要补回 6 格）。
- 惯性比例仍是 100%，但初速随 `DASH_SPEED` 一起降到 1.2：惯性段约 **8.6 格**（速度衰减到 0.34 门限约 12 tick），总位移约 **12 格**（原 2.0 版约 23 格）。
- 上一节「约 20 格惯性 / 26 格总位移」是按无限等比级数估的上界，实际会在门限处截止，以本节数字为准。

### 二、地速 +25%

- 实现方式是 `MOVEMENT_SPEED` 属性**基础值** 0.1 → **0.125**（`GROUND_SPEED_MULTIPLIER = 1.25`），不是加 `AttributeModifier`。
- 原因：本模组 `PlayerBaseSpeedMixin` 在 `Player#getSpeed()` 最外层只按 `baseValue / 0.1` 缩放上游 SRE 的固定 0.07/0.1，**属性上的 modifier 完全不参与计算**——所以药水、装备、`/attribute modifier` 在这个包里都提不了地速，只能改基础值。
- 生效点：`ModdedRoleAssigned` 时立即写一次；`onServerTick` 每 10 tick 对存活的旱冰运动员兜底校正一次（`BaseSpeedReset` 开局会复位 0.1，命令方块也可能改回去）。只在偏差 >1e-6 时写，避免每 tick 触发属性同步。
- 与「解除所有移速」不冲突：`stun()` 的 `removeModifiers()` 清的是 modifier，基础值不受影响，角色被动不会被眩晕清掉。
- 介绍页中英文已同步（3.6 格、地速 +25%）。

### 三、产物

| 项 | 值 |
|---|---|
| 构建 | `gradle build --no-daemon` → BUILD SUCCESSFUL |
| 产物 | `fengliang.jar` = **802,835 字节 / `bbb41765…`**，与 `build/libs` 一致 |
| 备份 | `fengliang.jar.bak_20261130_2255`（802,487 / `c0c31e1a…`，冲刺 2.0 版） |
| 校验 | zh_cn / en_us 均可解析 |

### 四、未实机验证

① 冲刺是否明显变慢、推进约 3.6 格；② 推进结束后仍不减速、惯性段约 8 格；③ 走路/疾跑是否比其它平民快约 25%（可对照同场平民直线跑）；④ 开局复位后地速是否在 10 tick 内补回；⑤ 被自己撞眩晕后地速是否仍然保持（验证基础值没被清）；⑥ 带轻灵时撞人仍无判定。

## 2026-11-30 23:03 修复：清洁工角色书无条目（ID 与上游「清道夫」撞车）

**现象**：游戏内角色书里翻不到清洁工这一条。

**根因**：上游 `star_rail_express` 已经注册了 `noellesroles:cleaner` —— 「清道夫」，杀手阵营，硫酸桶清尸 + 技能清掉落物（语言键 `announcement.star.role.cleaner` = 清道夫、`info.screen.roleid.cleaner` 有完整说明）。而 `TMMRoles.registerRole` 的实现是 `ROLES.put(id, role)` **直接覆盖**，谁后注册谁赢；本模组的清洁工用同一个 ID，两个定义互相顶掉，角色书列表（`Noellesroles.getAllRolesSorted()` = `TMMRoles.ROLES.values()`）里这一条就废了。

**修复**：角色 ID 从 `cleaner` 改为 **`corpse_cleaner`**（用户选定）。

- `CleanerProvider.KEY` / `ID` → `noellesroles:corpse_cleaner`，并在字段注释里写明不能再用 `cleaner`。
- `RoleRuntimeFix.SPECS` 的 id 同步 → `corpse_cleaner`；`FengLiangMod.applySpawnFix` 走 `CleanerProvider.ID` 常量，自动跟随。
- 语言键 `role.fengliang.cleaner.description` 首行的 id 行改为 `noellesroles:corpse_cleaner`（其余 `role.fengliang.cleaner.*` 是展示键，不受 ID 影响，保留）。
- 补上游公告风格键（zh_cn / en_us 各 3 条）：`announcement.star.role.corpse_cleaner`、`announcement.star.role.noellesroles.corpse_cleaner`、`announcement.star.goals.corpse_cleaner`，避免开局公告显示原始键名。
- 副作用（正向）：上游「清道夫」不再被本模组覆盖，恢复原样。

**产物**：`fengliang.jar` = **802,941 字节 / `182fd3f2…`**，备份 `fengliang.jar.bak_20261130_2300`（802,835 / `bbb41765…`）。语言文件 zh_cn 152 键 / en_us 128 键，均可解析。

**未实机验证**：① 角色书「全部」分类里出现「清洁工」并可点开四页；② 开局公告显示「清洁工」而不是键名；③ 服务器配置界面能按 `corpse_cleaner` 单独调概率/禁用；④ 上游「清道夫」仍在角色书里且功能正常；⑤ 旧存档/配置里针对 `cleaner` 的禁用记录不再影响本角色。

## 2026-12-01 00:35 旱冰运动员：衰减 ×0.98、入水即断、全员心情按阵营重写

**① 地面衰减从每 tick ×0.9 放缓到 ×0.98（用户选定「很缓」档）**

- 1.21.1 的最终衰减乘数在 `LivingEntity.travel` 里是 `摩擦 × 0.91`，所以只把摩擦抬到 0.989 最多只能到 ×0.9，这就是之前「调了摩擦却感觉没变滑」的原因。
- 新增 `RollerSkaterProvider.DECAY_MULTIPLIER = 0.98F / ICE_FRICTION ≈ 0.991`，客户端 `RollerSkaterFrictionMixin` 用 `@ModifyConstant(method = "travel", constant = @Constant(floatValue = 0.91F, ordinal = 0))` **只替换地面分支**那一个 0.91，空中分支保持原版（否则跳跃也会变成几乎不减速）。
- `INERTIA_MAX_TICKS` 40 → **70**：×0.98 下 1.2 格/tick 要约 62 tick 才衰减到撞击门限 0.34，上限 40 会让后半段（速度仍高于门限）撞人不眩晕。
- 作用范围是全局：日常走路、起步、刹车一起吃这个衰减，不只是冲刺惯性段。

**② 在水中不能积累速度（用户选定「入水即断」）**

- `onServerTick` 的滑行循环里，每 tick 先判 `isInWater() || isInLava()`：一旦入水就结束本次滑行、把水平动量清零（保留 y），并提示「入水了，滑行被打断」。
- 修的是两条真实路径：推进段的 `setDeltaMovement` 会把玩家在水里硬推 3 tick；惯性动量也会带进水里。发动时的 `isInWater` 拦截原本就有。

**③ 左上角心情按阵营重写（用户选定「全部角色按阵营重写」）**

- 根因：上游 `HudMoodRenderer.renderCivilian` 画图标用的是**不带 tint** 的 `blitSprite(Identifier,int,int,int,int)`，`getMoodColor()` 只作用于图标下方那条心情条 —— 图标永远是纹理原色（黄脸）。所以「平民显示黄色中立」不是阵营字段错，而是图标根本没上色。
- `RoleRuntimeFix.applyMood()` 按 `SPECS` 显式写：杀手 → `FAKE` + 红；杀手中立 → `REAL` + 金 `0xFFD700`；平民与警长 → `REAL` + 绿 `0x55FF55`。注册时（`track()`，双端都跑）与每局开局各写一次。
- 新增客户端 `HudMoodTintMixin`：`@WrapOperation` 只拦 `renderCivilian` 里那一次无 tint 的 `blitSprite`，换成带 color 的重载，颜色取本角色的 `getMoodColor()`。**只对 `RoleRuntimeFix.isFengLiangRole()` 认可的本模组 11 个角色生效**，上游「清道夫」等角色不受影响。

**产物**：`fengliang.jar` = **805,233 字节 / `15c750f6…`**，备份 `fengliang.jar.bak_20261201_0035`（802,941 / `182fd3f2…`）。语言键新增 `message.fengliang.roller_skater.water_stop`（zh_cn 153 键 / en_us 129 键）。

**未实机验证**：① 松手后的滑行距离与刹车是否还控得住（目标每 tick 保留 98%）；② 跳跃后空中是否仍是原版衰减、没有变成滑翔；③ 冲进水里是否立刻停住且不再被推进；④ 左上角心情图标是否变成绿色（平民）、金色（清洁工）、红色（杀手）；⑤ 上游其它平民角色的心情图标是否保持原样未被染色。

## 2026-12-01 13:20 修复：清洁工长按清理的「打断后按不动 / 提示不闪」

**现象**：清洁工手持扫帚长按右键清理时，中断（移动 / 受伤 / 换物 / 尸体消失）后继续按住右键没有反应、必须松手重按；刷子动画会一直摆到 200 tick 才停；倒计时只有固定颜色的 actionbar 文字，没有闪烁，最后 1 秒也没有提示收尾。

**根因**：`stopUsingItem()` 只在「松手」分支调用，另外四个中断分支与 `complete()` 都没调；而且**服务端的 `stopUsingItem()` 不会同步到客户端**。客户端一旦仍处于 `isUsingItem()`，原版 `Minecraft` 在按住右键时就不会再调 `startUseItem()`、也不会再发交互包，于是「按住没反应」；同时客户端刷子的 `UseAnim.BRUSH` 摆动要等到 200 tick 自然结束。

### 改动

1. **新增 S2C 空包**：`network/CleanerStopS2CPayload`（`fengliang:cleaner_stop`，`StreamCodec.unit`）。`FengLiangNetwork` 注册 `playS2C`，`FengLiangClient` 收到后主线程 `player.stopUsingItem()`。
2. **五类中断全部停用双端状态**：`CleanerProvider.stopUse(player, cause)` 统一做 `stopUsingItem()` + 发 stop 包 + 分原因提示；`complete()` 也先停用再结算。中断原因枚举 `RELEASE / SWAP / MOVE / HURT / BODY_GONE`，对应新键 `message.fengliang.cleaner.interrupted.<cause>`。
3. **倒计时改整秒 + 末秒闪烁**：`remaining > 20` 时每 5 tick 发 `progress`，秒数向上取整（不再出现 3.0→2.8→2.5 的乱跳）；`remaining <= 20` 时改用 `progress.final`，每 4 tick 刷新一次，`RED` / `GOLD` 交替（约 2.5Hz）。
4. **actionbar 限流**：`LAST_HINT_TICK` 按玩家记录，开始 / 中断 / 扫帚冷却三类可重复文案 20 tick 内只显示一条，避免按住右键时每秒刷五条。
5. **文案校正**：`role.fengliang.cleaner.simple` 的「+25 金币」改为 **+15**（zh / en），与 `REWARD_COINS=15` 一致；`description` 原本就是 15，不动。

参数：站桩 60 tick、**位移容错 0.5 格**（13:29 由用户指定从 0.15 改成 0.5，见下）、距离 4.5 格、15 秒扫帚冷却、15 金币。

### 2026-12-01 13:29 位移容错 0.15 → 0.5 格

**现象（修完上面那条后出现）**：清洁工长按右键时「开始清理…」与「清理被打断」两条 actionbar 互相覆盖闪烁，进度反复重置，永远攒不满 3 秒、清不掉尸体。

**根因**：新增的 `cleaner_stop` 包让客户端退出 `isUsingItem()`，原版按住右键每 4 tick 自动重试 `startUseItem` → 服务端重新建会话 → 下一 tick 又因位移超阈值被打断，形成「开始 ↔ 打断」循环；而 0.15 格的绝对坐标容错太严，轻微挪位、被推、载具微动都会触顶。

**改动**：`CleanerProvider.MAX_DRIFT_SQR` 由 `0.15²` 改为 **`0.5²`（=0.25）**，其余判定与提示逻辑不变。绝对坐标判定本身没改，因此列车持续移动累计超过 0.5 格时仍会中断（若后续仍不够用，可改为「玩家与尸体的相对位移」判定）。

**产物**：`fengliang.jar` = **808,509 字节 / `18b96ac5…`**，备份 `fengliang.jar.bak_20261201_1329`（808,522 / `d09ead1a…`，即容错 0.15 版）。

### 2026-12-01 13:40 拆开「松开了右键」误报：去掉对象引用比对

**现象**：容错放宽到 0.5 格后，用户按住右键不放、站在静止地面、期间没有任何操作，仍然在 **0.1 秒内**提示「清理被打断：松开了右键」，尸体清不掉。

**复核（反编译上游确认）**：① `BrushItem.getUseDuration` 返回 200、`getUseAnimation` 返回 `BRUSH`，不是「0 tick 立刻结束」；② `ServerPlayNetworkHandler` 只有「挖方块」和「换快捷栏槽位」两条路径会 `stopUsingItem`，处理右键交互 / 使用物品的路径都不会偷停；③ 1.21.1 的 `isUsingItem()` 读的是实体同步标志位（`entityData` bit0），不是「剩余 tick > 0」。

**根因判断**：旧判定把「是否还在清理」压在 `player.getUseItem() != session.broom()` 这个**对象引用比较**上。服务端 `ItemStack` 一旦被同步/替换，引用就对不上，于是每 tick 都走「松手」分支；与玩家是否真松手、是否移动无关。

**改动**（`CleanerProvider`）：

1. 判定全部改成**语义判定**，不再比较对象引用：
   - `!player.isUsingItem()` → `USING_LOST`（使用状态丢失）；
   - `!isBroom(player.getMainHandItem())` → `SWAP`（换成别的物品）；
   - `!ItemStack.isSameItemSameComponents(mainHand, session.broom())` → `HELD_MISMATCH`（还是扫帚但不是同一把）。
2. `InterruptCause` 去掉 `RELEASE`，新增 `USING_LOST` / `HELD_MISMATCH`；语言键 `interrupted.release` 同步换成 `interrupted.using_lost` / `interrupted.held_mismatch`（zh / en）。
3. 效果：若还断，提示会直接指出是「使用状态丢失」还是「手持记录不一致」，不用再猜。

**产物**：`fengliang.jar` = **808,703 字节 / `04734b3e…`**，备份 `fengliang.jar.bak_20261201_1340`（808,509 / `18b96ac5…`）。语言键 zh_cn 161 / en_us 137。

**未实机验证**：① 按住不动能否稳定清完 3 秒；② 若仍中断，看 actionbar 写的是「使用状态丢失」还是「手持扫帚记录不一致」；③ 移动 / 受伤 / 换物 / 尸体消失四条仍按原样触发。

**未实机验证**：① 中断后按住右键能否直接重新开始（不必松手）；② 刷子摆动是否在中断/完成时立刻停下；③ 最后 1 秒是否红 / 金交替闪烁；④ 五类中断文案是否各自正确（松开 / 换物 / 移动 / 受伤 / 尸体消失）；⑤ 完成后按住右键是否只提示冷却且不刷屏；⑥ 角色书简介是否显示 +15 金币。

### 2026-12-01 13:50 改用「交互包心跳」判定长按，去掉刷子左右摆动

**现象**：改完后 actionbar 明确显示「清理被打断：使用状态丢失」，按住右键仍然清不掉；同时用户要求去掉刷子左右摇摆的动作。

**根因（已用字节码确认）**：长按判定压在 `player.isUsingItem()` 上，而客户端的 `Minecraft.startUseItem` 只有在 **`rightClickDelay == 0` 且 `!player.isUsingItem()`** 时才会重发交互包。所以一旦服务端那个同步标志位被清（客户端释放包或其它模组所为），服务端判「丢失」，客户端又因仍处于 using 不再发包 → 服务端永远等不到下一包，进度彻底锁死。另外 `UseAnim.BRUSH` 的左右摆动正是 `startUsingItem` 触发的。

**改动**（`CleanerProvider` + 语言文件）：

1. **双端都不再调 `startUsingItem`**：刷子不再播放 `UseAnim.BRUSH` 的左右摆动。
2. 服务端改用**交互包心跳**：`CleanSession` 增加 `lastSeenTick`；同一具尸体 + 同一把扫帚且未超时的重复交互包只刷新 `lastSeenTick`，**不重置 `startTick`**（否则客户端每 4 tick 一包会把进度永久钉在 4 tick）；新增 `HEARTBEAT_TIMEOUT_TICKS = 10`，超时即判 `RELEASE`（松开了右键）。
3. `InterruptCause.USING_LOST` 改为 `RELEASE`，语言键 `interrupted.using_lost` → `interrupted.release`（zh「清理被打断：松开了右键」/ en「Cleaning interrupted: right-click released」）。
4. `cleaner_stop` 空包与 `stopUsingItem()` 保留作**兜底**：若别的模组把玩家塞进 using，心跳会断，这个包负责把客户端踢出使用状态让发包恢复。
5. 「开始清理」提示只在新建会话时发，心跳续期不再重复。

**产物**：`fengliang.jar` = **808,909 字节 / `dd1d1294…`**，备份 `fengliang.jar.bak_20261201_1350`（808,703 / `04734b3e…`）。

**未实机验证**：① 按住右键能否连续清完 3 秒并成功清尸；② 刷子是否完全不再左右摆动；③ 松手后 0.5 秒内出现「松开了右键」；④ 准星移开尸体会不会同样中断（会，提示同为「松开了右键」）；⑤ 中断后按住右键能否自动重新开始；⑥ 位移 0.5 格容错在列车上是否仍会误判（未改判定方式，只是不再依赖使用状态）。

### 2026-12-01 14:09 清洁工改回「真实心情」+ 最后一秒不再变色

**现象**：清洁工左上角心情图标不显示，且用户确认它是「假心情」—— san 不下降。

**根因（反编译确认）**：
1. `SREPlayerMoodComponent.addMood` / `setMood` 只有在 `role.getMoodType() == MoodType.REAL` 时才真正改数值。运行时若为 `FAKE`（假心情），san 永远不降。
2. `HudMoodRenderer.renderHud` 只有两条分支：`FAKE → renderKiller`、`REAL → renderCivilian`，其它值什么都不画。清洁工属于杀手阵营（`isKillerTeam` 真）但不是杀手本人，上游按杀手口径把它当成 FAKE，于是既不走普通心情渲染、san 也不降。
3. 注册期 `RoleRuntimeFix.applyMood` 写的 `REAL` 会被 habitrain_core 的 baseline / overlay 回写覆盖，所以只在注册/开局阶段写一次不够。

**改动**：
1. `RoleRuntimeFix` 新增 `wantsRealMood(id)`（杀手中立口径：`!killer && (neutralForKiller || neutrals)`）与 `forceRealMood(role)`（REAL + 金 `0xFFD700`），`applyMood` 的中立分支改为复用后者。
2. `RoleRuntimeFix.registerEarly()` 注册 `END_SERVER_TICK`：每 tick 对在线玩家取实际角色对象，凡 `wantsRealMood` 且不是 REAL 就写回 —— 这样 san 恢复下降。角色正确时只做一次字段比较即返回。
3. `HudMoodTintMixin` 在 `HudMoodRenderer.renderHud` HEAD 加同样的客户端校正（杀手中立强制 REAL；其它本模组角色若 moodType 被清空则补 REAL），并把染色从 `renderCivilian` 扩展到 `renderKiller` —— 两条分支的图标都会按 `getMoodColor()` 上色。
4. 清洁工清理倒计时：删掉最后一秒的红 / 金交替闪烁，最后一秒走同一条普通文案（每 20 tick 一条「还剩 1 秒」），全程不变色。`FLASH_INTERVAL_TICKS`、`ChatFormatting` 导入与 `message.fengliang.cleaner.progress.final` 键一并删除。

**产物**：`fengliang.jar` = **810,027 字节 / `dbab241d…`**，备份 `fengliang.jar.bak_20261201_1409`（809,279 / `62c21a48…`）。语言键 zh_cn 160 / en_us 136。

**未实机验证**：① 清洁工左上角是否出现金色心情图标、且走普通心情渲染；② san 是否恢复下降；③ 杀手角色仍是假心情、san 不降（未被误改）；④ 清理倒计时最后一秒是否纯白不闪。

### 2026-12-01 17:27 清洁工心情改回「假心情 + 浅粉」，better_dream 脱离彩蛋体系

**需求**：① 清洁工左上角心情颜色应为粉红色，和嬉命人、爱慕者一样，阵营也同它们；② 更好的 dream 移出彩蛋角色范围，改为正常杀手池刷新。

**上游实测（`ModRoles` 静态块反编译）**：

| | 嬉命人 `embalmer` | 爱慕者 `admirer` |
|---|---|---|
| 颜色 | `(255,140,140)` | `(255,192,203)` |
| MoodType | `FAKE` | `FAKE` |
| isNeutralForKiller | true | true |
| isNeutrals | false | false |
| isInnocent / canUseKiller | false / false | false / false |

`renderKiller` 的图标选择：`isNeutrals && !isNeutralForKiller → MOOD_NEU`、`isNeutrals && isNeutralForKiller → MOOD_JESTER`、`isInnocent → MOOD_HAPPY`、否则 `MOOD_KILLER`；颜色取 `getMoodColor()`，只作用于心情条（图标靠本模组 `HudMoodTintMixin` 染色）。

**改动**：

1. `RoleRuntimeFix.SPECS` 里清洁工的 `neutrals` 由 `true` 改为 `false`（与两个参照角色一致）；`CleanerProvider` 的 faction 由 `.neutral().neutralForKiller()` 改为 `.notNeutral().neutralForKiller()`，`presentation.moodType` 由 `REAL` 改为 `FAKE`。
2. `wantsRealMood` / `forceRealMood`（REAL + 金 `0xFFD700`）改名为 `wantsNeutralMood` / `forceNeutralMood`：`FAKE` + 浅粉 `(255,192,203)`，并新增常量 `NEUTRAL_MOOD_PINK = 0xFFFFC0CB`。服务端每 tick 校正与客户端 `HudMoodTintMixin` 入口校正都改为比对新口径（moodType 或 moodColor 任一不符就重写）。
3. 清洁工因此回到**假心情**：san 不再下降，图标走 `renderKiller` + `MOOD_KILLER`，心情条与图标染色均为浅粉 —— 与嬉命人 / 爱慕者逐项一致。
4. `BetterDreamProvider.createRole` 的基类由 `EggRole` 换成 `NormalRole`。`EggRole.canBeRandomed()` 是 `InitModRolesMax.isEggEnabled && super.canBeRandomed()`，彩蛋开关一关就永远抽不到，且构造里 `addFlag("bouns")` 会把它归入彩蛋组。换基类后 `canBeRandomed()` 直接读角色字段，正常进杀手池。
5. better_dream 的刷新概率按用户选择保持不变：仍沿用 `ModRoles.DREAM` 的 `enableChance=-1`（不设概率上限）、`max 1`、`needPlayerCount=-1`。`FengLiangMod.applySpawnFix()` 相应条目未改。

**产物**：`fengliang.jar` = **810,126 字节 / `cfa90f1e…`**，备份 `fengliang.jar.bak_20261201_1726`（810,027 / `dbab241d…`）。

**未实机验证**：① 清洁工左上角图标是否变成杀手图标（`MOOD_KILLER`）且染成浅粉 `(255,192,203)`，心情条同色；② 清洁工 san 是否确实不再下降（假心情）；③ 杀手误杀清洁工是否开始计入队友违规（`isNeutrals` 由 true 改 false 后的预期副作用，`TeamKillViolationHandler` 不再豁免）；④ better_dream 在彩蛋开关关闭时是否仍能进杀手池刷新；⑤ better_dream 仍能正常触发制酒 / 切换 / 巨幕面具。

### 2026-12-01 22:07 删除清洁工「联动」页、修复心情图标整块消失、透视改为按键开关

**需求**：① 删掉清洁工角色书里的「联动」页；② 清洁工左上角心情图标不显示（心情条正常），要与爱慕者一致；③ 清洁工透视不再常驻，改按本能透视键开关。

**① 联动页**：`CleanerProvider` 的 book 由 4 页（intro / detail / story / collab）改为 3 页；同时删除 `book.fengliang.cleaner.collab.title` / `.body` 两个语言键（zh 160 → 158、en 136 → 134）。

**② 图标消失的根因（反编译确认，是本模组自己引入的）**：`FakeGuiGraphics` 有一个 6 参数重载 `blitSprite(ResourceLocation,int,int,int,int,int)`，但**第 6 个 int 是 z 深度**（内部转调 `enqueueBlitSpriteZ`），不是颜色。上一轮把粉色 `0xFFFFC0CB` 当 ARGB 传进去，图标就被画到 `z=4294954187` 这一层、整块被裁掉 —— 所以「心情条还在、图标消失」。该类**也没有任何带 color 的 blit 重载**，图标染色在这个优化渲染层里走不通。现已删除 `HudMoodTintMixin` 里 `renderCivilian` / `renderKiller` 两处 `@WrapOperation`，只保留 `renderHud` HEAD 的 moodType 兜底；图标恢复贴图原色，与嬉命人 / 爱慕者（上游本来就不给图标染色）完全一致，心情条仍取 `getMoodColor()` 的浅粉 `(255,192,203)`。

**③ 透视不再常驻**：`CleanerInstinctColor.resolve` 开头新增 `if (!instinctOn) return pass();`。上游 `InstinctManager.getInstinctHighlight` 虽然先算了 `SREClient.isInstinctEnabled()`，但**自定义颜色分支在那道闸门之前就 return** —— 早前这里无视 `instinctOn` 直接给颜色，等于绕过闸门，表现就是全程常驻。未开透视时现在会落到上游 `instinctOn == false → OptionalInt.empty()`。同时 `CleanerProvider` 的 presentation 新增 `visibility(RoleVisibilityProfile.builder().canUseInstinct())`：上游 `isInstinctEnabled()` 要求 `role.canUseInstinct()` 为真，而清洁工 `isKiller()` 为 false，不配这一项透视键按了没反应。

**未改**：清洁工的能力描述文案（用户 2026-12-01 明确选择「不改文案」），`role.fengliang.cleaner.simple` / `.description` 里仍写着「常驻透视」，与实际行为已不一致。

**产物**：`fengliang.jar` = **809,463 字节 / `b87ebf65…`**，备份 `fengliang.jar.bak_20261201_2205`（810,126 / `cfa90f1e…`）。

**未实机验证**：① 清洁工角色书是否只剩 介绍 / 详情 / 故事 三页；② 左上角心情图标是否恢复显示（杀手图标、原色），心情条是否仍为浅粉；③ 未按透视键时是否完全看不到透视高亮；④ 按本能透视键后是否能开启、且只看得见杀手阵营，再按能关闭；⑤ 其它角色（杀手/平民/警长）心情图标未被这次的改动影响。

### 2026-12-01 22:26 协作准则变更：README 写入改为「最高批准、无需确认」

**用户原话（2026-12-01 22:26）**：「readme 你随时可以写，这是最高批准，不需要我确认，只有我明确说不允许写入 readme 时你才不准写入，把这一准则写入 readme，并写在开头位置」。

**改动（仅本 README）**：

1. 在标题正下方**开头位置**新增「最高准则」引用块：`README.md` 随时可以写入、无需再向用户确认，除非用户当次明确说「不允许写入 README」。
2. 「协作规则（必须遵守）」第一条同步改写为该准则，并标注其优先级高于下列所有条款（原条目「`README.md` 可以自由编辑」的表述已升级为「最高批准」）。
3. 除 `README.md` 外的一切文件（代码、资源、语言文件、jar 及构建产物）仍沿用原规则：必须先给方案与选项、经用户明确选定后才可动手。

**未改动**：任何代码、资源、语言文件、构建产物；未重新构建、未替换 `fengliang.jar`。

### 2026-12-01 22:36 清洁工死亡后交还上游透视（不再保持生前尸体透视）

**需求**：清洁工死后应进入普通玩家的正常透视，而不是仍然保持生前的尸体透视。

**根因（反编译 `star_rail_express-4.3.0.jar` 确认）**：`CleanerInstinctColor` 同时注册了 `ALIVE_COMMON_BEFORE_EVENT` 与 `SPECTATOR_COMMON_EVENT`，但 `resolve` 里没有「视角本人是否已死亡」的判断。SRE 死亡后玩家被切成旁观者，上游 `InstinctManager.getInstinctHighlight` 走旁观者分支（`GameUtils.isPlayerAliveAndSurvival` 为假 → 触发 `SPECTATOR_COMMON_EVENT`），可本模组的 handler 依旧认出「视角角色 = 清洁工」，继续把活人一律 `no()`、只给自己染尸体 —— 表现就是死后还是生前那套透视。

**上游死亡后的正常链路**：`SPECTATOR_COMMON_EVENT` 全部 `pass()` 后 → 命中白名单 → 目标为玩家且非隐形时，旁观者/创造者视角取该玩家角色 `color()`，无角色取 `TMMRoles.DISCOVERY_CIVILIAN.color()`；随后还有 `instinctOn` 总闸门。

**改动**：`CleanerInstinctColor.resolve` 在 `!instinctOn` 判断之后、清洁工身份判断之前新增：

```java
if (viewer.isSpectator()) {
    return TrueFalseAndCustomResult.pass();
}
```

判据按用户 2026-12-01 22:33 选择「仅旁观者状态」（不含 `isAlive()` / 创造模式）。因此死亡屏期若尚未切成旁观者，仍会短暂沿用生前透视；切成旁观者后立即交还。类注释同步补充说明。

**未改**：`FRESH_BODY_TICKS`（1 分钟）与白/淡灰两色、活人 `no()` 的口径（仅对**活着**的清洁工生效）、清理倒计时、心情与角色书。缓存无需手动清：上游客户端 tick 每 5 tick 调一次 `updateInstinctCache` 重算已缓存条目，最多约 0.25 秒生效。

**产物**：`fengliang.jar` = **810,106 字节 / `447e673f…`**，备份 `fengliang.jar.bak_20261201_2236`（810,059 / `61dea8c1…`）。

**未实机验证**：① 清洁工死亡变旁观者后，按本能透视键是否看到活人的职业色描边（而不是空）；② 死后是否还能看到自己生前的尸体白/淡灰高亮（预期：看不到）；③ 活着时的口径未回归：开透视仍只见尸体、看不见活人；④ 若服务器为「按住键」模式，旁观者状态下上游本身不开透视，属预期而非 bug。

### 2026-12-02 00:20 新增角色「养菇人」（杀手中立）

**需求（用户 2026-12-01、12-02 逐项确认）**：杀手中立阵营，靠种植与下药蘑菇作战；刷新概率 60%（`enableChance=6000`）、占 1 个杀手位；浅粉心情；给 1 个孢子、角色书三页。

**角色与商店**：`noellesroles:mushroom_grower`，`.faction(notNeutral().neutralForKiller())`、`.moodType(FAKE)`、`.color(0xFF6B8E5A)`、`.visibility(canUseInstinct().instinctNightVision())`、`.occupiedRoleCount(1)`。商店：孢子 100（TOOL）、见手青 25、孢子菇 50、未知蘑菇 50、毒蘑菇 100（后四者均为 POISON 页）。

**五个物品**（全部 `fengliang:` 命名空间、`stacksTo(4)`、进 `food_and_drinks` 创造页）：

| 物品 ID | 外观（用户指定） |
| --- | --- |
| `mushroom_spore`（孢子） | 骨粉 `bone_meal` |
| `blue_bolete`（见手青） | 白蘑菇 → 原版棕蘑菇 `brown_mushroom` |
| `spore_bomb`（孢子菇） | 红蘑菇 `red_mushroom` |
| `unknown_mushroom`（未知蘑菇） | 诡异菌 `warped_fungus` |
| `poison_mushroom`（毒蘑菇） | 绯红菌 `crimson_fungus` |

**成长机制**（`GrowingMushroomEntity`）：右键地面种下，15 秒进一阶段、共 3 阶段（`STAGE_TICKS=300`、`MAX_STAGE=2`、`MAX_PICKS=3`）。阶段 0 彻底不可交互（`isPickable()` / `isAttackable()` 均为 `getStage()>0`）。成熟与采摘按用户 12-02 更正：

- **采完回阶段 0 重新长 45 秒**，不是「连点一次采完 3 个」。
- **左键只会破坏当前成熟度最高的那株**：`hurt()` 先判 `source.getEntity() instanceof Player`（环境伤害无效），再转交 `highestNearbyMushroom()`（`getBoundingBox().inflate(1.5)` 内取 `getStage()` 最大者）。
- **每进入下一阶段消耗一具尸体**（用户 12-02 更正「每次加速时消耗一具，骷髅不消耗」）：`growthStep()` 半径 3 格内找到新鲜尸体就返回 ×2 并置 `stageHadCorpse`，进阶段时若该标记为真才 `corruptNearbyCorpse()` 把尸体变骷髅（`setCorrupted(true)`），骷髅不再被计入。
- 阶段 2 被杀手阵营打死 → 掉落随机蘑菇（四种商店蘑菇等概率，不含孢子）；被好人打死 → 只有种植者收到提示。

**四种蘑菇效果**（`MushroomLacing.apply`）：

- **见手青**（`BLUE_BOLETE`）：`addMood(-0.25)` + 8 秒幻觉。
- **孢子菇**（`SPORE_BOMB`）：右键地面直接布置、潜行右键抛出；3 格内有玩家自动引爆，范围内缓慢 10 秒 + 失明 5 秒 + 8 秒幻觉。
- **未知蘑菇**（`UNKNOWN`）：随机 1 级药水效果 10 秒，**正向 30% / 负面 70%**，正向池 速度/跳跃提升/夜视/急迫，负面池 缓慢/失明/黑暗/发光。
- **毒蘑菇**（`POISON`）：走毒师的毒 `SREPlayerPoisonComponent.setPoisonTicks(800, applierId)` = 40 秒后致死（用户口径「中毒走毒师的毒，可以致人死亡」），下药后 2 分钟未取食自动失活。

**「幻觉」的最终口径（用户 12-02 两次更正）**：不要镜头扰动 / 反胃，要**上游低 san 时的玩家皮肤闪烁与手持物品闪烁，持续 8 秒**。实现方式：服务端只发时长（`MushroomHallucinationS2CPayload`），客户端 `MoodHallucinationMixin` 在 `SREPlayerMoodComponent.isLowerThanMid()` 的 HEAD 直接返回 true —— 反编译确认上游**只有** `PlayerEntityRendererMixin` 与 `HeldItemFeatureRendererMixin` 两处引用该方法（已全量扫描 jar 内所有 class），因此短路无其它副作用，HUD 与数值完全不受影响。`MushroomClientState` 按客户端 tick 递减，开局 `OnGameStartedClient` 复位。

**托盘下药与可见性**：`PlateTrayMushroomMixin` 用 `@Unique` 三字段（`kind` / `applier` / `expire`）挂在 `PlateTrayBlockEntity` 上并注入 `saveAdditional` / `loadAdditional`；**不复用上游 `poisoner` 字段**，因为那会被上游按真毒结算。下药挂点对准 `PlatterBlock.useWithoutItem` 里 `Player;setItemInHand` 的 INVOKE after（取食不走 `removeItem`）。下药食物的粒子可见性由 `PlateTrayMushroomClientMixin` 复刻上游下毒粒子的写法（`level.random.nextInt(0,20) < 17` 跳过），判据是**整个杀手阵营**而非只有养菇人。

**透视**：`SREClientHighlightMixin` 在 `SREClient.getCachedInstinctHighlight` HEAD 拦截本模组的蘑菇实体（上游白名单是硬编码 instanceof 链，绕不过去），返回菌红 `0xFFB24A4A`；`MushroomInstinct.shouldHighlightMushroom()` 要求直觉键已开启**且**本人是养菇人。阶段 0 不描边。

**刷新配置写回**：`FengLiangMod.applySpawnFix()` 与 `RoleRuntimeFix.SPECS` 同时加入 `mushroom_grower`（6000 / max 1），因此服务器配置界面改不动该概率。

**产物**：`fengliang.jar` = **852,153 字节 / `47fc47ed…`**，备份 `fengliang.jar.bak_20261202_0019`（810,106 / `5bc9c294…`）。

**未实机验证**：① 五个物品的图标是否分别显示为骨粉 / 棕蘑菇 / 红蘑菇 / 诡异菌 / 绯红菌；② 孢子种下后是否 15 秒一阶段、阶段 0 完全点不动；③ 左键是否只打最高那株、采完是否回到阶段 0 重长 45 秒；④ 附近有尸体时是否 ×2 加速、每阶段消耗一具并变骷髅、骷髅是否不再消耗；⑤ 见手青是否扣 25 san 且满 san 也闪皮肤/物品 8 秒；⑥ 孢子菇布置/抛出/3 格自动引爆是否正常，缓慢 10 秒 + 失明 5 秒是否生效；⑦ 未知蘑菇正负效果 30/70 分配；⑧ 毒蘑菇是否 40 秒致死、2 分钟未取食是否失活；⑨ 杀手阵营是否都能看见下药食物上的粒子；⑩ 养菇人开直觉键是否只见蘑菇的菌红描边；⑪ 角色书三页与商店五个条目的价格/分类是否正确；⑫ 概率是否真的落在 60% 且只占 1 个杀手位。

### 2026-12-02 00:23 养菇人修正：幻觉链路接线 + 孢子菇幻觉 5 秒 + 英文文案补齐

**① 幻觉链路原本是断的（本轮最重要）**。上一轮只写了 `MoodHallucinationMixin` 与 `MushroomClientState`，但存在两处致命缺口：

1. `client.MoodHallucinationMixin` 未加入 `fengliang.mixins.json` 的 `client` 数组 —— 类根本不加载。
2. `MushroomHallucinationS2CPayload` **没有客户端接收器**，`MushroomClientState.accept()` 与 `tick()` 从未被调用 —— 即使 mixin 生效，`isHallucinating()` 也恒为 false，见手青 / 孢子菇的皮肤闪烁一条都不会出现。

已补齐：`FengLiangClient.onInitializeClient` 注册 `ClientPlayNetworking` 接收器写入时长、`ClientTickEvents.END_CLIENT_TICK` 里 `MushroomClientState.tick()` 递减、`OnGameStartedClient` 注册 `MushroomClientState::reset` 开局复位。

**② 短路 `isLowerThanMid()` 的副作用核查（反编译 + 全量扫描）**：`SREPlayerMoodComponent.clientTick` 在字节码 offset 203 处调 `isLowerThanMid()`，为真才往 `psychosisItems` 填内容。把 `star_rail_express-4.3.0.jar` 全部 class 解压后扫常量池，**全库只有 `PlayerEntityRendererMixin` 与 `HeldItemFeatureRendererMixin` 两处引用该方法** —— 正是「皮肤闪烁」与「物品闪烁」的渲染侧，因此 HEAD 短路不会波及 HUD 心情条、san 数值或任何其它逻辑。

**③ 孢子菇幻觉独立为 5 秒**（用户 2026-12-02 选择「孢子菇改 5 秒」）：新增常量 `SPORE_BOMB_HALLUCINATION_TICKS = 20*5`，`SporeBombEntity.detonate()` 改用它；`HALLUCINATION_TICKS = 20*8` 保留给见手青。孢子菇完整效果现为：缓慢 10 秒 + 失明 5 秒 + 幻觉 5 秒。

**④ 英文文案补齐**：`en_us.json` 新增 `message.fengliang.mushroom.destroyed` = `Your planted mushroom was destroyed`（此前英文环境会直接显示原始键）。

**未改**：蘑菇成长 / 采摘 / 尸体加速 / 透视 / 商店 / 概率的一切口径；角色书「故事」页按用户 2026-12-02 选择保留 `（待补充）`。

**产物**：`fengliang.jar` = **852,181 字节 / `40d2906e…`**，备份 `fengliang.jar.bak_20261202_0023`（852,153 / `47fc47ed…`）。构建 `BUILD SUCCESSFUL`（36s）。已 `unzip -p` 校验 jar 内 `fengliang.mixins.json` 含 `client.MoodHallucinationMixin`、`en_us.json` 含新增键、`com/fengliang/mixin/client/MoodHallucinationMixin.class` 在包内。

**未实机验证（本轮新增）**：⑬ 吃下被见手青下药的食物后，是否出现上游那套「其他玩家皮肤变成怪物 + 手持物品被替换」的闪烁、持续约 8 秒后自动恢复；⑭ 孢子菇引爆后同一效果是否只持续约 5 秒；⑮ 幻觉期间 HUD 心情条与 san 数值是否**没有**被连带改动（预期不变）；⑯ 幻觉结束后 `psychosisItems` 是否被清空、闪烁是否完全消失（不会残留）；⑰ 英文环境下破坏蘑菇的提示是否为正常句子而非原始键。

### 2026-12-02 00:34 修复四种蘑菇贴图丢失 + 孢子可种在任意方块上

**① 贴图丢失的根因（已用原版客户端 jar 逐项核对）**：上一轮把模型写成 `"layer0": "minecraft:item/red_mushroom"` 这类路径，但原版 `textures/item/` 下**根本没有** `red_mushroom.png` / `brown_mushroom.png` / `crimson_fungus.png` / `warped_fungus.png` 这四个文件 —— 它们从 1.13 起就是方块物品，贴图在 `textures/block/` 下。逐个查原版 `models/item/xxx.json` 确认其 `layer0` 均指向 `minecraft:block/xxx`。而 `textures/item/bone_meal.png` 确实存在，所以只有孢子（骨粉）显示正常，与你观察到的现象完全一致。

**② 四张贴图按你的「依次」重新分配**（施工顺序为 见手青 → 孢子菇 → 未知 → 毒）：

| 物品 | 新贴图 | 上一轮（已作废） |
| --- | --- | --- |
| 见手青 `blue_bolete` | 红蘑菇 `block/red_mushroom` | 棕蘑菇 |
| 孢子菇 `spore_bomb` | 棕蘑菇 `block/brown_mushroom` | 红蘑菇 |
| 未知蘑菇 `unknown_mushroom` | 绯红菌 `block/crimson_fungus` | 诡异菌 |
| 毒蘑菇 `poison_mushroom` | 诡异菌 `block/warped_fungus` | 绯红菌 |

孢子仍为骨粉 `item/bone_meal`，保持不变。

**③ 孢子可种在任意方块上**（用户 2026-12-02 更正）：`MushroomSporeItem` 新增 `resolvePlantPos()`，落点按「点击面相邻格 → 该方块上方 → 沿点击方向外推 2 格」依次试探，只要有一格 `canBeReplaced()` 就种。不再限定地面材质（草/石/木/沙/玻璃/雪/水面均可），也不会因为点击面外侧恰好被占住就直接报「只能种在空地上」—— 现在只有连续三格全占才会提示。判断逻辑与原版放方块的 `canBeReplaced()` 完全一致，不引入新的方块白名单。

**未改**：蘑菇成长阶段、采摘节奏、尸体加速与消耗、透视、商店价格、概率、幻觉时长；仅资源 json 与 `MushroomSporeItem` 一个类。

**产物**：`fengliang.jar` = **852,500 字节 / `fa9b294d…`**，备份 `fengliang.jar.bak_20261202_0034`（852,181 / `40d2906e…`）。构建 `BUILD SUCCESSFUL`（33s）。已 `unzip -p` 逐条校验 jar 内五个 `models/item/*.json` 的 `layer0` 分别为 `block/red_mushroom`、`block/brown_mushroom`、`block/crimson_fungus`、`block/warped_fungus`、`item/bone_meal`。

**未实机验证（补充）**：⑱ 五个物品在背包/创造栏是否都显示为正常的 2D 图标（不再是紫黑格子）；⑲ 站在石头、木头、玻璃、雪、水边等非草方块上右键孢子，是否都能成功种下；⑳ 对着方块侧面/底面点，蘑菇是否落在紧邻的可放置格而不是卡进方块里；㉑ 连续三格都被占住时是否才出现「只能种在空地上」提示。

### 2026-12-02 00:46 孢子种植再放宽（不限原版方块）+ 养菇人透视改为「同秃鹫」

**① 种植判据从 `canBeReplaced()` 换成「该格无碰撞体积」**（用户 2026-12-02 00:39：「只要是实体物块就可以种植，不限于原版方块」）。`MushroomSporeItem.resolvePlantPos()` 的三段试探顺序不变（点击面相邻格 → 该方块上方 → 沿点击方向外推 2 格），但落点判定改为：

```java
level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()
```

`canBeReplaced()` 是原版「可替换方块」白名单，很多模组方块即便这一格没有碰撞也返回 false；改用碰撞体积后，空气、水、岩浆、雪层、高草、蛛网以及任何无碰撞的模组方块都能落点，只排除「这一格已被实心方块占住」。被点到的方块本身只要是实体物块即可（`useOn` 的固有语义），不再区分原版与模组。

**② 透视改为「同秃鹫」**（用户 2026-12-02 00:39：「看其他角色是灰色描边用小丑透视，尸体死亡在 1 分钟内高亮」，颜色经二次确认为纯灰 + 清洁工同款尸体双色）。反编译 `ModRoles` 确认秃鹫与 jester 的真实定义：

- 秃鹫：`new NormalRole(VULTURE_ID, Color(210,105,30), false, false, FAKE, MAX_VALUE, true)` + `setNeutralForKiller(true)` + `setCanSeeTeammateKillerRole(false)` + `setCanSeeBodyDeathReason(true)` + `setDefaultEnableNeededPlayerCount(8)` + `setDefaultMax(1)`；**没有** `setCanUseInstinctAndNightVision(true)`，且 `RoleInstinctRegister` 里无 `VULTURE_ID` 分支 → 秃鹫没有任何专属高亮。
- jester：额外有 `setCanUseInstinctAndNightVision(true)` 与 `setToggledOnInstinctType(InstinctType.OBSERVER_ROLE_COLOR)`；`OBSERVER_ROLE_COLOR` 的实际渲染色是 jester 自己的紫 `186,85,211`，**不是灰**，因此按用户二次确认取纯灰 `0xFF888888`。

新增 `client/MushroomGrowerInstinctColor`（照 `CleanerInstinctColor` 模板，走 `CommonInstinctEvents.ALIVE_COMMON_BEFORE_EVENT` + `SPECTATOR_COMMON_EVENT`）：

| 目标 | 颜色 |
| --- | --- |
| 其它活人 | 纯灰 `0xFF888888`（统一，不分阵营职业） |
| 尸体（死亡 < 1 分钟） | 白 `0xFFFFFFFF` |
| 尸体（≥ 1 分钟） | 淡灰 `0xFFC0C0C0` |
| 蘑菇 / 皮套 / 掉落物 / 自己 | 交还上游（无专属描边） |

死亡切旁观者后立刻 `pass()`，交还上游旁观者分支给活人描职业色（与清洁工同一口径）。

**③ 随之移除**：`client/MushroomInstinct.java`、`mixin/client/SREClientHighlightMixin.java` 两个文件删除，`fengliang.mixins.json` 去掉 `client.SREClientHighlightMixin` 注册，`MushroomConstants.INSTINCT_COLOR`（菌红 `0xFFB24A4A`）删除。**蘑菇的菌红专属透视与「只有养菇人看得见自己种的蘑菇」这一口径作废** —— 现在蘑菇对养菇人不可见（除非上游白名单本身包含它，而它是自定义实体，不在白名单）。

**未改**：`MushroomGrowerProvider` 的 `visibility.canUseInstinct().instinctNightVision()` 保留（不配这项直觉键按了没反应）；faction 字段按用户选择保持 `.notNeutral().neutralForKiller()`；生长、采摘、尸体加速、商店、概率、幻觉全部不动。

**产物**：`fengliang.jar` = **852,407 字节 / `a2bb883c…`**，备份 `fengliang.jar.bak_20261202_0046`（852,604 / `7af7fc4c…`）。构建 `BUILD SUCCESSFUL`（43s）。已校验 jar 内 `fengliang.mixins.json` 中 `SREClientHighlight` 出现次数为 0、`com/fengliang/client/MushroomGrowerInstinctColor.class` 在包内、`MushroomInstinct.class` 已不存在。

**未实机验证（本轮新增）**：㉒ 在模组方块（如机械动力、装饰类方块）旁右键孢子能否成功种下；㉓ 养菇人开直觉键后，其它玩家是否统一显示纯灰描边（不再是职业色/红绿）；㉔ 1 分钟内死亡的尸体是否为白色、超过 1 分钟是否变淡灰；㉕ 蘑菇本身是否**不再**有菌红描边（预期：看不见描边）；㉖ 非养菇人开透视是否完全不受影响；㉗ 养菇人死亡变旁观者后是否切换回普通玩家透视。

### 2026-12-02 12:02 养菇人：种植上限 / 孢子菇改地雷 / 托盘下药同护盾药剂 / 右下角计数 / 局末清理

用户当日连续三条要求合并落地：①孢子冒险模式也能种、每人各限 3 株、收获按新概率表；②见手青 / 毒蘑菇 / 未知蘑菇走「护盾药剂同款」托盘逻辑且空盘可下；③孢子菇改为实体棕蘑菇地雷；④右下角显示两行 `0/3`；⑤每局结束清理场上所有养菇人蘑菇。经两轮选项确认：孢子菇**取消投掷与原地布置、只保留种植**，种下即**棕蘑菇地雷**（靠近自动爆、**不造成任何伤害**、只给缓慢 10s + 失明 5s + 幻觉 5s），上限**按人分开各 3 株**。

**① 种植统一入口 `MushroomPlanting`**

- 落点逻辑从 `MushroomSporeItem` 抽到 `MushroomPlanting.resolvePlantPos(Level, BlockPos, Direction)`，判据仍是「该格无碰撞体积」（`getCollisionShape(...).isEmpty()`），不限原版/模组方块。
- **冒险模式**：新增 `UseBlockCallback`，只在 `player.getAbilities().mayBuild == false` 时接管，并返回 `CONSUME`。正常模式回调直接 `PASS`，仍走物品自己的 `useOn` —— 两条路互斥，不会种两株。为什么需要：反编译确认 `ServerPlayerGameMode.useItemOn` 里 `useWithoutItem` 只在主手且 `ItemInteractionResult == PASS_TO_DEFAULT_BLOCK_INTERACTION` 时被调用，物品 `useOn` 则在其后；冒险模式原版不允许改变方块，这次右键到不了物品层。
- 上限检查在服务端做：达到上限只提示 `message.fengliang.mushroom.spore_limit` / `.bomb_limit`，**不消耗物品**。

**② 计数 `MushroomPlantTracker` + HUD**

- 服务端权威：`Map<种植者UUID, Set<植下的实体UUID>>`，孢子 / 孢子菇两张表分开；`canPlant` 判未满，实体 `remove()` 时注销（采完消失、左键打掉、地雷自爆都会退回名额），开局与局末 `clearAll()`。
- 为什么不在客户端数实体：客户端只认识追踪范围内的实体，远处与别人种的会漏数。
- 新包 `network/MushroomPlantCountS2CPayload(int spores, int bombs)`，种植 / 变化时即时推一次，另由 `ServerTickEvents.END_SERVER_TICK` 每 20 tick 给在场养菇人兜底重发。
- `client/MushroomGrowerHud`：与 `RollerSkaterHud` 同一像素口径（行距 13px、右边缘 6px、最后一行底边 20px），两行 `蘑菇孢子 x/3` / `孢子菇 x/3`，满了转橙红 `0xFFD86A6A`；仅养菇人本人、非旁观者可见。

**③ 孢子菇改为「棕蘑菇地雷」实体**

- `SporeBombItem` 只剩 `useOn` → `MushroomPlanting.plant(..., spore=false)`；**删除** `use()`、`throwBomb()`、`SporeBombEntity.thrown()` 与 `flying` 重力飞行逻辑。
- `SporeBombEntity` 重写：`noPhysics`、不受重力、`isPickable() = false`；埋下后 `BOMB_ARM_TICKS = 20`（1 秒）才进入待触发，之后**除种植者本人以外**的玩家进入 3 格即爆；`detonate()` 只加缓慢 10s / 失明 5s / 幻觉 5s，**不调用任何伤害接口**。
- 渲染 `SporeBombRenderer` 改用 `Blocks.BROWN_MUSHROOM`（用户：「按照棕色蘑菇的实体来，手持与种下不一致也没关系」）。校验：产物里是 `class_2246.field_10251`，映射表确认 `field_10251 = BROWN_MUSHROOM`。

**④ 托盘下药改为护盾药剂同款（`PlatterBlockMushroomMixin` 新增 HEAD 注入）**

反编译 `PlatterBlock.useWithoutItem` 后发现护盾药剂（`TMMItems.DEFENSE_VIAL`）的真实实现**不在物品侧**：

```
if (hand == DEFENSE_VIAL && tray.getArmorer() == null)
    tray.setArmorer(player.getStringUUID()); item.shrink(1); playSound; return SUCCESS;
```

也就是说它按**主手物品**在方块侧判定，而且**完全不检查 `storedItems` 是否为空**（空盘也能倒）。因此：

- `PlatterBlockMushroomMixin` 新增 `useWithoutItem` HEAD 注入，手持 `LacingMushroomItem` 右键托盘即下药；空盘可下；`canLace()` 仍拦「已被下过 / 上游已下毒 / 已上护盾」；潜行右键改为提示 `cannot_store` 并消费（避免把不可食用的蘑菇塞进托盘卡住）。
- `LacingMushroomItem.useOn` 收缩为「点到的不是托盘时提示」，托盘路径永远走不到它。
- 取食结算仍是原来的 `setItemInHand` AFTER 注入，不变。

**⑤ 收获概率表**（`MushroomItems.randomMushroom`）

`random.nextInt(100)` 分段：`< 35` 见手青、`< 40` 毒蘑菇、`< 70` 未知蘑菇、其余孢子菇 —— 即 **35% / 5% / 30% / 30%**。右键采摘与阶段 2 被杀手阵营左键打掉共用这一张表。孢子本身不产出。

**⑥ 每局结束清理**

`FengLiangMod` 注册 `OnGameEnd.EVENT`：遍历 `level.getAllEntities()`，**只** `discard()` `GrowingMushroomEntity` 与 `SporeBombEntity`（先收集再删，避免 `ConcurrentModificationException`），随后 `MushroomPlantTracker.clearAll()`。原版蘑菇方块、掉落物、尸体、皮套一律不动。`OnGameStarted` 另做一次 `clearAll()`。

**顺带更新的文案**：`zh_cn` / `en_us` 的角色简介与详细介绍（孢子菇改为地雷、种植上限、概率表、下药方式），新增 5 个键（两个上限提示、`cannot_store`、两条 HUD）。旧的 `message.fengliang.mushroom.tray_empty` 已不再使用（保留未删）。

**产物**：`gradle build` → `BUILD SUCCESSFUL`。`fengliang.jar` = **862,059 字节 / `f936a118…`**，备份 `fengliang.jar.bak_20261202_1201`（852,407 / `a2bb883c…`）。已校验 jar 内含 `MushroomPlanting` / `MushroomPlantTracker($Category)` / `network/MushroomPlantCountS2CPayload` / `client/MushroomGrowerHud`，`MushroomItems.randomMushroom` 字节码为 `35 / 40 / 70` 三段。

**未实机验证（本轮新增）**：㉘ 冒险模式下右键方块能否种下孢子与孢子菇（生存/创造走原链路应无变化）；㉙ 种满 3 株后再右键是否只弹提示且**不消耗**物品；㉚ 采完 / 打掉 / 地雷自爆后 HUD 计数是否立刻减 1；㉛ 右下角两行位置是否与旱冰运动员 HUD 同高、是否被其它 HUD 遮挡；㉜ 孢子菇是否渲染成棕蘑菇、埋下 1 秒后别人靠近是否才爆、种植者自己站在上面是否不触发；㉝ 地雷爆炸是否真的**不掉血**、只有缓慢/失明/幻觉；㉞ 空托盘能否直接下药、已下过药的托盘是否提示「已经被下过东西了」；㉟ 手持蘑菇潜行右键托盘是否被拦下；㊱ 一局结束后场上两种蘑菇是否全部消失、而原版蘑菇方块与掉落物是否**没有**被误删；㊲ 收获 200 次左右的分布是否接近 35/5/30/30。

### 2026-12-02 12:34 养菇人：尸体加速检测改为每 20 tick 一次

用户 12:32：「不用每 tick 检查改为每 20 tick 检查一次即可」。上一轮 `GrowingMushroomEntity.tick()` 是每 tick 调 `nearbyFreshCorpse()`（`getEntitiesOfClass`），3 株 × 20 tps = 60 次/秒 AABB 查询。

- 新增 `MushroomConstants.CORPSE_CHECK_INTERVAL = 20`。
- `tick()` 改为计数器驱动：`++corpseCheckTick >= 20` 时归零并 `refreshCorpseBoost()`；中间 tick 直接复用上一次结论 `corpseBoost`，仍然**逐 tick ×2**，只是判定粒度变成 1 秒。
- 计数器初值与 `readAdditionalSaveData` 后都设为 `19`，保证**种下/重载后的第一 tick 就检测一次**，不吃掉 1 秒。
- 采摘回到阶段 0 时同样把计数器重置为 `19`，重新长出立刻重测。
- 阶段推进并消耗尸体后**立刻重测一次**，避免把刚变骷髅的那具继续算进下一阶段。
- 旧方法 `growthStep()` 删除（不再有第二个调用点）。

**产物**：`gradle build` → `BUILD SUCCESSFUL`（24s）。`fengliang.jar` = **862,208 字节 / `cea329ae…`**，备份 `fengliang.jar.bak_20261202_1234`（862,059 / `f936a118…`）。已校验产物：`CORPSE_CHECK_INTERVAL = 20`、`tick` 内 `bipush 20` 比较、`refreshCorpseBoost` 两处调用、`growthStep` 已不存在。

**未实机验证（本轮新增）**：㊳ 尸体旁种下后是否约 7.5 秒进下一阶段（而不是 15 秒）、总成熟约 22.5 秒；㊴ 尸体在 20 tick 窗口中途出现/移走时，加速是否最多延迟 1 秒生效/失效（可接受）。


### 2026-12-02 13:24 修女整体重做：祷告改为「持续到完成任务」+ 心情保护 + 任务金币转移

用户 2026-12-02 给出完整重做稿，经 12 项细则确认后落地。**核心变化：祷告不再有时长，改为「直到修女完成下一个任务」；砍掉金币平分；新增心情拦截与任务金币转移。**

**① 技能流程**

- 按技能键 → 选目标（保留原有全部限制：活着、冒险模式、4 格内、有视线、非自己）→ 登记祷告。
- 目标收到**一次**聊天提示「%s 正在为你祷告，你的心情暂时不会再下降」；修女右下角常驻「祷告中：XXX」。
- 祷告持续到三条终止路径之一：
  1. **修女完成下一个任务** → 终止，本次任务金币不给修女，改给目标 50；
  2. **修女死亡** → 终止，目标收到「你感觉心中空落落的」，击杀者 100 + 50 = 150；
  3. **修女失角色 / 断线 / 目标死亡或断线** → 静默终止，不给钱不提示。
- **CD 30 秒从祷告结束起算**。实现方式：`RoleSkill` 的 `cooldownSeconds` 设 0（装备层冷却从「施放」算，不符合要求），改由 `endPrayer()` 手写 600 tick。开局仍保留 30 秒独立冷却（`INITIAL_COOLDOWN_TICKS`）。
- **不可主动终止**：祷告中再按技能键，`castPrayer` 在 `NunPrayerManager.isPrayingNun()` 处直接 `return false`，不提示、不写 CD。

**② 心情的两条路径（关键上游事实）**

反编译确认上游心情自然衰减是**直接写字段**：

```
mood -= playerTaskComponent.tasks.size() * GameConstants.MOOD_DRAIN
        * ModEffects.getMoodDrainMultiplier(player)
```

它**不经过** `addMood` / `setMood`。所以只拦其中一个是不够的，必须两处都做：

| 路径 | 挂点 | 目标（被祷告者） | 修女（祷告中） |
| --- | --- | --- | --- |
| 自然衰减 | `ModEffects.getMoodDrainMultiplier`（`MoodDrainMixin` 的 `@WrapMethod`） | 返回 `0.0F`，完全不掉 | `base × 2`，原值 0 仍为 0 |
| 显式扣心情 | `SREPlayerMoodComponent.addMood` 的 `@ModifyVariable` | 负向 delta 归零 | 负向 delta `× 2` |
| 显式设心情 | `SREPlayerMoodComponent.setMood` 的 `@ModifyVariable` | 不允许低于当前值 | 不变 |
| 持续恢复 | `NunProvider.tickNun`（每 5 tick） | `addMood(0.001 × 5)` = 每秒 +2% | — |

非 `REAL` 心情的角色（FAKE）本身恒为 `mood = 1.0`，上述逻辑对其无副作用。

**③ 任务金币转移**

`RoleMethodDispatcher.callOnFinishQuest(Player, String, int, boolean)` 里的平民分支会 `addToBalance(civilianTaskReward + 连击奖励)`。用 `@Redirect` 替换该调用（`ordinal = 0`，杀手分支在 `ordinal = 1`，修女走不到）：

- 修女正在祷告 → `NunProvider.onNunTaskFinished()` 结束祷告、目标 +50、修女 +0；
- 其它情况 → 原样 `addToBalance(amount)`。

**为什么用 Redirect 而不是 HEAD cancel**：cancel 会连带跳过 `ProgressionDataManager.onRoundQuestFinished`（任务进度登记）以及同方法内的其它逻辑；Redirect 只换掉「这笔钱给谁」，其余照常。酗酒词条的两个 `@Inject` 保留在同一类里，互不影响。

> **⚠ 该口径已于 2026-12-02 14:05 作废**：`@Redirect` 与 xiaoyu 的 `TraitorTaskRewardMixin` 抢同一个 invoke 导致客户端崩溃，已改为 HEAD cancel + 手工补回上游三步，详见文末 14:05 条目。

**④ 删除的金币平分**

用户明确「彻底取消平分」。已删除：

- `mixin/SREPlayerShopComponentMixin.java`（拦 `addToBalance` 做 50% 平分）
- `mixin/SREMurderGameModeMixin.java`（给被动工资打「自然收入」标记）
- `NunPrayerManager` 的 `split` / `beginNaturalIncome` / `endNaturalIncome` / `isNaturalIncome` / `NATURAL_INCOME`
- `NunProvider` 的 `endState`（固定 60 秒）与 `floorState`（心情地板）
- 语言键 `message.fengliang.nun.share_give` / `.share_receive` / `.pray_active`

**⑤ HUD 与网络**

- 新包 `network/NunPrayerTargetS2CPayload(String targetName)`（`fengliang:nun_prayer_target`）。
- 服务端在施放 / 结束 / 死亡时推一次，空串表示无祷告。
- `client/NunClientState` 存目标名，`client/NunHud` 右下角画一行「祷告中：XXX」（与 `RollerSkaterHud` / `MushroomGrowerHud` 同像素口径：右 6px、底 20px、阴影）。
- 开局 `OnGameStartedClient` 复位。

**⑥ 文案**

`role.fengliang.nun.simple/.description/.objectives`、`book.fengliang.nun.body` 按新技能组全部重写（中英双语）；新增 `target_hint` / `heart_empty` / `task_gift` / `pray_finished` / `pray_ended` / `hud.fengliang.nun.praying` 六个键。

**产物**：`gradle build` → `BUILD SUCCESSFUL`（12s）。`fengliang.jar` = **864,935 字节 / `fbb90c2f…`**，备份 `fengliang.jar.bak_20261202_1324`（862,208 / `cea329ae…`）。已校验：jar 内 `mixins` 列表含 `SREPlayerMoodComponentMixin` 且不含两个旧平分 mixin；`NunProvider` 常量为 `COOLDOWN=600 / REGEN=0.001 / SAN_DRAIN=2.0 / GIFT=50 / KILL=100+50`；`RoleMethodDispatcherMixin` 含 `onNunTaskFinished` 调用；`MoodDrainMixin` 含 `isProtected` / `isPrayingNun` 分支；六个新语言键齐全、旧平分键 0 残留。

**未实机验证（本轮新增）**：㊵ 施放后目标是否只收到一次提示、修女右下角是否出现「祷告中：XXX」；㊶ 被祷告者被杀手攻击/事件扣心情时是否真的不掉（含自然衰减与显式扣两种来源）；㊷ 被祷告者心情是否以每秒约 2% 回升；㊸ 修女祷告期间自身 san 是否明显掉得更快（约 2 倍）；㊹ 修女完成下一个任务时是否拿不到任务金币、目标是否 +50、祷告是否立刻结束、CD 是否这时才开始走 30 秒；㊺ 祷告中再按技能键是否**完全无反应**（无提示、不重置 CD，若出现失败音效需再补一层拦截）；㊻ 修女祷告中被击杀时目标是否收到「你感觉心中空落落的」、击杀者是否拿到 150；㊼ 非祷告状态被杀是否仍是 100；㊽ 修女断线 / 失角色 / 目标死亡或断线时祷告是否立刻终止且 HUD 清空；㊾ 花环是否仍开局发放、死亡掉落；㊿ 任务进度登记（击杀/任务统计）是否**没有**因金币转移而丢失。

### 2026-12-02 13:52 养菇人：非杀手阵营破坏零返还 / 冒险模式左右键=破坏；旱冰运动员心情图标改回平民三图

> **⚠ 本条的「冒险模式左右键都算破坏」与下表已被 2026-12-02 14:26 部分推翻**：对局中所有人本来就是冒险模式，按本条实现会让右键永远拿不到蘑菇。详见 14:26 条目。

用户 13:38–13:44 连续三条更正，经 6 项选项确认后落地。

**① 蘑菇破坏规则（`GrowingMushroomEntity`）**

用户口径：「破坏是指只有在冒险模式下的玩家左键或右键蘑菇」「2 阶段可以被非杀手阵营破坏、破坏后什么都不返还，3 阶段被非杀手阵营破坏后也什么都不返还」。

| 操作者 | 右键 | 左键 |
| --- | --- | --- |
| **冒险模式**（`!abilities.mayBuild`） | 破坏：蘑菇消失、**零返还**、通知种植者 | 同左 |
| 生存 + 杀手阵营（含养菇人本人） | 采摘：得一只随机蘑菇，`picks-1` | 成熟时得一只随机蘑菇；未成熟直接破坏、零返还 |
| 生存 + 非杀手阵营 | **白采掉**：`picks-1`、回到阶段 0，**什么都不给** | 破坏：零返还、通知种植者 |

实现要点：

- 新增 `breakDown(Player)` 统一收尾（粒子 + `FUNGUS_BREAK` 音效 + 通知种植者 + `discard()`），左键与冒险模式右键共用；破坏者就是种植者本人时不重复弹提示。
- 新增 `consumePick()`：原来 `interact` 里「扣次数 / 回阶段 0 / 重测尸体」那段抽出来，采摘与「非杀手白采掉」共用。
- **移除了旧的两处限制**：原来只有「成熟 + 杀手阵营」才给蘑菇，非杀手只 `notifyPlanter()`；现在**任何阶段都可被非杀手破坏**（`stage > 0` 即可），且零返还。
- 阶段 0 仍然 `isPickable()/isAttackable() = false`，彻底不可交互。
- 多株叠放时左键仍只打「成熟度最高」那株（用户 12-02 已定，本轮保留）。

**② 旱冰运动员心情图标（`mixin/client/HudMoodTintMixin`）**

用户口径：「不是恒定，而是显示，该图标会随着 san 降低有变化，套用平民图像即可，实在不行套用冰淇莉的图像」「只在 <20% 时显红脸」。

反编译 `HudMoodRenderer.renderCivilian` 后确认上游的 sprite 优先级是：

```
默认 MOOD_HAPPY
→ isVigilanteTeam()        ? MOOD_VIG   （警长蓝）
→ isNeutrals() && !isNeutralForKiller ? MOOD_NEU（中立黄）
→ moodRender < 0.2         ? MOOD_DEPRESSIVE
→ moodRender < 0.55        ? MOOD_MID
```

也就是说只要 `isVigilanteTeam` / `isNeutrals` 被 overlay 或注册期默认值带成真，图标就永远是警长蓝 / 中立黄，显示不出平民绿。两处修改：

- `fengliang$ensureMoodType` 新增旱冰运动员分支：`moodType != REAL` 就强制 `REAL`（防止被 overlay 重置成 `FAKE` / `NONE` 后走 `renderKiller`）。
- 新增 `@Redirect` 拦 `renderCivilian` 里唯一那次 `blitSprite`，对旱冰运动员**按心情值重算** sprite：`< 0.2 → MOOD_DEPRESSIVE`、`< 0.55 → MOOD_MID`、其余 `MOOD_HAPPY`。绕开 VIG / NEU 两个分支，效果与冰淇莉（纯平民）一致；**只改图标 sprite，不碰心情条颜色与数值**。

**产物**：`gradle build` → `BUILD SUCCESSFUL`（14s）。`fengliang.jar` = **865,733 字节 / `bbd642c4…`**，备份 `fengliang.jar.bak_20261202_1351`（864,935 / `fbb90c2f…`）。已校验产物字节码：`interact`/`hurt` 均有 `method_31549`（`getAbilities`）分支与 `MushroomConstants.isKillerTeam` 判定，`consumePick` / `breakDown` 均在包内；`HudMoodTintMixin` 含三个 `MOOD_*` 常量与两个阈值。

**未实机验证（本轮新增）**：51. 生存模式非杀手阵营左键 2 阶段蘑菇能否打掉、是否**没有任何物品返还**、养菇人是否收到破坏提示；52. 非杀手阵营右键成熟蘑菇是否「白采掉」（蘑菇回阶段 0、背包里没多东西）；53. 冒险模式左键与右键是否都直接让蘑菇消失、零返还；54. 杀手阵营右键是否仍正常拿到随机蘑菇；55. 养菇人本人打自己成熟蘑菇是否照样得蘑菇；56. 旱冰运动员心情高时图标是否为平民绿脸、掉到 55% 以下转黄、低于 20% 转红；57. 旱冰运动员图标与冰淇莉逐像素是否一致；58. 心情条颜色与长度是否**没有**被图标改动连带影响。

### 2026-12-02 14:05 修复启动崩溃：修女 `@Redirect` 与 xiaoyu 抢同一 invoke

用户 13:58 贴出启动崩溃日志，要求修复；14:02 追加「改为更稳定的办法」，选定 HEAD cancel 方案。

**崩溃现象**：进世界时 `Mixin transformation of io.wifi.starrailexpress.api.RoleMethodDispatcher failed` →

```
@Redirect conflict. Skipping xiaoyu.mixins.json:TraitorTaskRewardMixin
  @Redirect::xiaoyu$traitorTaskIncome(SREPlayerShopComponent, int, Player, String, int, boolean)
  with priority 1000, already redirected by
  fengliang.mixins.json:RoleMethodDispatcherMixin
  @Redirect::fengliang$nunTaskGift(SREPlayerShopComponent, int) with priority 1000
Caused by: InjectionError: Critical injection failure ... (0/1) succeeded. Scanned 0 target(s).
```

**根因**：反编译 `RoleMethodDispatcher.callOnFinishQuest(Player,String,int,boolean)` 只有**一处** `addToBalance(I)V`（偏移 86，平民/中立分支）。我们 13:24 用 `@Redirect ordinal=0` 占了它，xiaoyu 的 `TraitorTaskRewardMixin` 也重定向同一个 invoke。查 `RedirectInjector` 字节码确认冲突判定是「节点上的 `redirector` 装饰带比 priority，`>=` 即跳过后来者」——两边都是默认 1000，我们先应用、对方被跳过；对方的注入是 critical，被跳过即 `InjectionError` → 类转换失败 → 客户端崩。**结论：只要还占这个 invoke，无论谁赢，输的一方都会崩**，所以问题不在优先级，而在注入点选错。

**修法（`mixin/RoleMethodDispatcherMixin`）**：`@Redirect` 整块删除，改为 `@Inject(at = HEAD, cancellable = true)`：

1. 仅当 `NunPrayerManager.isPrayingNun(player)` 为真时接管，其余情况完全不干预上游。
2. 按上游顺序手工补回被 cancel 掉的两件事：`ProgressionDataManager.onRoundQuestFinished(player, quest)`（任务进度登记）、`SRERole.onFinishQuest(player, quest)`（角色钩子，经 `SREGameWorldComponent.KEY.get(level()).getRole(player)` 取）。
3. `NunProvider.onNunTaskFinished(player)` 夹在两者之间执行（结束祷告 + 冷却 + 给目标 50 + 双端提示）。
4. 发钱语句天然被跳过 = 「本次任务不得到金币」。
5. 酗酒词条补一次 `AlcoholismModifier.onDrinkTaskEnd`（cancel 会让原 RETURN 注入失效；该方法内部是 `remove` 语义，重复调用安全）。同时把「是否存在未结束的饮酒任务」的边界也覆盖了。

**未采用的方案**：`@ModifyArg` 把金额改 0（仍绑定该 invoke，依赖模组应用顺序，顺序翻转会复发同类崩溃）。

**副作用排查**：`@Inject` 不写入 `redirector` 装饰带，此后任何模组重定向该 invoke 都不再与 `noellesroles` 冲突；酗酒词条的 HEAD / RETURN 两个 `@Inject` 不受影响。

**产物**：`gradle build` → `BUILD SUCCESSFUL`（16s）。`fengliang.jar` = **866,024 字节 / `772cf3a3…`**，备份 `测试包备份/fengliang.jar.bak_20261202_1403`。已反编译校验：`RoleMethodDispatcherMixin` 常量池内已无 `Redirect`，只剩三个 `@Inject`（HEAD / RETURN / HEAD+cancellable）；取消分支含 `isPrayingNun` → `onRoundQuestFinished` → `onNunTaskFinished` → `onFinishQuest` → `CallbackInfo.cancel()`。

**未实机验证（本轮新增）**：59. 装 xiaoyu 后能否正常进世界不再崩、日志里 `@Redirect conflict` 是否消失；60. 祷告中的修女完成任务时是否仍「不拿金币 + 目标 +50 + 祷告立即结束 + CD 从此刻起算」，且任务进度统计（击杀/任务数）**没有**丢失、角色 `onFinishQuest` 相关效果（如角色专属任务回调）照常触发。

### 2026-12-02 14:26 养菇人：右键采集优先（冒险模式修正）+ 蘑菇透视终于落地

用户 14:12 两条："蘑菇孢子长成 3 阶段，杀手阵营右键可以按照之前给的概率表获得蘑菇"、"养菇人的蘑菇透视始终未落地"；追问实机现象后回答"蘑菇直接消失，后续第二个和第三个也不长了"；经两轮选项确认（右键优先级选 B、左键维持 A、透视选 A 跟直觉键）后落地。

**① 右键永远拿不到蘑菇的根因（已用字节码证实）**

`GameUtils.initializeGame(ServerLevel)` 开局对所有活着的玩家执行 `setGameMode(ADVENTURE)`（`class_1934.field_9216`，已用 `mappings.tiny` 核对字段名）。**对局里 `player.getAbilities().mayBuild` 恒为 `false`**。而旧 `interact` 的顺序是：

```
stage<=0 → PASS
!mayBuild → breakDown()      ← 对局里永远命中这里，整株 discard，零返还
!isRipe() || picks<=0 → PASS
非杀手 → 白采掉
杀手 → 按概率表给蘑菇
```

于是"右键成熟蘑菇"直接走 `breakDown()`：整株消失、`picks` 剩下两次随着实体一起没掉 —— 与用户描述的"蘑菇直接消失，第二个第三个也不长了"完全一致。左键 `hurt` 把 `!mayBuild` 排在给蘑菇之前，同样永远拿不到。

**② 新的右键顺序（用户选 B：只给杀手开采集例外）**

| 情形（右键） | 结果 |
| --- | --- |
| 成熟 + 杀手阵营（含养菇人本人），**冒险或生存** | **采摘**：按 35/5/30/30 概率给 1 只，`picks-1`，回阶段 0 重生 |
| 其余冒险模式（非杀手点成熟、任何人点未成熟） | 破坏：整株消失、零返还、通知种植者 |
| 生存 + 非杀手点成熟 | 白采掉：`picks-1`、回阶段 0、什么都不给 |
| 未成熟 + 生存 | 无反应（PASS） |

左键 `hurt` **未改**（用户选 A）：冒险模式一律零返还破坏。

**③ 蘑菇透视落地（用户选 A：跟直觉透视键）**

上一版（00:46）把专属描边整条删掉，理由是"改走 `CommonInstinctEvents`，只染活人与尸体"。本轮查明**那套机制对自定义实体根本不可能生效**，两个原因叠加：

1. `SREClient.getCachedInstinctHighlight(Entity)` 是**硬编码 instanceof 白名单**（`Player / PlayerBodyEntity / NoteEntity / PuppeteerBodyEntity / FirecrackerEntity / 某 Display 类`…），我们的实体不在内 → 直接返回 `OptionalInt.empty()`；
2. 更关键：描边真正的闸门在 `LevelRenderer.renderLevel`：
   `if (shouldShowEntityOutlines() && minecraft.shouldEntityAppearGlowing(entity)) { outlineBuffer.setColor(entity.getTeamColor()…) }`，
   而 `Minecraft.shouldEntityAppearGlowing` 第一句就是 `entity.isCurrentlyGlowing()`。**不发光的实体根本进不了这个分支，颜色算得再对也不画。** 上一版只改颜色、不管发光，所以从来没有一条线。

改成自包含实现，完全不碰上游白名单：

- `GrowingMushroomEntity` 覆写 `isCurrentlyGlowing()` 与 `getTeamColor()`（两者都是 public 非 final），客户端且满足条件时分别返回 `true` 与菌红 `0xFFB24A4A`；
- 条件在 `client/MushroomGrowerInstinctColor.shouldOutline(...)`：阶段 > 0、`plantedBy` 是本机玩家、`SREClient.isInstinctEnabled()` 为真、本人是养菇人。顺序按"最便宜的归属比对放最前"排，因为这个方法每帧会被两条覆写各调一次；
- 上游 `WorldRendererMixin` 对 `entity.getTeamColor()` 做的是 `getCachedInstinctHighlight(entity).orElse(原值)`，我们实体缓存为空 → **正好回落到自己覆写的颜色**，两条通路自然衔接；
- `plantedBy` 原来是纯字段（只存在于服务端），改为同步数据 `DATA_PLANTED_BY`（`EntityDataSerializers.OPTIONAL_UUID`），`getPlantedBy()` 两端都能读；`setPlantedBy(Player)` / `readAdditionalSaveData` / `remove(RemovalReason)` 全部改读写实体数据。

**产物**：`gradle build` → `BUILD SUCCESSFUL`（18s）。`fengliang.jar` = **866,983 字节 / `e6718302…`**，备份 `测试包备份/fengliang.jar.bak_20261202_1425`（866,024 / `772cf3a3…`）。已校验产物字节码：`method_5688`（`interact`）里 `isKillerTeam`（偏移 40）**早于** `method_31549`（`getAbilities`，偏移 100）；`method_5851`（`isCurrentlyGlowing`）与 `method_22861`（`getTeamColor`）均调用 `MushroomGrowerInstinctColor.shouldOutline`，后者常量 `-5092790` = `0xFFB24A4A`；`DATA_PLANTED_BY` 类型为 `class_2940<Optional<UUID>>`。

**未实机验证（本轮新增）**：61. 对局中（冒险模式）杀手阵营右键成熟蘑菇是否拿到随机蘑菇、蘑菇是否回阶段 0 并在 45 秒后重新长出、共能采 3 次；62. 非杀手右键成熟蘑菇是否仍整株消失零返还、养菇人是否收到破坏提示；63. 右键未成熟蘑菇是否无反应（不再整株消失）；64. 左键行为是否与之前一致（冒险模式零返还破坏）；65. 养菇人开直觉透视键后自己种的蘑菇是否有菌红描边、阶段 0 时没有、关掉透视键后消失；66. 别人的蘑菇 / 非养菇人是否完全看不到描边；67. 蘑菇描边是否不遮挡正常模型（`getTeamColor` 只影响描边缓冲）。

### 2026-12-02 14:36 养菇人：毒蘑菇价格 100 → 250

用户 14:35「养菇人的毒蘑菇价格上调至 250」。经选项确认选 A（常量 + 全部文案一起改），避免出现「介绍写 100、实际扣 250」。

| 位置 | 改动 |
| --- | --- |
| `MushroomConstants.PRICE_POISON` | `100` → **`250`**（商店扣费的唯一真来源） |
| `MushroomGrowerProvider.shopEntries` 注释 | 毒蘑菇 100 → 250 |
| `zh_cn` `role.fengliang.mushroom_grower.description` | 【商店】…毒蘑菇 **250** |
| `en_us` 同键 | [Shop] … Poison Mushroom **250** |

其余四项价格未动：孢子 100、见手青 25、孢子菇 50、未知蘑菇 50。语言文件用原始字节替换（保留 CRLF 与 2 空格缩进），改后 JSON 校验通过（zh_cn 188 键 / en_us 164 键，行尾全为 CRLF）。

**产物**：`gradle build` → `BUILD SUCCESSFUL`（18s）。`fengliang.jar` = **866,997 字节 / `0634e285…`**，备份 `测试包备份/fengliang.jar.bak_20261202_1436`（866,983 / `e6718302…`）。已校验产物字节码 `PRICE_POISON` 的 `ConstantValue: int 250`，jar 内两份语言文件均为 250。

**未实机验证（本轮新增）**：68. 养菇人商店里毒蘑菇是否显示 250 金币、扣费是否真是 250；69. 角色介绍/书页【商店】一行是否显示毒蘑菇 250；70. 其余四项价格与之前一致。

### 2026-12-02 21:14 修 P0：12 个角色全被写成 isNeutrals=true（阵营池错位连锁）

用户 21:03 反馈「表演者 / 更好的 Dream 被当成中立抽走、平民占中立位、King 多补警」，并指出 `RoleRuntimeFix#apply()` 里 `setNeutrals(false)` 紧接着被 `setNeutralForKiller(false)` 翻回来。核查证实，这是**一个字段引发的 10 处连锁**。

**根因（用交付 jar 的字节码证实）**

`io.wifi.starrailexpress.api.SRERole`：

```java
public SRERole setNeutralForKiller(boolean v) {
    this.isNeutralForKiller = v;
    this.isNeutrals = true;      // ← 与入参无关，无条件置真
    return this;
}
public SRERole setNeutrals(boolean v) { this.isNeutrals = v; ... }   // 这才是唯一能写 false 的入口
```

旧 `apply()` 的调用次序是 `setNeutrals(...)`（偏移 76）→ `setNeutralForKiller(...)`（偏移 83），**后一句把前一句清掉的标记又置回 true**，因此 12 个角色全部带 `isNeutrals=true`。上游自己是对的：`habitrain_core` 的 `RoleBaselineStore` 与 `RoleRuntimeOverlayApplier` 都是「先 `setNeutralForKiller`、最后 `setNeutrals`」。

**连锁后果（每条都对着上游谓词核过）**

| 症状 | 上游依据 |
| --- | --- |
| 表演者 / 更好的 Dream 不进杀手池、被中立池抽走（场上凭空多一个能拿刀的人） | 杀手池谓词 `lambda$getAllRoles$6` 要求 `!isNeutrals()` |
| 6 个平民（修女/冰淇莉/棉花管理员/搬运工/胆小鬼/旱冰运动员）不进平民池、被中立池抽走（真中立 0 个） | 平民池谓词 `lambda$getAllRoles$9` 要求 `!isNeutrals()` |
| 平民领到**中立任务卡** | `SREPlayerProgressionComponent$FactionCardType.of`：先判 `isNeutrals → NEUTRAL` |
| 杀手完成任务按**平民收益**结算，杀手收益分支永不触发 | `RoleMethodDispatcher.callOnFinishQuest`：平民分支条件 `isInnocent \|\| isNeutrals`；杀手分支要求 `isKiller() && !isNeutrals` |
| 杀手互杀**不算违规** | `TeamKillViolationHandler`：任一方 `isNeutrals()` 直接 return |
| 杀手在 HUD/队伍显示被算成中立 | `PlayerRoleWeightManager.getRoleType`：`isInnocent` 之后立刻判 `isNeutrals → 2` |
| 平民心情图标变**中立黄**（旱冰运动员 13:52 的 Redirect 其实是在治症状） | `HudMoodRenderer.renderCivilian`：`isNeutrals && !isNeutralForKiller → MOOD_NEU` |
| 存活统计 killer 桶 = 0（`hasKiller()` 假，`hasKillerTeam()` 仅在有清洁工/养菇人时为真） | `SREGameWorldComponent.getAlivePlayerRoleTeamInfo` 把 `isNeutrals` 计入中立桶 |

**修法（用户 21:07 选项 A）**

`RoleRuntimeFix.apply()` 改为 `.setNeutralForKiller(spec.neutralForKiller())` → `.setNeutrals(spec.neutrals() || spec.neutralForKiller())`，`setNeutrals` 放最后。清洁工 / 养菇人保持 `isNeutrals=true`（与上游嬉命人 `embalmer`、爱慕者 `admirer` 一致）。

**同轮：King 补警统计口径（用户 21:10 选定按杀手阵营数）**

`SREMurderGameModeKingSlotMixin` 的 `role.canUseKiller()` → `role.isKiller()`。`isKiller()` = `!isInnocent && !isNeutrals && !isNeutralForKiller && canUseKiller`，正好等于杀手池谓词，补警依据与「实际抽进杀手池的人数」永久一致；将来出现「中立但能拿刀」的角色也不会再多补一个警长。

**口径澄清（用户 21:10）**：`King + 3 警`（总警长 = 杀手技能者 + 1）本身是**正确行为**，13:52 那条把它当 bug 是我判断错了；真正的问题只是「数杀手」的谓词与杀手池不一致。修好顺序后表演者是真杀手，`isKiller()` 同样数出 3，King + 3 警照旧。

**产物**：`gradle build` → `BUILD SUCCESSFUL`（16s）。`fengliang.jar` = **867,033 字节 / `4d3a8464…`**，备份 `测试包备份/fengliang.jar.bak_20261202_2114`（866,997 / `0634e285…`）。已校验产物字节码：`apply()` 里 `setNeutralForKiller`(76) **早于** `setNeutrals`(98)；King mixin 的计数分支调 `isKiller`(89)，仅「挑平民槽位换警长」那段仍用 `canUseKiller`(180)（有意保留，避免把能拿刀的角色换成警长）。

**已知未改动**：4 个文件里「清洁工 `isNeutrals=false`」的注释仍是错的（上游 setter 下不可能成立）；实际图标是 `MOOD_JESTER` 小丑图，与嬉命人/爱慕者一致。用户本轮选 A（只改顺序 + 补警口径），故注释未动。

**未实机验证（本轮新增）**：71. 一局里表演者 / 更好的 Dream 是否**只**作为杀手出现在杀手池、不再占中立位；72. 平民角色是否回到平民池、不再占中立位，真中立数量恢复；73. 平民任务卡是否变回平民卡、杀手任务金币是否按杀手收益结算；74. 杀手互杀是否恢复违规提示/惩罚；75. 有 King 且杀手 3 人时是否仍为 King + 3 警；76. 平民左上角心情图标是否变回绿脸（含旱冰运动员）；77. 清洁工 / 养菇人图标是否仍为小丑图、浅粉心情条。

**补记（2026-12-02 21:16）**：用户再次确认「按 isKiller()（只算杀手阵营）来数」。据此两种局面的期望值固定为：

| 局面 | 计入的 killers | 补警目标 `killers + 1` | 最终警长 |
| --- | --- | --- | --- |
| 2 真杀手 + 1 个「中立但能拿刀」 | **2**（那个中立不算） | 3 | King + 2（总 3） |
| 3 真杀手 | 3 | 4 | King + 3（总 4） |

`canUseKiller()` 仅保留在「从尾部挑平民槽位换成警长」那一步（有意：能拿刀的人不能被换成警长），不参与计数。

### 2026-12-02 23:58 逐条处置审查清单：文案/注释纠偏 + 眩晕掉速 + King 缓慢精确清理

用户对 15 条问题表逐条给了处置，本轮只动其中 4 处（其余为解释或明确不改）。

**① King 简表文案错了两个地方**（`role.fengliang.king.simple`）

原文案「所有冒险模式玩家（**除你**）缓慢 I **15 秒**」，两处都错：代码 `triggerEngine` 的循环没有排除 King（注释与 `description` 都写「全场 / 包含 King 自己」），时长实际是「缓慢 III 3 秒 → 缓慢 I 7 秒」。已改为「所有冒险模式玩家（含你自己）缓慢 III 3 秒，随后缓慢 I 7 秒」，中英同步。若本意是 King 免疫，那是**改代码**而不是改文案。

**② 注释漂移批量纠正**

| 位置 | 旧 | 新 |
| --- | --- | --- |
| `RoleRuntimeFix:64-68` | 清洁工 `neutrals=false`、心情色浅粉 | `neutrals=true`、图标 `MOOD_JESTER` |
| `RoleRuntimeFix:147-149` | `isNeutrals=false` → `MOOD_KILLER` | `isNeutrals=true` → `MOOD_JESTER` |
| `client/FengLiangClient:74` | 「不再有蘑菇的专属菌红描边」 | 「另加自己种的蘑菇成熟时菌红描边 0xFFB24A4A」 |
| `CleanerProvider:612` | 「发 25 金币」 | 「发 15 金币」（`REWARD_COINS = 15`） |
| `FengLiangProvider:12` | 「十一个角色」 | 「十二个角色」，补上养菇人 |

**③ 旱冰运动员眩晕不再永久掉速**（`RollerSkaterProvider.stun`）

删除 `AttributeInstance speed … speed.removeModifiers()` 三行及其两个 import。`removeModifiers()` 会清空 `MOVEMENT_SPEED` 属性上的**全部**修改器（含词条与永久加成），被撞一次就永久掉速且不可恢复。现在只 `removeEffect(MOVEMENT_SPEED)`（药水）＋ 2 秒缓慢 I，刹停效果不变。

**④ King 死亡只清自己的缓慢**（`KingProvider`，用户选「特征匹配」）

`ENGINE_UNTIL: Map<UUID, Long>` → `ENGINE_MARKS: Map<UUID, EngineMark>`，`EngineMark(amplifier, expireAt)` 记录引擎那一层的等级与到期时刻。`removeEngineEffects` 改成两条同时满足才 `removeEffect`：

1. 当前效果的 `amplifier` == 记录的等级（别人叠了更强的不动）；
2. 当前剩余时长 ≤ `expireAt - now + 1`（别人叠了更久的不动；引擎效果只随时间递减，1 tick 容差）。

避免旧写法无差别 `removeEffect` 连带清掉猎手 / 其它角色施加的缓慢。

**⑤ 用户明确「不改」的三条**

- `GrowingMushroomEntity:356` 左键把打击转发给 1.5 格内成熟度最高的蘑菇、不校验种植者 —— **就是要这样**；
- `FengLiangMod:119` 局末只清主世界的蘑菇 —— **只在主世界活动**，下界/末地不考虑；
- `KingProvider:242` 用 `addEffect` 返回值筛选第二阶段名单 —— 「已有同级时返回 false」恰好等于「不该用弱效果刷新强效果」，`ENGINE_UNTIL` 不记录也对（那条缓慢本来就不是 King 的）。

**⑥ 编译**：`gradle compileJava` → `BUILD SUCCESSFUL`（14s）。**本轮未出 jar、未替换 `fengliang.jar`**，产物仍是 21:14 的 867,033 字节 / `4d3a8464…`。

**⑦ 未实机验证（本轮新增）**：78. 旱冰运动员被撞后，词条 / 永久移速加成立刻是否仍在（不再永久掉速）；79. King 死亡瞬间，只有引擎那层缓慢消失，猎手或其它来源施加的缓慢是否保留；80. `role.fengliang.king.simple` 简表是否显示「缓慢 III 3 秒 + 缓慢 I 7 秒 / 含你自己」。

---

## 2026-12-03 13:12 · 修女击杀奖励交还上游 + 清洁工文案纠正 + 源码包重导

**① 修女击杀奖励改为「上游基础 + 只在祷告中补 50」**（用户 2026-12-03 选定）

删掉 `ShouldGiveKillerBalance.EVENT` 那段 `return FALSE` 的拦截（连同 `ShouldGiveKillerBalance` / `TrueFalseResult` 两个 import、`KILL_BASE_REWARD = 100` 常量）。上游 `GameMode` 的击杀结算恢复默认路径：`PASS` → 按击杀者角色 `canEarnKillerCoinAwardsFromKills()` 决定是否发基础，金额 = `OnGiveKillerBalance` 事件返回值 + `GameConstants.getMoneyPerKill()`，`grantKillCoin` 照常执行。

`handleDeath` 只保留：

```java
if (killer != null && prayingWhenKilled) {   // 仅祷告中被击杀
    SREPlayerShopComponent.KEY.get(killer).addToBalance(KILL_PRAYER_BONUS); // 50
}
```

行为对照：普通击杀修女 = 上游基础（本模组不再发钱）；祷告中被击杀 = 上游基础 + 50。被祷告者的「你感觉心中空落落的」提示、花环掉落、`endPrayer` 均未改动。

**② 清洁工「常驻透视」按文案错处理**（用户 2026-12-03 选定「文案修改」）

代码本来就是本能透视：`client/CleanerInstinctColor` 只在 `SREClient.isInstinctEnabled()` 为真时给杀手阵营玩家着色，不按键什么都看不到。因此改文案：

- `role.fengliang.cleaner.description`：`常驻透视：只能看见杀手阵营的玩家。` → `本能透视：按下本能透视键后，只能看见杀手阵营的玩家。`
- `role.fengliang.cleaner.simple`：`常驻透视杀手阵营；` → `按本能透视键可看见杀手阵营；`
- `en_us` 对应两条：`Always-on instinct: …` → `Instinct vision: press the instinct key to see only the killer team.` / `Always-on killer-team instinct;` → `Press the instinct key to see the killer team;`
- `CleanerProvider` 类注释同步，并顺手把同段两处旧注释纠正：`isNeutrals=false → MOOD_KILLER` 改为 `isNeutrals=true → MOOD_JESTER`；清扫奖励 `+25` 改为 `+15`。

**③ 源码包重导，覆盖旧包**

- 新：`fengliang-源码-20261203.zip`（938,411 字节，172 个条目，标准 ZIP / `PK\x03\x04`，`testzip` 无损坏）
- 旧：`fengliang-源码-20261202.zip` 与解包目录 `源码整理/fengliang-源码-20261202/` 已删除
- ⚠️ **旧包其实不是 zip**：`tar -a -c -f *.zip` 在 Git Bash 下产出的是 **tar**（首字节是条目名），Windows 资源管理器双击打不开。本次改用 Python `zipfile` 生成真 zip。
- `源码目录.md` 更新：导出时间、包结构（`mixin/` 35 + `mixin/client/` 14，旧文档误写 49/14）、150 文件 / 17,465 行，并新增「本版改动」一节。

**④ 编译**：`gradle compileJava` → `BUILD SUCCESSFUL`（16s）。**仍未出 jar**，根目录 `fengliang.jar` 依旧是 21:14 的 867,033 字节 / `4d3a8464…`，比源码少 King `ENGINE_MARKS`、`king.simple` 新文案、本轮修女与清洁工改动。

**⑤ 未实机验证（新增）**：81. 普通击杀修女，击杀者只收到上游那一笔（不再额外 +100）；82. 祷告中击杀修女，金币比普通击杀多 50；83. 清洁工介绍界面「本能透视：按下本能透视键后…」按本能键才看见杀手阵营。

---

## 2026-12-03 13:30 · 清洁工透视文案按代码实际行为纠正

**核对结论：清洁工的透视从来不是「只能看见杀手阵营」，而是「只看得见尸体、看不见任何活人」。**
`client/CleanerInstinctColor#resolve` 的实现：`instinctOn==false` → `pass()`；本人是旁观者 → `pass()`；
目标不是清洁工 → `pass()`；目标是 `PlayerBodyEntity` → 新尸体（`tickCount < 1200`）白色 `0xFFFFFFFF`、
更早的淡灰 `0xFFC0C0C0`；目标是活人 → 明确 `no()`；其余交给上游。

因此「常驻透视：只能看见杀手阵营的玩家」这句话有两处错（既非常驻，也非杀手阵营），
13:12 那次只把「常驻」改成「本能」、保留了「杀手阵营」，仍然不对。本次按实际行为重写：

| 位置 | 改动后 |
| --- | --- |
| `role.fengliang.cleaner.description` | 本能透视：按下本能透视键后，看不见任何活人，只能看见尸体（1 分钟内的尸体为白色，更早的为淡灰色）。 |
| `role.fengliang.cleaner.simple` | 杀手中立阵营。按本能透视键只能看见尸体、看不见活人；自带扫帚 5 次…… |
| `en_us` 对应两条 | Instinct vision: press the instinct key to see corpses only and no living player at all. … / The instinct key reveals corpses only (never living players); … |
| `CleanerProvider` 类注释第 72 行 | 同步改为「看不见任何活人，只看见尸体」 |

其余数值逐条核对无误：扫帚 5 次、清扫奖励 15 金币、扫帚 200 / 裹尸袋 50、购买冷却 30 秒、使用冷却 60 秒、扫帚冷却 15 秒。

**`role.fengliang.king.simple` 无需再改**：源码已是「周围 8 格有人死亡：所有冒险模式玩家（含你自己）缓慢 III 3 秒，随后缓慢 I 7 秒」，
与 `triggerEngine`（`ENGINE_RADIUS_SQR = 8×8`、`ENGINE_TICKS = 60` + `ENGINE_AMPLIFIER = 2`、`SECOND_TICKS = 140` + `SECOND_AMPLIFIER = 0`、
循环不排除 King）完全一致；`description` / `book.body` 同为「缓慢 III 3 秒 → 缓慢 I 7 秒」。全库已无「除你」表述。
这三条文案之所以在实机看不到，只因为 `fengliang.jar` 仍是 12-02 21:14 的旧包。

**编译**：`gradle compileJava` → `BUILD SUCCESSFUL`（16s）。仍未出 jar。

**未实机验证（新增）**：84. 清洁工按本能透视键后看不见任何活人、只看见尸体；85. 1 分钟内的尸体白色、更早的淡灰。

---

## 2026-12-03 13:36 · 三项遗留问题一次清完（文案 + 英文补全 + 单人语音）

用户 2026-12-03 13:33「一律修改并更改源码」，三项全改。

**① 养菇人成熟时长文案 45 秒 → 30 秒**

`STAGE_TICKS = 20*15`、`MAX_STAGE = 2`，从种下到成熟只有 **0→1、1→2 两次生长 = 30 秒**，原文案「共 45 秒」是把三档当成了三段。
- `role.fengliang.mushroom_grower.description`：`（成熟，共 45 秒）` → `（成熟，共 30 秒）`
- `MushroomConstants:46` 注释：`三阶段共 45 秒` → `两次生长（0→1→2）共 30 秒成熟`
- `GrowingMushroomEntity:31` 类注释：`三阶段各 15 秒` → `0→1、1→2 各 15 秒（种下到成熟共 30 秒），共 0/1/2 三档`
- `GrowingMushroomEntity:256`：`重新走完 45 秒三阶段` → `重新走完 30 秒两次生长`
- `en_us` 原本就写「15 s + another 15 s」，无 45 秒表述，未改。

**② `en_us.json` 补齐 24 个键（164 → 188，与 zh_cn 齐平）**

新增：`key.categories.fengliang.extra_voice_settings`、`key.fengliang.toggle_death_channel`、`message.fengliang.death_channel.*`（3 条）、
`announcement.star.modifier.amnesia`、`info.screen.modifier.amnesia(.simple)`、
静默猎手 8 条（role / description / simple / objectives / skill / message ×3 / book ×2）、
更好的 Dream 6 条（role / description / simple / objectives / book ×2）。
英文沿用现有风格：`Feather`（轻灵）、`Sneaky`（鬼祟）取上游 `stupid_express` / `noellesroles` 的官方英文名；`皮革噶的` 译作 `Leather Ga`。
校验：`zh_cn` 与 `en_us` 均为 188 键，双向零差集。

**③ 死亡语音频道：单人环境按键失效（P1）**

`DeathChannelManager.register()` 原本把 `ServerPlayNetworking.registerGlobalReceiver` 包在
`if (FabricLoader.getInstance().getEnvironmentType() == EnvType.SERVER)` 里；`EnvType.SERVER` 只对专用服务器为真，
单人 / 对局域网开放的集成服务器判定是 `CLIENT` → 没有接收器，按键发包被直接丢弃（专用服正常，所以单人实测一直没发现）。
改为**无条件注册**，同时删掉因此不再使用的 `EnvType` / `FabricLoader` 两个 import。

**编译**：`gradle compileJava` → `BUILD SUCCESSFUL`（10s）。**仍未出 jar**，根目录 `fengliang.jar` 依旧是 12-02 21:14 的 867,033 字节 / `4d3a8464…`。

**未实机验证（新增）**：86. 单人模式下按「切换死亡频道」键能收到「已退出死亡频道」；87. 英文客户端里静默猎手 / 更好的 Dream / 死亡频道 / 健忘症不再显示原始键名。

## 2026-12-03 13:44 · 六条遗留问题清完 + 出 jar

用户 2026-12-03 13:40「把上面那 6 条待办都清完再一起出包」，13:43「修改完之后再次将源码编译完成给我即可」。
四项有分歧的按用户选定执行（消费即清 / 保持只主世界 / 4 处全加 require=0 / 不取消拿正常金币）。

**① 胆小鬼枪冷却 ThreadLocal 残留 → 消费即清**

`CowardGunCooldown.scale()` 取到射手后立刻 `CURRENT_SHOOTER.remove()`。反编译确认上游
`GunShootPayload$Receiver` 每次开枪**只有一处** `addCooldown`（`method_7906`，条件是「未在冷却 + 属于 `COOLDOWN_GUNS`」），
所以读到就是唯一一次机会；`receive` 中途抛异常也不会把射手残留到下一次别的冷却写入。
`GunShootPayloadMixin` 的 HEAD-cancel 分支里原有的手动 `endShot()` 保留（不 cancel 时由 RETURN 兜底）。

**② 养菇人种植计数换并发容器**

`MushroomPlantTracker`：`HashMap` → `ConcurrentHashMap`、`LinkedHashSet` → `ConcurrentHashMap.newKeySet()`。
代码只用 `add / remove / size`，不依赖插入顺序，换容器后不会出现「网络包线程读、主线程写」的
`ConcurrentModificationException` 或半更新状态。

**③ 每局结束的蘑菇清理：保持只清主世界**（用户 2026-12-03 选定）

`cleanupMushroomPlants` 仍只遍历 `OnGameEnd` 传入的那个 level。依据是用户此前口径「只在主世界活动，其他两个世界不考虑」。
跨维度种下的蘑菇不会在下一局开始前被清掉，属于已知取舍。

**④ 修女任务金币被白吞**

`RoleMethodDispatcherMixin.fengliang$nunTaskGift` 原本只判 `NunPrayerManager.isPrayingNun`，而
`NunProvider.onNunTaskFinished` 还要求 `isNun`。两者不一致时（角色已变更）HEAD 仍 `ci.cancel()` →
上游发钱段被跳过、祷告也没结束 → 这一单任务的金币凭空消失。
补一条 `if (!NunProvider.isNun(serverPlayer)) return;`，条件对齐后才会 cancel；不成立就整个放行，走上游正常结算。

**⑤ 四处 `@Redirect` 补 `require = 0`**

与已有的 `RoleNamePuppetLabelMixin` 保持一致，上游改了调用形态时最多功能降级、不 `InjectionError` 崩游戏：

| 文件 | 目标 | 降级后果 |
|---|---|---|
| `AmnesiaTaskRotationMixin` | `Collections.shuffle(List)` | 健忘症可能换到同一任务 |
| `BetterDreamTaskMixin` | `RoleUtils.isPlayerTheJob` | 更好的 Dream 喝鸡尾酒不获得 USED_BANED |
| `DreamBetterDreamMixin` | `SREGameWorldComponent.isRole` | 更好的 Dream 击杀不触发反馈 |
| `client/HudMoodTintMixin` | `FakeGuiGraphics.blitSprite` | 冰淇莉心情图标退回原版 |

**⑥ King 帝王引擎第一阶段 mark 用错时长**

第一阶段只施加 `ENGINE_TICKS`（3 秒 / 60 tick），`ENGINE_MARKS` 却记 `ENGINE_TOTAL_TICKS`（3+7=200 tick）。
清理时 `expected = expireAt - now` 被放大到约 200，别人同一时刻施加的 9 秒同级缓慢会被误判成引擎效果清掉。
改为记 `ENGINE_TICKS`；`ENGINE_TOTAL_TICKS` 常量已无引用，删除。第二阶段 `applySecondSlow` 仍用 7 秒 mark 覆盖同一条目。

**编译 / 出包**

- `gradle compileJava` → `BUILD SUCCESSFUL`（10s）
- `gradle build` → `BUILD SUCCESSFUL`（17s），`build/libs/fengliang-1.0.0.jar` **870,022 字节 / `945986c9…`**
- 旧包已备份到 `测试包备份/fengliang.jar.bak_20261203_1344`（867,033 字节 / `4d3a8464…`，12-02 21:14）
- 根目录 `fengliang.jar` 已替换为新包；`zipfile.testzip()` 无损坏，225 条目，`zh_cn` / `en_us` 齐全

**未实机验证（新增）**：88. 胆小鬼开枪后换别人开枪，冷却仍按各自身份缩放（令牌消费即清不误伤）；89. 养菇人种 / 采 / 打掉时右下角 `x/3` 计数实时正确；90. 修女祷告对象中途退出后完成下一个任务，仍拿到正常任务金币；91. 四处 `@Redirect` 对应功能在当前上游版本下仍生效（require=0 只是失配时不崩）；92. King 第一阶段 3 秒内死亡，别人同等级、更长剩余的缓慢不被误清。

---

## 2026-12-03 22:45 · code-review-skill 审查后修复 6 项 bug（#4 属刻意设计不改）

用户 2026-12-03「#4 效果如果是在录制的时候松手，在播放的时候击杀，这是刻意为之；其他的修复并更新源码」。
用 code-review-skill 分组审查全量源码（150 个 Java 文件），确认 7 项，按用户口径修 6 项。
**本次已建 git 基线（`bbaab6b`），改完只提交源码，未替换根目录 `fengliang.jar`。**

**① 表演者挥手去重字段跨录制残留**（`PerformerPlayerComponent`）
`clearTransient()` 原本重置了 use 去重字段，却漏了 `lastRecordedSwingTick/SwingHand`。`recordedTicks` 每局从 0 重数，
上一局残留的 tick 会和新一局同 tick 同手的挥手相撞，命中 `recordSwing` 的提前 return → 回放丢掉该次挥手 / 球棒击杀。
补两行重置，与 use 字段对齐。

**② 清洁工裹尸袋 60 秒冷却未下发客户端**（`CleanerProvider`）
`applyBodyBagCooldown()` 只 `addCooldown(1200)`，服务端改冷却不会自动同步；客户端预测拦截
（`onUseEntity` 的 `isOnCooldown`）拿到的仍是上游 40 tick，2 秒后本地先删尸体、服务端仍拒绝 → 双端不同步。
补发 `ClientboundCooldownPacket(BODY_BAG, 1200)`，与项目里静默猎手三处一致。扫帚 15 秒冷却无对应客户端预测拦截，未改。

**③ 表演者录制中死亡不收束**（`PerformerPlayerComponent`）
`tick()` 的录制分支原本无存活检查（入口 `PerformerProvider.handleAbility` 和回放推进都有）。
玩家死亡后仍录满 30 秒、且按 G 因存活检查无法主动结束 → 录进死亡/旁观姿态。
补 `GameUtils.isPlayerAliveAndSurvival` 判断，不存活立即 `finishRecording(true)`。

**④ 风弹标记异常路径残留**（`WindChargeExplosionFlag` + `WindChargeExplosionStateMixin`）
标记原本在 explode 的 HEAD 置位、RETURN 复位；explode 抛异常时 RETURN 不执行，标记永久残留，
之后普通爆炸被误判成风弹而跳过伤害/掉落物保护。改为带时间戳（2 秒自动失效）+ 每次 explode 的 HEAD 先 `reset()`，
双保险，不依赖异常时不会执行的 RETURN。

**⑤ 种植计数空桶只增不减**（`MushroomPlantTracker`）
`bucket()` 用 `computeIfAbsent`，只读的 `canPlant/count/sync` 也会造空桶，`unregister` 不删空桶。
拆出只读 `existing()`（无写入副作用），注销后 set 空则移除整个键。

**⑥ 孢子菇模型水平偏移 0.1 格**（`client/SporeBombRenderer`）
`translate(-0.5)` 后接 `scale(0.8)`，PoseStack 右乘使实际为 `T(-0.5)·S(0.8)`，中心偏 -0.1。
改为先 `scale` 后 `translate`，方块 `[0,1]` 正确居中到原点。

**不修（用户判定为刻意设计）**：`PerformerActionExecutor.isKillAction()` 含 `RELEASE_USE_ITEM` —— 录制时松手、播放时击杀属预期。

**编译验证**：因 wrapper 的 Gradle 9.6.1 分发包下载超时（缓存仅剩 1.3M 的 `.part`），
改用本机已完整的 Gradle 9.5.0 缓存跑 `build --no-daemon` → `BUILD SUCCESSFUL`（2m5s），
`build/libs/fengliang-1.0.0.jar` 870,808 字节。日志中 mercury 重映射第三方 sources 的 `javax.annotation.Nullable`
告警为非致命，不影响产物。Loom 1.17.13 对 9.5/9.6 均兼容；wrapper 配置未改。

**未实机验证（新增）**：93. 表演者连续两局录制，同 tick 同手的挥手都能进回放；94. 清洁工裹尸袋用后 2 秒再点尸体，客户端不再提前删尸体；95. 表演者录制中死亡立即收束成可播放录像；96. 风弹爆炸异常后下一次普通爆炸仍正常伤玩家/毁掉落物；97. 养菇人反复查询/注销后计数 map 不留空桶；98. 孢子菇种下后视觉居中。

### 2026-12-03 23:40 · 测试端实机冒烟验证（启动成功）

**部署**：`运行测试/mods/fengliang.jar` 先备份为 `fengliang.jar.bak_20261203_233331`（870,022 字节），
再替换为 `build/libs/fengliang-1.0.0.jar`（870,808 字节，SHA-256 `6b3dfed3…`，225 条目、`testzip()` 无损坏）。

**修测试端环境**：原 `运行测试/mods` 只有 13 个 jar，缺大量前置导致 Fabric 依赖解析失败。
按错误报告从能运行的 PCL 实例复制补齐：
- `F:\PCL\.minecraft\versions\StarRailExpress\mods` → `architectury-13.0.8-fabric`、`cloth-config-15.0.140-fabric`、
  `modmenu-11.0.4`、`sre-lib-1.0.3`（提供 `sre_resource`）、`[拾光定影] exposure-fabric-1.21.1-1.9.18`、
  `ForgeConfigAPIPort-v21.1.6-1.21.1-Fabric`、`ratatouille-1.4.3-1.21.1`
- `F:\PCL\.minecraft\versions\星辰列车版本大更新（可游戏内自动同步服务端）\.fabric\processedMods` →
  `datasync_minecraft-0.10.2`、`cardinal-components-base/entity/world/scoreboard-6.1.3`

**启动方式**：按测试端 version json 自行拼 classpath（79 个库，含 json 里无 `downloads` 字段的 8 个按坐标解析），
用 `java-runtime-epsilon` 的 Java 25，`-Xmx4g -XX:+UseZGC`，`--quickPlaySingleplayer 新的世界 (1)` 自动进存档。
未使用 PCL 图形界面，也未使用真实微软 token（离线账号启动）。

**结果**：`JAVA EXIT CODE: 0`。Fabric 加载 92 个 mod，`noellesroles 1.0.0`（本 mod）在列，
`Loaded 24 role extension provider(s)`，成功进入存档「新的世界 (1)」并正常保存退出。
日志 `运行测试/test-launch.log`。无本 mod 相关的 ERROR；日志里的 `replayvoicechat` VerifyError、
上游 `starrailexpress`/`noellesroles` 的 mixin 覆盖冲突、缺失模型/标签报错均属既有问题，与本次 6 项修复无关。

**仍未实机验证**：本次只做到「能启动、能进世界、无崩溃」的冒烟级验证，93–98 六项具体行为仍需手动进游戏逐项确认。
