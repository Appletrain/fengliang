# FengLiang Roles（修女 + King + 冰淇莉 + 棉花管理员 + 静默猎手 + 更好的 Dream + 棉花搬运工 + 表演者 + 胆小鬼 + 清洁工 + 旱冰运动员 + 养菇人 + 酗酒/健忘症/雨爱词条 + 冰淇淋/栓绳/镇静试剂）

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
- 杀手中立角色 **养菇人（mushroom_grower）**
- 全局随机词条 **酗酒（Alcoholism）**、**健忘症（Amnesia）**、**雨爱（Yuai）**
- 物品 **冰淇淋（ice_cream）**、**栓绳（cotton_lead）**、**镇静试剂（fengliang:sedative）**

十二个角色共用一个 `FengLiangProvider` 角色入口、一个注册事务、一个客户端 provider；词条和本模组物品由 `FengLiangMod` 注册。模组 ID 固定为 `noellesroles`。

> 表演者 / 胆小鬼由「胆小鬼与魔术师源码」按 **移植路线 B** 重写进 SRE 环境；
> 所有新增类均在 `com.fengliang.*`，组件 ID 用 `noellesroles:performer` /
> `noellesroles:coward` / `noellesroles:sedative`，**不修改上游任何文件**。
> 两角色的游戏内描述已按最终文案落在 `lang/zh_cn.json`，本 README「角色描述」一节即其原文。

---

## 角色描述（游戏内）

> 以下为游戏内实际文案，逐字取自 `src/main/resources/assets/fengliang/lang/zh_cn.json` 的
> `role.fengliang.<角色>.description`（首行为组件 ID，其后为描述原文）。
> 覆盖 `FengLiangProvider.register()` 注册的全部 12 个角色；代码里的 `simple` 一句话简介与
> 审判书 / 介绍界面正文同源于同一份 lang 文件，故与下方文案一致。

### 修女 / Nun

```text
noellesroles:nun

平民阵营
你是修女，用祈祷替别人挡住这座列车里的阴影。

【祷告】按技能键，选择 4 格内一名活着的玩家。从这一刻起，直到你完成下一个任务为止，他的心情不会下降，并每秒恢复 2% 的心情。
【代价】祷告期间，你自己的 san 消耗翻倍。
【结束】你完成下一个任务时，祷告立刻结束：这次任务的金币不给你，改为给对方 50 金币。技能冷却 30 秒，从祷告结束时才开始计算。
【不能取消】祷告一旦开始就无法主动终止，再按技能键不会有任何反应。
【如果】你在他被祷告期间死去，他会收到「你感觉心中空落落的」；杀死你的人除基础奖励外额外获得 50 金币。

你死亡时掉落 1 个花环。
你初始自带一个花环。

祈祷……祈祷……祈祷会有好事发生……
有人替你负重，你才走得下去。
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

### 冰淇莉 / Ice Cream Li

```text
noellesroles:ice_cream_li

icecreammmmmm！
你每次购买冰淇淋时会半径为四格之内的所有人都获得一个冰淇淋
吃下冰淇淋会获得药水效果，
按照以下表来获得药水效果
吃完冰淇淋会获得以下效果的一种
速度\t持续30s
急迫\t持续3min
缓慢\t持续15s
挖掘疲劳持续30s
反胃持续10s
隐身持续10s
失明持续5s
夜视持续10s
发光持续10s
缓降持续60s
黑暗\t持续5s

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
非棉花管理员使用栓绳时，目标只会获得缓慢1或缓慢2。
栓绳对已经攻击过的玩家需要10s才能再次触发药水效果，在此期间的击打仍会造成伤害。
每次实际造成伤害获得1金币（每根栓绳最多产出100金币，达到上限后不再获得金币）
你无法攻击处于疯狂模式下的玩家。
手持栓绳时触及距离 +1 格（方块交互与实体交互范围各 +1）。

你是内内个内个内个内个内个，阳光彩虹小白马，滴滴哒滴滴哒。
你是管理棉花的好手！用你的拴绳好好弹一下棉花罢！
```

### 棉花搬运工 / Cotton Carrier

```text
noellesroles:cotton_carrier

平民阵营
每次受到伤害，获得速度 I 持续 10 秒；若已有速度则提升一级（速度 I → II → III → IV → V），最高速度 V，每次获得都会刷新 10 秒持续时间。吃下熟鸡肉或西瓜片同样按此规则叠加速度。
每次受到伤害就在脚下掉 1 份棉花，**不看虚拟血量**；刀 / 枪等一击必杀只结算死亡掉落，不额外再掉 1 份。
死亡时在死亡地点生成 10 份棉花：玩家击杀、毒杀、环境死亡都算，由「死亡事件 + tick 侦测变身旁观者」双保险结算，同一 tick 内去重。
虚拟血条（`DreamHealthComponent`）仍保留：Dream 的铁斧 / 钻石剑 / 重锤会直接扣虚拟血量、不走原版受伤事件，因此按差值补同等数量的棉花。
商店可购买「非常美味的炸鸡（熟鸡肉）」与「瓦特灭冷（西瓜片）」，各 88 金币。
持续蹲下每 5 秒获得 1 个棉花；中途站起或松开潜行会重置计时。
手持棉花对其他玩家右键，消耗 1 个，让对方获得 3 金币；**任何存活玩家**都能这么送，不再限制必须是棉花搬运工本人。

搬得越多，跑得越快。
```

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

### 更好的 Dream / Better Dream

```text
noellesroles:better_dream

杀手阵营
【特性】在所有人眼中玩家默认都有20滴血，只有你的 Dream 武器（铁斧、钻石剑、重锤）能扣除这份血量；受伤时血量才会显示（准星指向受伤玩家可见血条），脱战30秒后缓慢恢复。血量归零的玩家死亡。
【技能·制酒】(冷却90秒)：酿一瓶酒，喝下后隐身10秒，期间无法攻击也无法受伤。
【技能·切换】(无冷却)：原版左右手互换，任何物品都能换到副手。
【击杀】你杀死玩家时会喷出红色粒子并发出甜浆果丛刺伤的声音；杀死"皮革噶的"额外获得十万美金（300金币）。

【商店】
铁斧(135金币，第二次购买半价)：12耐久，蓄力条满才能左键攻击，平A 9伤害、跳劈12伤害，命中造成击退并眩晕1秒（无法移动/技能/物品/背包+视野受限）；右键原地跳跃(0.2秒冷却)，离地超过3格无法跳跃并进入1.5秒惩罚冷却。

巨幕面具(350金币)：购买立即进入狂暴（疯魔逻辑，附带一层护盾，冷却120秒挂在面具上）
其中铁斧会有如下效果：
平A 12、跳劈20伤害，眩晕延长至2秒且视野受限升为1级，攻击距离+1；
其中钻石剑会有如下效果：
伤害增加，平a12，跳劈18伤害
其中重锤会有如下效果：
所有物品栏里重锤获得风暴1附魔且不会随着狂暴消失
狂暴期间，30格内看到你的玩家会因害怕获得视野受限2级、缓慢与颤抖（指针缓慢漂移）效果，并响起追杀音乐。「看到」会被障碍物遮挡，且不需要精确对准——视线有半径4格的容错空间。

钻石镐(90金币)：右键锁着的门可像开锁器一样直接打开；潜行+右键直接撬开门(冷却50秒)；无法锁门，撬门有响亮的破坏声。

船(100金币)：放在地上强制周围玩家坐上，船消失前无法下船，10秒后消失，冷却60秒。

范围关灯(150金币)：购买立即熄灭以你为中心半径30格内的灯，冷却与普通关灯一致。

钻石剑（150金币，第二次购买半价）：12耐久，无需蓄力条满，蓄力条越长伤害越高，最高7点（狂暴中最高12点），若左键连点只会造成2点伤害，左键命中玩家无特殊效果，右键无特殊效果。

重锤（180金币，第二次购买半价）：12耐久，无需蓄力条满，蓄力条越长伤害越高，最高6点（更好的 Dream 狂暴期间附带风暴 I，坠击命中触发原版风暴击飞），若左键连点只会造成1点伤害，左键命中玩家无特殊效果，右键无特殊效果。4格落下攻击造成14伤害（无跳跃），5格落下攻击造成19伤害（无跳跃）

风弹（20金币）
```

### 表演者 / Performer

```text
noellesroles:performer

杀手阵营
【皮套皮肤选择】：背包里面选择你所想要的该皮套所对应的皮肤，它将会在播放皮套后展现(播放皮套中途背包切换皮肤不会影响播放皮套皮肤的改变)。
【录制】：按下技能键来录制自己的行为轨迹，你可以走路，跑步，与物品互动，开关门，举刀放刀，开枪，扔手雷等等。这些行为都会被录制下来，录制时间最长30s，你可以提前按下技能键来结束你的录制并进入准备播放状态
【播放】：在录制结束后，按下播放键开始播放皮套，此时皮套将会以你背包选择的皮肤开始出现。从你录制的地点开始进行1:1的复刻操作（举刀，开枪，走路，与物品互动这些）。皮套可以对玩家造成伤害（具体表现为举刀后如果你处于皮套命中范围，你会被击杀，左轮则会被同样命中，手雷会被同样投掷后爆炸击杀。举刀击杀后皮套仍然可以持续播放举刀继续尝试命中玩家不受冷却影响，而其他武器则受本体自身冷却影响无法使用，手雷则需要投掷出来后皮套才可以复刻同样的投掷手雷操作），当皮套成功击杀玩家后，你会获得等价于你自行击杀玩家的金币。你的皮套可以被武器命中击杀，当击杀你的皮套为非杀手同伙时，你将获得50金币的奖励（欺诈奖励）。尸体的职业永远显示为魔术师，死因为皮套被击杀的对应武器。播放期间你可以按下技能键提前结束播放。当你自己本体死亡后，皮套会立刻中止播放。播放期间，非存活玩家和你可以本能透视皮套（颜色为你的职业色），同时非存活玩家可以看到皮套名字下方显示为"[皮套]"(颜色也为职业色)以作为和你的本体区分。播放结束后，你的技能进入45s的冷却
【温馨提醒】：你的皮套被击杀不会使枪械和匕首等命中武器进入冷却，因此请不要尝试将皮套作为你的挡枪选择（除非你能把握其他人真正的开枪会因为皮套的影响无法打中你）
```

### 胆小鬼 / Coward

```text
noellesroles:coward

平民阵营
【恐惧感知】：胆小鬼对持械玩家会产生恐惧感知，当处于该类玩家范围内的时候，胆小鬼会有恐惧效果，此时fov视角抽动，并且自己持械后手枪会晃动，造成一定的命中困难，同时掉san幅度加快（最快为原来的2倍）。相反如果未持械玩家在身边的时候，则会抵消恐惧效果并且还可以减少胆小鬼的掉san幅度（最慢为原来的0.5倍）
【被动】：胆小鬼持械开枪的冷却为原来的一半
【镇静试剂】：商店花费150金币购买，有购买冷却240s，可放置在托盘内，拿取该托盘物品的玩家食用饮用后获得镇静效果，胆小鬼自身可以停止恐惧感知并san值不会下降，而其他玩家则可以枪械使用cd减半并且san值不会下降，持续20s，在此期间再次饮用试剂会直接造成死亡（中毒身亡）
【温馨提醒】：恐惧只能让你辨别身旁的人是否有武器，但无法辨别该玩家的好坏，因此请保持警惕之心...
```

### 清洁工 / Cleaner

```text
noellesroles:corpse_cleaner

杀手中立阵营
阵营判定（2026-12-09 修正）：角色定义改为 `.neutral().neutralForKiller()`，与上游秃鹫（Vulture）完全一致——结算时归入中立列、左上角使用秃鹫同款图标，胜负仍按杀手阵营结算（`winWithKiller`）。
直觉透视：按直觉键开启，仅透视尸体（1 分钟内白色，之后淡灰），不会透视任何活人。
初始自带 1 把扫帚（5 次耐久）。
手持扫帚长按右键对准尸体并保持 3 秒即可清理，松开右键、移动、受伤、切换物品或尸体消失都会打断，打断不消耗耐久。
清理完成后尸体消失、扫帚耐久 -1，全场每位存活的杀手阵营玩家（含迷失杀手）与魔术师获得 15 金币，并在动作栏提示「你收到了来自清洁工的资助」（与 King「你听到了帝王引擎」同款），扫帚随即进入 15 秒冷却。
扫帚耐久耗尽会直接损坏消失。
商店可购买扫帚（200 金币）与裹尸袋（50 金币）；裹尸袋走原版瞬间清理，不发放金币，购买冷却 30 秒、使用冷却 60 秒。

把不该留下的痕迹，扫干净。
```

### 旱冰运动员 / Roller Skater

```text
noellesroles:roller_skater

平民阵营
作为一名旱冰运动的爱好者，你的旱冰鞋几乎和你融为了一体，你走在哪都不会脱掉你的旱冰鞋。常年的旱冰滑行也让你练就了熟练的特技技巧。

【被动·旱冰】体力上限是普通人的两倍；在所有材质的地面上行走都和走在冰面上一样，起步慢半拍，而速度每 tick 只损失 1%，松开方向键后要滑很远才会停。
【主动·快速滑行】站在地面上按技能键，向视线方向快速突进约 3.6 格，结束后不减速，带着全部惯性继续滑行。滑行中撞到人（自身速度需快于疾跑的 1.2 倍）会让双方同时眩晕 2 秒，期间无法移动、转向与攻击，并清空双方的移速加成。冷却 25 秒，每次消耗 1/4 体力。
【轻灵联动】你有 15% 概率额外拥有「轻灵」词条；拥有它时你没有碰撞体积，滑行不会撞倒任何人，双方都不会眩晕。
```

### 养菇人 / Mushroom Grower

```text
noellesroles:mushroom_grower

杀手中立阵营
阵营判定（2026-12-09 修正）：角色定义改为 `.neutral().neutralForKiller()`，与上游秃鹫（Vulture）完全一致——结算时归入中立列、左上角使用秃鹫同款图标，胜负仍按杀手阵营结算（`winWithKiller`）。
你是养菇人，靠一手菌类栽培，为杀手阵营提供各种便利。

【商店】蘑菇孢子首购 100、买过一次后 75（按玩家各自计数，每局重置）；见手青 25、孢子菇 50、未知蘑菇 50、毒蘑菇 250，不限购。
【蘑菇孢子】右键任意方块种下一株蘑菇（冒险模式也能种），每阶段 30 秒：30 秒出现小号红蘑菇、60 秒长成红蘑菇、90 秒长成绯红菌（成熟，共 90 秒）。成熟后右键采摘（或被杀手打碎），最多 3 次，每次两段判定：先判「是不是毒蘑菇」——15%，蘑菇 3 格内有未吸成骷髅的尸体时 +10 → 25%；没中再按旧表抽见手青 35、未知蘑菇 30、孢子菇 30（毒蘑菇已抽走，按 35:30:30 归一）。加成只作用于第一次判定，旧表比例不变。同时最多存在 3 株。附近 3 格内有未腐尸体时生长全程翻倍（45 秒成熟），成熟时吸走一具尸体并把它变成骷髅；已经是骷髅的不加速也不再被消耗。
【孢子菇】右键种下一朵棕蘑菇地雷，同时最多 3 朵。除你以外的人靠近 3 格就会爆开，爆炸不造成任何伤害，只让范围内所有人获得缓慢、失明与幻觉。
【见手青】混入食物或饮料，吃下的人即使心情是满的也会陷入幻觉，并立刻降低 25 点心情（只对好人阵营生效）。
【未知蘑菇】混入食物或饮料，吃下后同时获得：① 从 10 个滤镜里随机 1 个（仙境 / 后世 / 梦核 / 后室滤镜、诡域、视野迷雾、2D视角、2D视角距离、箱庭视野、指针）；② 从 16 个语音 + 原版盘丝（weaving）里随机 1 个（重金属、扩音、回响、沉默、蜂鸣、机器人、头盔、水下、混响、合成人声、失真、合唱、颤音、口吃、倒放、氦气、盘丝）；两项各持续 10 秒、等级 I。心情类型为 REAL 的角色额外扣 10 点 san，并在动作栏提示「你好像中幻觉了，但是不致命……」。（2026-12-14 起，原来 30%/70% 的正负效果池作废）
【毒蘑菇】混入食物或饮料，2 分钟内被吃下会中毒，40 秒后毒发身亡。
【下药】手持见手青 / 未知蘑菇 / 毒蘑菇右键食物拼盘或饮料托盘即可混入，空托盘也能倒；一盆只能混一次，重复下药会提示「已经被下过东西了」。
【被动】按本能透视键可以看到其他玩家与尸体的轮廓；其他杀手阵营的玩家能看见被混入蘑菇的食物和饮料。

菌丝在黑暗里，长得最好。
```

---

# 修女（Nun）

## 角色信息

- 角色 ID：`noellesroles:nun`；技能 ID：`noellesroles:nun_pray`
- 阵营：平民（`innocent()`），与普通平民一同胜利
- 职业色：`0xFF36E51B`；心情 `MoodType.REAL`；体力上限正常（`maxSprintTime(200)`）；不可见对局时间
- 占位：`occupiedRoleCount = 1`（占 1 个平民位）
- 出生：`defaultMax=1`、`enableChance=8000`（80%）、`needPlayerCount=-1` / `maxPlayerCount=-1`（无人数门槛）
- 初始金币 **100**（角色分配时与正式开局各 `setBalance(100)` 一次）
- 初始物品：花环 `noellesroles:wreath` ×1
- 专属商店：花环 ×1，**350 金币**（`ShopEntry.Type.TOOL`）

## 技能：祷告

- 技能键（默认 G），需要目标：**同维度、水平距离 ≤4 格（`MAX_DISTANCE_SQR = 16`）、有视线、目标冒险模式且存活、不是自己、且未被别的修女祷告保护**
- **没有持续时间上限**：祷告一直持续到下列四条终止路径之一
  1. 修女完成下一个任务 → 本次任务的金币**不给修女**（`RoleMethodDispatcherMixin` 回退该次入账），改为给被祷告者 **50 金币**；
  2. 修女死亡 → 被祷告者收到「你感觉心中空落落的」；击杀修女者基础 100 + 额外 50 = **150 金币**（仅限本身能靠击杀拿钱的职业）；
  3. 目标死亡或断线 → 静默结束（不发提示）；
  4. 修女失去角色 / 断线 / 对局结束 → 静默结束。
- **不能主动取消**：祷告中再按技能键，`castPrayer` 在 `isPrayingNun` 处直接返回 false，不提示也不写冷却。
- **冷却 30 秒（600 tick），从祷告结束时才开始计算**：技能定义里 `cooldownSeconds(0)`，冷却由 `endPrayer()` 手写 `setSkillCooldown` + `setCooldown`；路径 1、3 写冷却，路径 2、4 的死亡/失去角色不写。
- **开局即冷却 30 秒**：角色分配（`onAssigned`）与正式开局（`onGameTrueStart`）各写一次 600 tick，准备阶段递减的读数会被补齐。
- 目标保护：`MoodDrainMixin` 把目标的心情自然衰减倍率压到 0；`SREPlayerMoodComponentMixin` 拦负向 `addMood`、并禁止 `setMood` 低于当前值 —— 目标心情**只升不降**。
- 目标持续恢复：每 20 tick（1 秒）`addMood(0.02F)` 并主动 `sync()`（0.02 高于上游 0.01 的同步阈值）。
- 代价：祷告期间修女自己的 san 消耗 **×2**（`NUN_SAN_DRAIN_MULTIPLIER = 2.0F`；上游原值 0 仍为 0）。
- 兜底：每 5 tick 巡检一次活跃祷告（`cleanupStalePrayers`），修女换角色 / 非冒险模式 / 对局已结束即解除保护并清 HUD，防止 `/changeRole` 绕过 `onLost`。

## 其他行为

- 客户端 HUD：右下角常驻「祷告中：目标名」（`NunPrayerTargetS2CPayload`），结束或开局/结束时清空。
- 击杀修女：先让上游默认击杀奖励让路（`ShouldGiveKillerBalance` 返回 FALSE），再由 `OnPlayerDeathWithKiller` 统一发放 100 / 150 金币 —— 环境死亡（无 killer）不发奖励。
- 死亡掉落：对局进行中死亡时，在死亡地点**固定掉落 1 个花环**（不论身上有几个）；同 2 tick 内的重复死亡事件去重，被复活后再次死亡可正常结算。
- 目标换角色但仍在冒险模式时，祷告**不会**因此中断（只按上面四条路径终止）。
- 状态清理：`OnGameStarted` / `OnGameEnd` / `SERVER_STOPPING` 无条件清空祷告表、死亡去重表与 HUD。

---

# King

## 角色信息

- 角色 ID：`noellesroles:king`
- 阵营：警长阵营（`innocent` + `vigilanteTeam = true`）——从 Vigilante 池刷新
- 职业色：`0xFFD700`（金）；心情 `REAL`；体力上限正常（`maxSprintTime(200)`）；不可见对局时间；可拾取左轮（`canPickUpRevolver`）
- `occupiedRoleCount = 0`：不占用警长栏位。上游 `SREMurderGameMode.getAllRoles` 会统计 `occupiedRoleCount <= 0` 的已抽警长并额外补抽，因此有 King 的对局警长总数 = 杀手数 + 1（两者基础配额都是 `玩家数 / 6`）
- 刷新路径与 `IceCreamLiProvider` 完全一致：无 `forceSpawnSettings()`、无每局单独修正，七个角色走同一套注册与配置写回
- 初始物品：`noellesroles:fake_revolver` x1（满耐久）
- 专属商店：`noellesroles:fake_revolver`，50 金币
- 出生：最大 1 / 80% / 无人数门槛 / 无人数上限
- 无主动技能

## 被动：帝王引擎

- 8 格（球形，`8²` 平方距离）内有玩家死亡时触发；同一维度；不需要视线；任何死因；同一时刻只有一个引擎实例，**重复触发原地覆盖**，心跳不会叠加、旧二段缓慢不会盖住新计时
- 全场所有存活且已分配角色的冒险模式参与者（含 King 自己）先获得缓慢 III 3 秒，随后（3 秒后）再获得缓慢 I 7 秒，并收到 actionbar“你听到了帝王引擎”
- 心跳音效 `entity.warden.heartbeat`（`SoundEvents.WARDEN_HEARTBEAT`）：触发瞬间 1 次 + 之后每 20 tick 1 次 ×7，共 **8 次**，音量 8.0，发给同维度所有在线玩家
- 效果刷新但不叠加；没有冷却；刷新时再次发消息
- King 死亡/断线/换角色/失去角色时，立刻取消剩余心跳与二段缓慢并移除缓慢（引擎生效期一直持续到第 10 秒结束，所以第 7~10 秒内死亡同样即时解除）
- 清除缓慢**只删等级与剩余时长都匹配引擎施加的那一条**，不会误清酗酒、孢子菇、旱冰等外部来源的缓慢
- King 自己也会被缓慢、也会收到消息
- 死亡后任何死因都在死亡地点额外掉落 1 把满耐久假枪（仅对局进行中；同 2 tick 内重复死亡回调去重，复活后再死可正常掉落）；游戏结束时死亡不掉

---

# 冰淇莉（ice_cream_li）

## 角色信息

- 角色 ID：`noellesroles:ice_cream_li`
- 中文名：`冰淇莉`
- 英文名：`ice_cream_li`
- 阵营：平民，与普通平民一同胜利
- 颜色：冰淇淋粉 `0xFFFFB6C1`
- 正常体力（`maxSprintTime(200)`）、正常心情（`MoodType.REAL`）、可看见金币（`canSeeCoin`）、占 1 个平民位（`occupiedRoleCount = 1`）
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
- 全部非致死；全部按 **I 级（amplifier 0）** 施加，不因重复食用叠等级
- 每次只获得 1 个，不是全部同时获得

## 吃下冰淇淋：额外小事件

每次吃冰淇淋额外触发 **1 次**，三选一：

| 概率 | 效果 | 显示 |
|---:|---|---|
| 50% | 获得 15 金币 | `你获得了15金币！` |
| 20% | 心情回复 15 点（内部 `addMood(0.15F)`，SRE 心情是 0..1） | `你心情不错` |
| 30% | 无实际效果 | `你感觉变得幸运了` |

- 每次吃冰淇淋只掷一次骰，三选一互斥；金币与心情都直接走 `SREPlayerShopComponent` / `SREPlayerMoodComponent`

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
- 正常体力（`maxSprintTime(200)`）、正常心情；可看见金币；占 1 个平民位；无主动技能
- 颜色：棉花白 `0xFFFFFFFF`
- 出生：最大 1 / 80% / 无人数门槛
- 专属商店：`noellesroles:cotton_lead`（栓绳），150 金币

## 栓绳

- 无耐久、无右键功能，仅左键攻击玩家时触发
- **手持时触及距离 +1 格**：用原版属性修饰符实现（`player.block_interaction_range` / `player.entity_interaction_range` 各 `+1`，槽位 `mainhand`），不含任何代码逻辑
- **非致死轻击**：伤害值 1.0，但目标生命值被钳制在 **≥1.0**，永远打不死；目标只剩 1 点血时先临时抬到 2 点以正常触发受伤事件（红闪 / 音效 / 击退 / `AFTER_DAMAGE`），结算后再钳回——不会因为吸收、抗性、护甲减伤让目标“被打反而回血”
- **无法攻击处于疯狂模式（psycho）的玩家**：不造成伤害、不给金币、不触发效果、不进入冷却
- 免疫状态直接放行：攻击者带 `SAFE_TIME` / `USED_BANED`、或目标带 `SAFE_TIME` 时，不造成伤害也不结算
- 大厅（`SRE.isLobby`）与对局未开始时同样只返回成功、不结算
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
- **不能捡起任何枪械**：普通左轮和警长手枪都不能捡（`setCanPickUpRevolver(false)`）
- 每 **5 秒**自动扫一次，发现禁用枪械立即丢到脚下：背包全部格子、**背包合成栏、光标手持物、以及收纳袋（bundle）内部**
- 禁枪清单 = `TMMItemTags.GUNS` 标签 + 普通左轮 + 德林加 + 警长手枪 + 巡警手枪 + 假枪

## 登场词条

登场时获得：

- **轻灵**（`stupid_express:feather`）：不与玩家碰撞、不会被玩家推动
- **鬼祟**（`noellesroles:sneaky`）：8 格内的杀手无法用直觉透视你

这两个词条会与随机词条叠加，在词条列表中可见；死亡或失去角色后仍保留，直到本局结束。

## 技能：冲刺

- 技能键：G
- 前置条件：存活、冒险模式、对局进行中、不是乘客、没有 `MOVE_BANED` / `USED_BANED`、当前不在冲刺中
- 只按水平朝向（yaw）冲刺，不受抬头/低头影响
- 距离 8 格、持续 **5 tick**，每 tick 分 **4 个子步**（每子步 0.4 格）逐段位移并发送位置包，不做服务端以外的客户端预测
- **不穿墙**：撞击方块会提前结束本次冲刺；遇到 0.25 / 0.5 格高的台阶会自动抬升越过
- 冲刺过程中与路径「扫掠包围盒（外扩 0.3 格）」相交的存活、冒险模式玩家都会计数；每人只计一次；包含队友，不包含自己
- 穿过 **2 名及以上**玩家时，本次冷却从 60 秒降为 30 秒（技能定义里写的是 60 秒，冲刺结束后的下一 tick 覆盖为 30 秒并提示）
- 纯位移：不造成伤害、不击退、不无敌，位移结束把速度归零
- 可以在空中使用
- 显示技能 HUD 与冷却；冲刺起点有 `PLAYER_ATTACK_SWEEP` 音效与 `SWEEP_ATTACK` 粒子，每 tick 有尘土粒子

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
- 阵营：杀手阵营（`killer()`）
- 职业色：`0x00A86B`（`new Color(0,168,107)`）；心情 `MoodType.FAKE`（假心情）；**无限体力**（`maxSprintTime = Integer.MAX_VALUE`）；**可见对局时间**；可使用直觉与夜视；可看见杀手同伙
- 刷新：沿用上游 `ModRoles.DREAM` 的默认值（`enableChance = -1` 不设概率上限、最大 1），**已从彩蛋角色改为正常杀手池刷新**（用 `NormalRole` 而非 `EggRole`，不受服务端“彩蛋开关”影响）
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

- 仅**更好的 Dream** 且处于**狂暴（巨幕面具）**时生效：主手钻石剑攻击力 7 → **12**（`BERSERK_SWORD_BONUS = 5.0`）。
- 伤害仍走原版钻石剑算法：蓄满力 **12**，蓄力曲线 `0.2 + t² × 0.8` 缩放，跳劈暴击 ×1.5（≈ 18）。
- 实现方式：不挂玩家属性修饰符，而是在 `DreamDiamondSwordItem.onServerAttack` **读取攻击力的那一刻**（`@WrapOperation` 包住 `getAttributeValue(ATTACK_DAMAGE)`）当场 +5 —— 因此没有“延迟移除”，也不会出现切武器串伤或轮询延迟。
- 非狂暴仍为原版 7。

## 重锤：狂暴期间的风暴 I

- **只有更好的 Dream 本人、且正处于狂暴**时，他物品栏里的重锤才会被补上**原版风暴 I**：购买巨幕面具进入狂暴时、狂暴期间买到重锤时**即时补**，另有每 20 tick（1 秒）的兜底扫描。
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
- 任务存在 **90 秒**后强制轮换（每 **20 tick** 检查一次 `currentTaskAge`）：
  - 清空当前任务、并列任务与场景任务，计时归零后立即触发刷新；
  - 新任务通过**等比缩放权重**排除刚被换下的任务（不破坏权重总和）；若候选池里只剩那一项，则保留原池，不会生成空任务；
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
  - **前置门槛**：该阵营本局**曾经**有过 ≥2 名存活成员；否则不触发（避免「本来就 1 个杀手」的对局开局几秒就亮词条）
  - 平民或警长持有：好人（平民 + 警长算同一阵营）存活只剩自己
  - 杀手持有：杀手阵营存活只剩自己
- 触发时：
  - 词条对持有者解锁（`YuaiRevealS2CPayload` → 客户端本地去掉隐藏标记）
  - 给**全场所有在线玩家**（含旁观者、跨维度）播放一遍 `雨爱`：**全局限一次**（`SOUND_PLAYED` 标记），雨爱转移后的新持有者只解锁词条、不再重播
- **死亡转移**（2026-12-13，同「诅咒」的 remove + add，全场仍只 1 个）：
  - 击杀者存在且其阵营能挂雨爱（平民 / 警长 / 杀手）→ 直接转给击杀者（队友误杀也照转）
  - 击杀者是中立 / 杀手中立、或根本没有击杀者（摔死、毒死等）→ 在**存活且能挂雨爱**的玩家里随机
  - 一个合法目标都没有 → 给存活的中立角色一人；连中立都没有 → 词条消失
  - 静默转移，不播雨爱音效；新持有者重新从「未揭示」开始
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
- 触发范围：**药水效果**对任何吃下它的 `ServerPlayer` 生效（含创造、非对局）；**额外小事件**与**上厕所计数**只在对局进行中、且吃的人不是创造模式时才触发（`IceCreamItem.finishUsingItem` 里的判断）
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

# 全局改动

> 本节收录与具体角色无关的全局行为（风弹、基础移速），以及依赖 / 构建 / 验证 / 说明等工程信息。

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

- Minecraft 1.21.1 / Fabric Loader ≥ 0.18.2 / Java 21 / Fabric API
- `habitrain_core` ≥ 2.0.26（与上游 `habitrain-core` README「接入依赖」给出的附属模组声明一致；本仓 `libs/` 仍为 2.0.25，按该版本 API 编译，实际安装 2.0.39 已验证可加载）
- `star_rail_express` ~4.3.0（同上，上游声明原文；4.4.0 / 5.0.0 不在范围内，换新版需另出 jar）
- 本地构建优先使用 `libs/` 内的 JAR（Scheme A）：`sre_local_version=4.3.0` / `core_local_version=2.0.25`；缺失时回退 Maven 的 `sre_version=5.0.0` / `core_version=2.1.2`。**当前代码按本地 4.3.0 / 2.0.25 的 API 编写**，未升级基线前不要删这两个 JAR。
- 词条与角色都注册进 SRE / harpy 的既有系统（`SREModifier`、habitrain v2 `RoleDefinition`），不需要额外的第三方依赖。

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

## 安全与风险审计（2026-12-10）

对成品 `fengliang-1.0.0.jar` 做过一次只读审计（解包 + 常量池解析 + 源码比对），结论留档：

- **恶意代码：未发现。** 全 jar 204 个 class 的常量池里，`java/net/*`（Socket / URL / HttpClient）、
  `FileOutputStream` / `FileWriter` / `java.nio.file.Files`、`Runtime` / `ProcessBuilder`、
  `System.exit` / `getenv`、`URLClassLoader` / `defineClass` / `loadLibrary`、
  `javax.crypto` / `MessageDigest` / `Base64` 的出现次数均为 **0**。
- **无夹带。** jar 内 204 个 class 与 `build/classes/java/main` 一一对应，无多余类、无嵌套 jar、无 native 库；
  资源仅 lang / models / textures / 一个合法 Vorbis `yuai.ogg`。
- **唯一的外部能力是 3 处反射**：`TrainVoicePlugin`（死亡语音频道）、`SpawnInfoConfig`（角色刷新配置）、
  `NoellesRolesConfig.gunTracerEffect`（枪火线开关）。三处均有 `try/catch` 降级，
  失败只影响对应功能，不影响服务端启动。
- **唯一的磁盘副作用**：`FengLiangMod.applySpawnFix()` 在 `SERVER_STARTED` 时若发现上游
  `SpawnInfoConfig` 存在 `maxEnabledPlayer/minEnabledPlayer == 0` 这类非法值，会改为 `-1`
  并调用上游 `save()` 落盘。**只在真的修了才写**（`if (repaired)`），不碰存档。

### 版本耦合（真正的危险点）

- 62 个 `@Mixin`（61 常驻 + 1 可选），`fengliang.mixins.json` 为 `required: true` /
  `defaultRequire: 1`，依赖 `star_rail_express ~4.3.0`、`habitrain_core >=2.0.26`。
- 上游只要改一个方法名或描述符，注入即失败 —— 表现为**服务端直接起不来**，不是功能降级。
  上公共服前务必锁死上游版本并先开测服验证；升级上游后崩溃，优先怀疑这里。
- 缓解措施：全仓 **0 个 `@Overwrite`、0 个 `@Redirect`**，统一用 MixinExtras 的
  `@WrapMethod` / `@WrapOperation`，把与其他附属模组的冲突面压到最小。

### 2026-12-10 防御性改动

- `PerformerActionExecutor.resolveTracerConfigReflection()`：反射失败由 `debug` 提为 `warn`，
  一次性输出，字段改名不再静默。
- `FengLiangMod`：`SpawnInfoConfig` 读取失败 / 落盘失败的日志提为 `warn`。
- `DeathChannelManager`：SVC 反射桥解析失败改为「仅首次 `warn`」（新增 `BRIDGE_WARNED`，
  停服时随 `BRIDGE` 一起重置），避免每秒重试刷屏。
- `MushroomPlantTracker`：两张名额表改用 `ConcurrentHashMap`，并补注释说明
  **断线时有意不清表**（否则重连可刷名额）；真正的释放点是实体 `remove()` 与 `clearAll()`。

## 验证状态

- 已完成：Gradle `clean build` 成功，jar 打包/重映射成功。
- 未执行：Minecraft 客户端/专用服实机验证。
- 如果 Fabric 报 mod id `noellesroles` 冲突，或 Core 拒绝 `noellesroles:*` 注册，按约定立即停工并反馈错误，不自行回退方案。

## 说明

- `fabric.mod.json` 的 mod id 按服务器要求使用 `noellesroles`；语言/资源放在 `assets/fengliang`，避免覆盖上游 `assets/noellesroles`。
- 修女**已不再平分金币**（原 `SREPlayerShopComponent` 平分 mixin 与 `SREMurderGameModeMixin` 的两个 `@Redirect` 均已删除）；现在只有任务金币转移：`RoleMethodDispatcherMixin` 在任务结算处回退修女本次入账，并给被祷告者 50 金币。
- 心情保护分两条路径拦截：`MoodDrainMixin` 压 `ModEffects.getMoodDrainMultiplier`（自然衰减），`SREPlayerMoodComponentMixin` 拦 `addMood` 负向增量与 `setMood` 的降低。
- 客户端硬校验：客户端必须安装本模组。本模组自己注册的按键只有 1 个（`TOGGLE_DEATH_CHANNEL`，**默认未绑定**，需玩家自行设置）；所有角色技能键都复用上游技能键与核心 Y 键。

---

---

## 2026-12-11 SRE 5.0.0 & HabiTrain Core 2.1.2 全面适配与真机客户端验收

- **工程与版本适配（`1.0.0` → `1.1.0`）**：
  - 升级依赖至 `star_rail_express 5.0.0`、`habitrain_core 2.1.2`、`cardinal-components-api 6.1.3` 与 `replayvoicechat 1.21.1-1.3.9`（新增 Modrinth Maven 仓库，移除硬编码 `G:/Git/JAVA21` 与根目录旧版 `fengliang-1.0.0.jar`，同步更新 `fabric.mod.json` 版本下界）。
- **Mixin 与上游 API 变更修复**：
  - 删除目标类已移除的废弃 `RoleIntroduceScreenShopTabsMixin`。
  - 将可选兼容 Mixin `ReplayVoiceGameModeMixin` 迁移至独立包 `com.fengliang.mixin_compat.replayvoicechat`，消除与主 Mixin 配置同包冲突。
  - 重构 `DreamBetterDreamMixin`：使用 `@WrapOperation` 统一接管 `DreamPlayerComponent` 的 `isActiveDream`、`activateMaskBerserk` 与 `onKillFeedback`，修复「更好的 Dream」购买 350 金币巨幕面具无法进入狂暴的致命 Bug。
  - 修复 `CowardGunCooldown`：移除已删除字段 `ModItems.VENGEANCE_DERRINGER` 硬引用，补齐 `TMMItems.REVOLVER` 0.5× 冷却缩放并改用 `BuiltInRegistries.ITEM.getOptional` 兼容可选枪械。
  - 加固 `GunShootPayloadMixin` 与 `KnifeStabPayloadMixin`：拒绝 `FakeKnifeItem` / `NinjaKnifeItem` 伪刀破皮套，补齐 `SAFE_TIME` / `USED_BANED` / `TIME_STOP` / 视线阻挡 / 4.25 格近战距离及 `ONCE_REVOLVER` 耐久扣除。
- **角色扩展 v2、3D 卷宗、HUD 与对局机制修复**：
  - 移除全部 12 个职业对 `.book(RoleBookContent.of(...))` 的破坏性覆盖，恢复 `AppleRoleArchiveScreen` 完整标准页签（简介 / 详述 / 商店 / 配装）；对「表演者」与「胆小鬼」改用 `RolePatch` `RoleBookPatch.append(...)` 非破坏性追加故事与联动章节。
  - 修复 `NunProvider`（花环）与 `KingProvider`（假枪）在 `HabiTrainCore.onInitialize` 早于 `Noellesroles.onInitialize` 注册时 `BuiltInRegistries.ITEM.get(...)` 返回 `Items.AIR` 导致开局缺失初始物品及卷宗缺失「配装」页签的初始化时序问题，改为直连 `ModItems.WREATH` 与 `ModItems.FAKE_REVOLVER`。
  - 为 `KingProvider` 补充 `RolePatch.occupiedRoleCount(IntPatch.set(0))`，确保开局快照编译后严格不占警长名额（`occupiedRoleCount == 0`）。
  - 将 `BetterDreamProvider` 升级为 `.sparseSlotKey(DreamPlayerComponent.KEY)`，补齐 `ModdedRoleRemoved` 退职状态清理，并统一 `canBeRandomed(false)`。
  - 修复 `CottonCarrierProvider` 在 SRE 对局击杀（`GameUtils.killPlayer` → `OnPlayerDeath`）下不触发原版 `AFTER_DEATH` 导致死亡不掉 10 朵棉花的 Bug，补齐 `OnPlayerDeath` 监听与 2-tick 死亡去重。
  - 适配新版 4 段背包选人条 `SeatBadgeKind.SELECTED`，并将修女 / 表演者 / 养菇人 / 旱冰运动员 4 个自定义右下角 HUD 抬升至 `54px`（打开屏幕时自动隐藏），修复非 2 的幂次贴图实现 `blocks.png-atlas` 零降级警告，中英双语键 100% 对齐。

---

## 2026-12-12 棉花搬运工：掉血不掉棉花的根因与修复

- **现象**：棉花搬运工的专属血条（`DreamHealthComponent`，与 Dream 同源）每次下降，脚下一朵棉花都不掉。
- **根因**：掉棉花原先只挂在 `ServerLivingEntityEvents.AFTER_DAMAGE` 上，而 SRE 对局里的刀/枪伤害直接扣虚拟血量，不走原版 `LivingEntity#hurt`，事件根本不触发。与 12-11「死亡不掉 10 朵」是同一类上游绕过原版事件的根因。
- **修复（`CottonCarrierProvider`）**：
  - 新增 `LAST_COTTON_HEALTH` 快照 + `syncCottonHealth(player)`，在已有的 `END_SERVER_TICK` 搬运工循环里逐 tick 对比 `DreamHealthComponent.baseHealth`，**少几点就在脚下补几朵棉花**（`Block.popResource`，掉落方式不变）。
  - 原版伤害路径不再直接掉棉花，改由同一处差值统一补发，避免同一次伤害掉两次；只有玩家拿不到虚拟血条（`maybeGet` 为空或 `baseHealth <= 0`）时才回退到旧行为直接掉 1 朵。
  - 首次观测只记基线；血量回升（脱战回复）只更新基线；单次差值 > 20 视为上游重置（换局/换职业），只更新快照不发棉花；玩家已死亡时交给死亡掉落的 10 朵，不再补发。
  - 快照在 `onAssigned` / `onLost` / `OnGameStarted` / `OnGameEnd` / 断线 / 停服全部清理，不跨局残留。
- **验证状态**：仅完成代码修改与编译，未实机验证（需要一局内用刀/枪确认「扣 1 点血 → 脚下掉 1 朵」）。

### 2026-12-12 编译基线回落到 4.3.0 / 2.0.25（反射兼容层）

- 背景：本机（及目标环境可用的本地 JAR）只有 `star_rail_express-4.3.0` + `habitrain_core-2.0.25`，缺 5.0.0/2.1.2，公网 Maven 与 GitHub Packages 均取不到，构建直接失败。
- 做法：新增 `CoreCompat`（公共包，只用反射，不引用任何 `net/minecraft/client` 类）与 `client/SeatStateCompat`（客户端包），把 3 处只存在于新版的 API 改成运行期反射：
  - `CommonClientHudRenderer.BOTTOM_RIGHT_HUD_LIFT`（SRE 5.0.0）→ 有则取真实值（54px 布局），无则退回 0（20px）。
  - `RoleCompatibilityProfile.Builder.sparseSlotKey`（core 2.1.2）/ `componentKey`（2.0.x）→ 两个名字都试。
  - `canBeRandomed(boolean)`（2.1.2 才有）→ 无此重载时保持默认（不随机），不会退化成「允许随机」。
  - `InventoryShopLayoutAccess.setCustomSeatState` + `CustomSeatState`/`SeatBadgeKind`（core 2.1.2）→ 旧核心静默跳过，仅失去表演者头像的席位徽标。
- 结果：同一份 jar 上升期在 4.3.0/2.0.25 下可编译、运行期在 5.0.0/2.1.x 下仍走真实抬升与徽标。
- 构建命令（本机）：`JAVA_HOME=G:/Git/JAVA21 ./gradlew build --no-daemon -Pcore_local_version=2.0.25 -Psre_local_version=4.3.0`，4 项回归测试全绿（tests=4 / failures=0），产物 `build/libs/fengliang-1.1.0.jar`，已覆盖仓库根 `fengliang.jar`。
- 注意：当时 `fabric.mod.json` 的依赖下界仍是 `habitrain_core >=2.1.2` / `starrailexpress >=5.0.0`，在 4.3.0/2.0.25 服务器上会被 Fabric 依赖解析直接挡掉；该问题已于 2026-12-13 修正，见下条。

### 2026-12-12 code-review 复查后的修补

- `CottonCarrierProvider.applyCottonHealthDamage`：改以上游 `baseHealth` 实际是否下降作为判定（原来是「调用过就算扣了」）。`hurt` 因免疫/已死亡没扣时回退到直接掉 1 朵，避免「这一下既没扣血也没棉花」。
- `CoreCompat`：HUD 抬升量改为懒解析 + 缓存（原来在静态初始化里 `Class.forName` 且会触发客户端类初始化，专用服加载本类时会白撞一次异常）；`Class.forName(..., false, loader)` 不再触发静态初始化；缺字段时只打一条 debug。
- `client.SeatStateCompat`：反射成员解析一次后缓存（原来 `renderWidget` 每帧都 `Class.forName` + `getMethods` + `getConstructor`），失败只告警一次，不刷屏。
- `PerformerPlayerWidget`：选中态未变化时不再重复走上游反射；`renderWidget` 复用 `isSelected()`；顺带修掉 `info` 为 null 时 `getSkin()` 的 NPE。
- `BetterDreamProvider.dreamCompatibility`：builder 转型改成 `instanceof` 兜底，上游换实现时不再在注册期抛 `ClassCastException`（原写法因模式变量作用域还编译不过，已改三元写法）。
- 构建：`build` 成功，4 项回归测试全绿；`build/libs/fengliang-1.1.0.jar` 已覆盖仓库根 `fengliang.jar`。
- 仍待确认：刀/枪这类只扣虚拟血量的伤害目前**只补棉花、不给速度**（`grantSpeed` 仍挂在原版 `AFTER_DAMAGE` 上），与「每次受到伤害获得速度 I」的描述不一致；要不要一起改等用户定。

### 2026-12-13 放宽 `fabric.mod.json` 依赖下界（修复整合包加载失败）

- 症状：客户端加载服主 AutoModpack 整合包（`play.simpfun.cn-20674`）时，Fabric 报
  `HARD_DEP_NO_CANDIDATE noellesroles 1.1.0 {depends habitrain_core @ [>=2.1.2]}` 与
  `{depends starrailexpress @ [>=5.0.0]}`，而整合包内实际是 `habitrain_core 2.0.39` + `starrailexpress 4.3.0`
  —— 依赖解析阶段直接失败，游戏起不来。
- 根因：字节码本身是旧基线（4.3.0 / 2.0.25）的，`CoreCompat` / `SeatStateCompat` 做反射降级，代码没有问题；
  只是 2026-12-11 那次「5.0.0 全面适配」把 `depends` 下界写进了 `fabric.mod.json`，回落编译基线时没同步改回来。
- 修法：`depends` 改为上游 `habitrain-core` README「接入依赖」给出的附属模组标准声明
  —— `"habitrain_core": ">=2.0.26"`、`"starrailexpress": "~4.3.0"`。未改任何 class、未改版本号。
- 字节码兼容性核对：把成品 jar 的全部常量池引用与 `libs/star_rail_express-4.3.0.jar` + `libs/habitrain_core-2.0.25.jar`
  做符号级比对，上游类缺失 **0 个**；被报「缺失成员」的 15 条全部是 `PuppeteerBodyEntity#method_xxx`
  这类继承自 MC 原版的方法（解析器不跟 MC 层，属误报）。结论：放宽下界不会引发 `NoClassDefFoundError` / `NoSuchMethodError`。
- 构建：`JAVA_HOME=G:/Git/JAVA21 ./gradlew build --no-daemon -Pcore_local_version=2.0.25 -Psre_local_version=4.3.0`
  → 4 项回归测试全绿（tests=4 / failures=0）；`copyRootJar` 因项目根目录里的 `.gradle` 锁文件被判为不可读而失败（Gradle 9.6 新行为），
  产物 `build/libs/fengliang.jar` 本身正常，已手工覆盖三处（见下）。
- 同步产物（四份 md5 一致 `ef0870424ce5de2f694012f226bdf57f`，948113 字节）：
  `mods/fengliang/build/libs/fengliang.jar`、`mods/fengliang/fengliang.jar`、`dist/fengliang-1.1.0.jar`、
  `G:/Git/列车/哈比列车角色接口v2接入包/新的开始/fengliang.jar`；改前的旧版各留 `.bak_20261213_2140`。
- 仍待确认：`starrailexpress ~4.3.0` 是上游文档原文，代价是同一份 jar **不能**用在 4.4.0 / 5.0.0 服务器上；
  若以后上游升版，需要按新基线重出 jar 或改成更宽的区间。

### 2026-12-13 棉花搬运工掉落修复 + 养菇人概率/孢子价格调整

- **棉花搬运工·受击掉棉花（`CottonCarrierProvider`）**：不再走虚拟血量判定，`AFTER_DAMAGE` 里只要没被格挡就直接掉 1 个棉花并叠速度；删掉 `applyCottonHealthDamage`（原版伤害不再扣虚拟血量，避免「打一下掉两朵」）。虚拟血条只留给 Dream 武器：它们直接扣 `DreamHealthComponent`、不触发原版受伤事件，由 tick 差值补等量棉花。
- **棉花搬运工·死亡掉 10 朵**：`handleCarrierDeath` 拆出 `dropDeathCotton`，`OnPlayerDeath` / `AFTER_DEATH` 之外再加 tick 兜底——搬运工一旦变成旁观者或死亡就直接结算 10 朵，不依赖上游死亡事件是否触发；去重仍是同一 tick 内只结一次（`LAST_DEATH_TICK`，阈值 2 tick）。
- **棉花搬运工·棉花右键**：去掉「必须是搬运工本人」的限制，任何存活玩家持棉花右键其他存活玩家都消耗 1 个、给对方 +3 金币（安全期 / 已使用禁用牌的效果拦截保留）。
- **养菇人·两段判定（`MushroomItems.randomMushroom`）**：第一次判定毒蘑菇 15%，蘑菇 3 格内有未腐尸体（`PlayerBodyEntity` 且 `!isCorrupted()`）时 +10 → 25%；没中再抽旧表，毒蘑菇已抽走，见手青 35 / 未知 30 / 孢子菇 30 按 35:30:30 归一（`random.nextInt(95)`）。加成只作用于第一次判定。右键采摘与杀手打碎成熟蘑菇两条路径都走同一逻辑，任何杀手阵营玩家都享受加成。
- **养菇人·孢子价格（`MushroomGrowerProvider.sporeEntry`）**：首购 100；用上游 `DynamicShopComponent` 打 25% 折扣（`setPercentDiscount(spore, 25)`）→ 之后 75，按玩家各自计数，每局随组件重置。商店界面显示 75 与 −25% 角标。
- **纯逻辑与测试**：`MushroomConstants.poisonChancePercent` / `secondTableRoll` 抽成纯函数；新增回归用例 `mushroomPoisonChanceAndOldTable`（15/25、旧表边界 34/35/64/65/94、95 越界、100→75 折扣）。
- **构建**：`JAVA_HOME=G:/Git/JAVA21 ./gradlew build --no-daemon -Pcore_local_version=2.0.25 -Psre_local_version=4.3.0`
  → 5 项回归测试全绿（tests=5 / failures=0）；`copyRootJar` 仍因 `.gradle` 锁文件失败（Gradle 9.6 老问题），已手工覆盖。
- **同步产物**（四份 md5 一致 `25addfaad21c676513014df1ec737b37`，951800 字节）：`build/libs/fengliang.jar`、`fengliang.jar`、`dist/fengliang-1.1.0.jar`、`G:/Git/列车/哈比列车角色接口v2接入包/新的开始/fengliang.jar`；改前旧版各留 `.bak_20261213_2211`。
- **未实机验证**：受击掉棉花 / 死亡掉 10 朵 / 右键送币 / 25% 概率 / 孢子 75 都需要开服跑一局确认；代码侧已用 tick 兜底覆盖「上游秒杀不走受伤事件」。未执行 git commit / push（等用户确认）。

### 2026-12-13 雨爱词条随死亡转移

- **规则**：`YuaiModifier.onHolderDeath` 挂在 `OnPlayerDeathWithKiller`（上游对每次玩家死亡都会触发，`killer` 可为 null），先判 `WorldModifierComponent.isModifier(victim, YUAI)`，再 `removeModifier(死者)` + `addModifier(接收者)`，与 `CursedComponent` 的转移写法一致，全场仍只有 1 个雨爱。
- **目标优先级**：① 击杀者存活且阵营为平民 / 警长 / 杀手 → 直接给击杀者（`1A`：击杀者是中立 / 杀手中立时不给他，改走随机；`6A`：队友误杀照转）；② 否则在存活且 `canHoldYuai` 的玩家里随机（`2A`）；③ 一个合法目标都没有 → 给存活的中立一人（`5B`）；④ 连中立都没有 → 词条消失。转移静默（`3A`），不播雨爱音效。
- **揭示状态**：接收者的 `TRIGGERED` 记录被清掉，重新从「未揭示」开始（`4A`）；死者的记录同时清理。
- **纯逻辑与测试**：`YuaiModifier.canHoldYuaiFlags(...)` 抽成纯函数（与 `MushroomConstants.isGoodTeamFlags` 同风格），新增用例 `yuaiTransferOnlyForGoodOrKillerFactions` 覆盖三种合法阵营与两种中立排除。
- **构建**：`JAVA_HOME=G:/Git/JAVA21 ./gradlew build --no-daemon -Pcore_local_version=2.0.25 -Psre_local_version=4.3.0` → 6 项回归测试全绿（tests=6 / failures=0）；`copyRootJar` 仍因 `.gradle` 锁文件失败，已手工覆盖。
- **同步产物**（四份 md5 一致 `78489ed8794cad23424456a14253503c`，953264 字节（合并上游 6e17c9f 后重出））：`build/libs/fengliang.jar`、`fengliang.jar`、`dist/fengliang-1.1.0.jar`、`G:/Git/列车/哈比列车角色接口v2接入包/新的开始/fengliang.jar`；改前旧版各留 `.bak_20261213_2237` / `.bak_20261213_2242`。
- **未实机验证**：转移链路需要一局内「雨爱持有者被杀 / 摔死」各测一次。
- **code-review 复查后补的 1 处**：`CottonCarrierProvider.onDamage` 增加 `player.getHealth() <= 0` 守卫——致命一击当场多掉 1 朵会让「只结算 10 朵」多算，命中致死时跳过单朵掉落，交给死亡结算。

### 2026-12-13 雨爱音效改为全局只播一次

- `YuaiModifier` 新增 `SOUND_PLAYED` 标记：`trigger()` 每次都发 `YuaiRevealS2CPayload` 解锁词条，但只有第一次触发才给全场下发音效包；之后（包括雨爱转移后的新持有者满足条件时）只解锁、不播音。标记随 `resetRoundState()` 在开局 / 初始化 / 结束 / 停服时清零。
- 构建：`JAVA_HOME=G:/Git/JAVA21 ./gradlew build --no-daemon -Pcore_local_version=2.0.25 -Psre_local_version=4.3.0` → 6 项回归测试全绿；产物 md5 `6794e77bdb758a8ac11def2ed65ea38d`，已覆盖四份。

### 2026-12-14 未知蘑菇改为「1 滤镜 + 1 语音 + 扣 san + 提示」

- **效果（`MushroomLacing.applyUnknown`）**：随机 1 个滤镜（10 选 1）+ 随机 1 个语音（16 个语音 + 原版 `weaving` 共 17 选 1），各 200 tick（10 秒）、amplifier 0。
- **滤镜池（2026-12-14 22:45 最终口径）**：13 个里排除「玩家隔离 / 时空恍惚 / 时停滤镜」，剩 10 个；`UNKNOWN_FILTER_IDS` / `UNKNOWN_VOICE_IDS` 只存 `ResourceLocation`，运行时经 `BuiltInRegistries.MOB_EFFECT` 解析，缺哪个跳哪个（换基线不会 NPE），解析结果懒缓存。
- **san（2C）**：只对 `MoodType.REAL` 的角色扣，`addMood(-0.10F)` = 10 点（与见手青 0.25F=25 点同单位）。
- **提示（1A）**：动作栏 `message.fengliang.mushroom.unknown_poisoned` → 中「你好像中毒了……」/ 英「You feel like you've been poisoned...」，中英键同时补齐（语言键对齐测试通过）。
- **盘丝说明**：按 4A 用原版 `minecraft:weaving`，与亡命徒文案里的「盘丝」同一效果；注意原版 weaving 的实际表现是「死亡时留下蜘蛛网」，本身**不含减速**——若你要的是减速羁绊，需要改成缓慢 I。
- **构建**：`JAVA_HOME=G:/Git/JAVA21 ./gradlew build --no-daemon -Pcore_local_version=2.0.25 -Psre_local_version=4.3.0` → 7 项回归测试全绿（新增 `unknownMushroomEffectPools`，校验 10/16 数量、排除项、无重复）；`copyRootJar` 仍因 `.gradle` 锁文件失败，已手工覆盖四份（md5 `2991e01deba21902a7c8f57d29826e95`，955129 字节）。
- **本轮同时带上**：雨爱音效全局只播一次（`SOUND_PLAYED`）。
- **产物说明（2026-12-14 22:00）**：远端 main 已把 `fabric.mod.json` 依赖下界改为 `starrailexpress >=5.0.0`（提交 `0afa625` / `8adef6b`），本地 `libs/` 只有 4.3.0/2.0.25，且 `habitrain_core:2.1.2` 无法从公共 Maven 解析，**因此这份源码在本地编不出来**；仓库内 `fengliang.jar` 仍是上游 `0afa625` 的 5.0.0 产物，本轮功能（未知蘑菇 / 雨爱音效）已在源码里，需在 5.0.0 + 2.1.2 环境重编一次才会进入 jar。

### 2026-12-14 未知蘑菇：滤镜池恢复全 13 个 + 文案改为「中幻觉」

- `UNKNOWN_FILTER_IDS` 加回 `player_isolation` / `time_rewind_daze` / `time_stop_filter`，共 13 个；语音池 16 + 原版盘丝不变；两者各 10 秒、等级 I。
- 提示改为「你好像中幻觉了，但是不致命……」（en：`You seem to be hallucinating... but it's not fatal...`），仍是动作栏；REAL 心情角色扣 10 点 san 不变。
- 测试 `unknownMushroomEffectPools` 改为断言 13/16、三个滤镜必须存在、无重复项；7 项全绿。
- 构建：`-Pcore_local_version=2.0.25 -Psre_local_version=4.3.0`（构建时临时把上游 `0afa625`/`8adef6b` 涉及的文件退回 `6e17c9f` 版本，编译后已原样还原；因此 jar 内 `fabric.mod.json` 仍声明 `~4.3.0`）。产物 md5 `76b5c0d813b67c92b159f1bc646534f2`，955208 字节，四份一致。

### 2026-12-14 未知蘑菇滤镜池最终定为 10 个

- 按用户最终选择，从 `UNKNOWN_FILTER_IDS` 去掉 `player_isolation`（玩家隔离）、`time_rewind_daze`（时空恍惚）、`time_stop_filter`（时停滤镜），随机池回到 10 个；其余不变（1 个语音含盘丝、各 10 秒、REAL 扣 10 san、动作栏「你好像中幻觉了，但是不致命……」）。
- 测试 `unknownMushroomEffectPools` 同步改回 10/16 并断言三者被排除；7 项全绿。
- 构建：`-Pcore_local_version=2.0.25 -Psre_local_version=4.3.0`（构建期间临时退还上游 5.0.0 相关文件，编后已还原）。产物 md5 `2d7303819e1f0e366500239bea51ae17`，955148 字节，四份一致。

### 2026-12-15 蘑菇成长改为 3 阶段 × 30 秒（90 秒 / 有尸体 45 秒）

- `MushroomConstants.STAGE_TICKS` 15s → **30s**，`MAX_STAGE` 2 → **3**：阶段 0（不可见）→ 1（小号红蘑菇）→ 2（红蘑菇）→ 3（绯红菌成熟）。
- `MushroomRenderer`：阶段 0 不渲染；阶段 1 用 0.6 倍缩放渲染红蘑菇（底部贴地、居中）；阶段 2 常规红蘑菇；阶段 3 绯红菌。
- 尸体加速 `GrowingMushroomEntity`：附近 3 格内有未腐尸体就全程 ×2 生长（不再每阶段提前消耗），**成熟时**吸走 1 具并 `setCorrupted(true)` 变骷髅 → 一具尸体即可 **45 秒**成熟；枯萎/骷髅不加速。
- 构建：`JAVA_HOME=G:/Git/JAVA21 ./gradlew build --no-daemon -Pcore_local_version=2.0.25 -Psre_local_version=4.3.0`（临时退还 5.0.0 相关文件，编完已还原）→ 7 项测试全绿；产物 md5 `438f7477d3d5713f371d1d2751c91ef9`（955136 字节），四份一致，旧版各留 `.bak_20261215_1245`。

### 2026-12-15 清洁工资助：收款人动作栏提示 + 魔术师纳入资助

- `CleanerProvider.rewardKillerTeam`：每位实际到账的收款人 `shop.addToBalance(15)` 后立即 `target.displayClientMessage(Component.translatable("message.fengliang.cleaner.funded"), true)`（动作栏，与 King 提示同款）。
- 收款人判定抽成 `receivesCleanerFundingFlags(killerTeam, magician)`：`killerTeam || magician`——迷失杀手本来 `isKillerTeam()=true` 直接覆盖；魔术师（`isInnocent=true, canUseKiller=false`）按用户口径额外 +15 并同样提示；其余规则、金额与触发条件不变。
- 语言键：中 `message.fengliang.cleaner.funded` =「你收到了来自清洁工的资助」，英 `You received funding from the Cleaner`。
- 测试：新增 `cleanerFundingCoversKillerTeamAndMagician`（四种标志组合 + 中英语言键）；8 项回归测试全绿。
- 构建：`JAVA_HOME=G:/Git/JAVA21 ./gradlew build --no-daemon -Pcore_local_version=2.0.25 -Psre_local_version=4.3.0`（临时退还 5.0.0 相关文件，编完已还原）→ 合并远端 `2f39bc5`（Better Dream 音频 / HUD / 角色标签适配）后重出：产物 md5 `15d3fd629167ffd8d35ead55459efe55`（954190 字节），四份一致，旧版各留 `.bak_20261216_2352` / `.bak_20261216_2354`。

### 2026-12-21 棉花统一命名 + 表演者皮套刀击受击反馈

- **棉花统一命名（用户选定：文本 + 物品名）**：
  - `CottonCarrierProvider` 新增 `COTTON_ITEM_NAME_KEY = "item.fengliang.cotton"` 与 `cottonStack(int)`，受击掉落、虚拟血量差值补发、死亡 10 朵、蹲下获得四处产出的白色染料堆叠统一写入 `DataComponents.ITEM_NAME`（显示名「棉花」/ `Cotton`），底层物品仍是 `Items.WHITE_DYE`；右键送币仍接受任意白色染料。
  - 中英语言文件补 `item.fengliang.cotton`，并把 `role.fengliang.cotton_carrier.*` / `book.fengliang.cotton_carrier.*` / `info.screen.roleid.cotton_carrier*` 中「白色染料 / white dye」全部改为「棉花 / cotton」；README 同步改词。
  - 回归测试新增 `cottonCarrierNamingIsConsistent`（中英物品名 + 角色相关键不得再出现白色染料）。
- **表演者皮套持刀左键反馈（用户选定：原版受击事件包）**：`PerformerActionExecutor.performMelee` 刀分支命中后调用 `ServerLevel.broadcastDamageEvent(target, owner.damageSources().playerAttack(owner))`，由原版客户端 `handleDamageEvent` 触发红色闪红并播放原版玩家受击音效；不调用 `hurt`，伤害/击杀/击退与原有 `PLAYER_ATTACK_STRONG` 音效不变。
- **验证**：9 项回归测试全绿（tests=9 / failures=0 / errors=0）。
- **构建**：`JAVA_HOME=G:/Git/JAVA21 ./gradlew build --no-daemon -x copyRootJar -Pcore_local_version=2.0.25 -Psre_local_version=4.3.0`（临时退还 5.0.0 相关文件：`FengLiangClient`、`HudMoodTintMixin`、`CleanerProvider` 两处 `getPurchaseCooldownTicks` 覆盖、`fabric.mod.json` 依赖下界 `~4.3.0`，编完已原样还原）→ 产物 md5 `8ef06922633eb9925436977770718090`（953753 字节）。
- **同步产物**：`build/libs/fengliang.jar`、`fengliang.jar`、`dist/fengliang-1.1.0.jar`、`G:/Git/列车/哈比列车角色接口v2接入包/新的开始/fengliang.jar` 四份 md5 一致；改前旧版各留 `.bak_20261221_2340`。
- **未实机验证**：需进游戏确认背包掉落物显示「棉花」、皮套持刀左键命中出现红闪与受击音效。
