# Thaumic Energistics CE 2.7.6.10 · Beta

## English

# 🚨 **IF I EVER SWEAR AGAIN, MAY A FLUX RIFT OPEN IN MY BED AND MY COFFEE MUG FILL WITH FLUX GOO!** 🚨

### Fixed

- Fix JEI partially filling arcane crafting terminals when required ingredients are only in the offhand or equipment slots.
- Fix the Wireless Arcane Crafting Terminal closing when the quantum link drops with AE2WTLib installed on Minecraft 26.1.2.
- Fix arcane crafting terminals refilling ingredients from a previous JEI recipe after clearing the grid or transferring another recipe.
- Fix missing aspects on AE2 and installed addon items when other AE2 addons are absent (#22).
- Fix the Distillation Encoder selecting the wrong aspect after scrolling.
- Fix stale results in the ME Arcane Crafting Terminal and Wireless Arcane Crafting Terminal when a full inventory causes the output to drop.
- Fix arcane crafting terminals retaining the previous crafting error after disconnecting.
- Fix the Wireless Essentia Terminal allowing transfers through a stale menu after losing its connection.
- Fix delayed quantum connection updates after power use in the Wireless Arcane Crafting Terminal and Wireless Essentia Terminal.
- Fix the Arcane Assembly Chamber charging twice for crystals supplied by AE2.
- Fix duplicate output when reloading an Arcane Assembly Chamber after partial delivery.
- Fix the ME Storage Bus losing buffered essentia on reload after a failed return.
- Fix the Golem Wireless Backpack losing custom data when removed or dropped.
- Fix equipping a golem consuming held items in Creative mode.

### Changed

- Dismantling devices such as the Alchemy Provider and ME Pattern Provider returns buffered essentia to the AE2 network. Any remainder, including all essentia when offline, becomes flux instead of dropping as phials.

### Adjusted

- Shift-clicking a Vis Connection Card in an arcane crafting terminal installs it in an available upgrade slot. If none accepts it, the card stays in the inventory.

## 中文

### 修复

- 修复部分材料仅在副手或装备栏时，JEI仍向奥术合成终端填入其余材料的问题。
- 修复26.1.2安装AE2WTLib时，量子连接中断导致无线奥术合成终端自动关闭的问题。
- 修复奥术合成终端清空合成栏或切换JEI配方后仍可能自动填入旧配方材料的问题。
- 修复缺少部分AE2附属时，AE2及已安装附属的物品丢失要素的问题（#22）。
- 修复蒸馏编码台滚动列表后可能选错要素的问题。
- 修复ME奥术合成终端和无线奥术合成终端在背包已满、产物掉落后仍显示旧结果的问题。
- 修复奥术合成终端断网后仍显示上次合成失败原因的问题。
- 修复无线源质终端断开连接后仍可能通过旧界面存取源质的问题。
- 修复无线奥术合成终端和无线源质终端耗电后未及时更新量子连接状态的问题。
- 修复奥术装配室可能重复扣除AE2已提供的水晶的问题。
- 修复奥术装配室部分交付后重新读档可能重复交付产物的问题。
- 修复ME存储总线回存失败后重新读档可能丢失暂存源质的问题。
- 修复取下或掉落傀儡无线背包时丢失自定义数据的问题。
- 修复创造模式下给傀儡装备物品仍会消耗手中物品的问题。

### 更改

- 拆除炼金供应器、ME样板供应器等设备时，缓存源质优先回存AE2网络。未联网或网络无法接收的部分转化为咒波，不再掉落安瓿。

### 调整

- 在奥术合成终端按住Shift左键点击背包中的魔力访问卡时，优先装入可用升级槽。没有可用槽位时，卡留在背包中。

# 🚨 **I SWEAR ON MY 30 YEARS OF BEING SINGLE — THIS VERSION IS STABLE TAT** 🚨

# Thaumic Energistics CE 2.7.6.9 / Minecraft 26.1.2 / NeoForge

## English

### Changes

- The Distillation Encoder no longer stops at six aspects. When an item has more, the aspect column shows six rows at a time with a scrollbar on its right; scroll with the mouse wheel or drag the scrollbar. Undiscovered aspects stay hidden until you scan them.
- Expanded item aspect data: existing items now carry up to nine aspect types where appropriate, and more than 1,000 AE2 and addon items now have aspect compositions, assigned by item type (storage, processors, crystals, dusts, and so on).
- Advancement descriptions now break across lines for easier reading.

## 中文

### 改动

- 蒸馏编码器不再只显示六种要素。物品要素超过六种时，要素列表一次显示六行，右侧带滚动条；可以用滚轮滚动或拖动滚动条。未发现的要素仍会保持隐藏，直到你扫描过它。
- 扩充物品要素数据：现有物品按需补到了最多九种要素，AE2 及附属模组中超过 1000 件物品也按类别（存储、处理器、水晶、粉末等）补上了要素组成。
- 进度描述加了换行，读起来更方便。

# Thaumic Energistics CE 2.7.6.8 / Minecraft 26.1.2 / NeoForge

## English

### Fixes

- The Arcane Assembly Chamber's Vis bars now use the upgraded capacity after a Vis Connection Card is installed. The client always assumed 50 per aspect, so the bars still looked full at 50/50; with the card each aspect holds 128 points (768 total).
- When chunk Vis cannot be split evenly across the six aspects, the leftover points (fewer than six) now go to random aspects and stay in the saved Vis buffer instead of always going to the first aspects.
- The Arcane Assembly Chamber now uses Vis left in its primal reserves (from a Vis Relay Interface or relay) to pay a recipe's plain Vis cost first. Chunk Vis only covers what the relay and reserves cannot supply, so the chamber no longer drains extra chunk aura for recipes the relay already covers.
- Corrected in-game names and wording: the Thaumic Processor and Thaumic Circuit Board no longer have an extra "Crystal" in Chinese; recipe crystals are called "vis crystals"; the Vis Connection Card and Golem Wireless Backpack use one name throughout; primal and compound aspects use the standard terms; Vis bar tooltips now show current/max values instead of a single number.
- Added the missing Chinese translations for the six Vis bar tooltips.

### Changes

- The mod id is now `thaumicenergisticsce` (no underscore). Old saves keep working: registry aliases map every old block, item and other registry id to its new name, player research and knowledge points are moved to the new research category, and the old server config is copied over.
- Added an advancement tree covering crystals, the Thaumic Processor, the machines, storage, the wireless network and the Box of Probability.
- Fixed the Jade tooltip box being stretched past its edge by the mod name after AE2 replaces the name line.

## 中文

### 修复

- 奥术装配室装上魔力访问卡后，Vis 进度条会按提高后的容量显示。之前客户端一直按每种 50 点计算，所以装卡后看起来还是 50/50；装卡后每种上限是 128 点，合计 768 点。
- 六种要素均分区块 Vis 时分不尽的余数（不足 6 点）现在会随机分给几种要素，并保存在已存的 Vis 缓冲里，不再总是给靠前的要素。
- 奥术装配室会先用魔力中继接口或魔力中继存进六要素缓冲的富余 Vis 抵扣配方本身的 Vis 消耗；中继和缓冲补不上的部分才从区块 Vis 取用，不再为中继已经覆盖的配方额外抽区块灵气。
- 修正多处游戏内名称：神秘处理器、神秘电路板不再多出「水晶」；配方里的水晶统一叫「魔力水晶碎片」；魔力访问卡、傀儡无线背包的名字前后一致；元始和复合要素使用标准叫法；Vis 进度条提示改为显示当前值/上限。
- 补上六条 Vis 进度条提示缺失的中文翻译。

### 改动

- 模组 id 改为 `thaumicenergisticsce`（去掉下划线）。旧存档仍能继续用：注册表别名会把所有旧方块、物品等注册名映射到新名字，玩家的研究和知识点会迁到新的研究分类，旧的服务器配置也会复制过来。
- 新增一套进度，覆盖水晶、神秘处理器、各类机器、存储、无线网络和概率之箱。
- 修复 AE2 替换模组名后，Jade 提示框被模组名撑出去的问题。

# Thaumic Energistics CE 2.7.6.7 / Minecraft 26.1.2 / NeoForge

## English

### Fixes

- Shift-clicking the Vis Connection Card or the Essentia Access Card in an ME Arcane Crafting Terminal or an ME Essentia Terminal now puts it in an upgrade slot first instead of sending it straight to ME storage. With storage on the subnet, the card could end up in the network and look like it had vanished.
- The Thaumic Processor recipes for the AE2 Lightning Tech Overload Processing Factory and the ExtendedAE Crystal Assembler listed the wrong ingredients (a redstone block and redstone dust). They now use Salis Mundus: 36 for the Overload Processing Factory and 4 for the Crystal Assembler.

### Changes

- Knowledge Core tooltips now show the stored pattern outputs as a 7-column icon grid instead of one text line per pattern. Holding Shift over a pattern in the Arcane Assembly Chamber shows the item's tooltip with a separate Vis line and crystal icons.
- Jade on the Arcane Assembly Chamber lists the products of the stored patterns instead of the installed Knowledge Core.

## 中文

### 修复

- 在 ME奥术合成终端和 ME源质终端里，Shift 点击魔力访问卡或源质访问卡现在会先放进升级槽，不再直接送进 ME 存储。子网接回主网存储时，卡会被存进网络里，看起来就像凭空消失。
- AE2 闪电科技的过载处理工厂和 ExtendedAE 的水晶装配器里，神秘水晶处理器的配方材料写错了（写成了红石块和红石粉），现已改成世界盐：过载处理工厂需要 36 个，水晶装配器需要 4 个。

### 改动

- 知识核心的提示改为 7 列产物图标网格，不再每个样板占一行文字。奥术装配室里按住 Shift 查看样板时，提示会显示完整物品说明，并单独列出 Vis 消耗和水晶图标。
- 奥术装配室的 Jade 提示改为显示已存样板的产物，不再显示装着的知识核心。

# Thaumic Energistics CE 2.7.6.6 / Minecraft 26.1.2 / NeoForge

## English

### Added

- Added 12 GuideME pages covering research notes, cell partitions, wireless terminals, redstone control, power, Vis relays, arcane assembly, infusion golems and more. The Thaumonomicon now opens the relevant device guide directly. Links to AE2 explain channels, storage, power and autocrafting.
- **GuideME.** Open Thaumic Energistics CE from the AE2 guide sidebar for links to storage, buses, arcane crafting, infusion and the full guide. Links between the two guides now open directly on the client without running commands.
- **Golem infusion.** Right-click your golem with a wand or Goggles of Revealing to equip it. Fit the wand with the Focus of the AE Wrench. While the central pedestal holds an item, a golem wearing goggles checks with a nearby online Occult Monitor holding a Thaumonomicon once a second. It approaches the Runic Matrix when the ingredients and essentia are ready. With neither goggles nor a monitor, it studies the matrix, glances at its wand and occasionally gives the matrix a tap. A linked Golem Wireless Backpack sends the finished item to ME storage. Sneak-right-click with an empty hand to pick up the golem and drop its equipment.
- **Vis Connection Card.** Install it in a wired or wireless Arcane Crafting Terminal or an Arcane Assembly Chamber to draw Vis from a 3×3 area of loaded chunks. Wired terminals and chambers use their own chunk as the center. Wireless terminals use the player’s current chunk.
- **Occult Monitor.** Click a matrix with a wand to show its recipe on monitors within 12 blocks, including across chunk borders. The panel shows the center ingredient, the result icon and name, and the ingredients on the surrounding pedestals. Identical pedestal ingredients share one icon and show how many are ready, such as 1/2. The number of icons per row is configurable and defaults to four. Missing ingredients and essentia quantities appear in red. If the center ingredient has no infusion recipe, the monitor shows an amber warning. The report tracks pedestal ingredients and available essentia, resumes after rejoining the world, and returns to the idle bubble when the infusion ends.
- Sneak-left-click now unbinds both the Wireless Arcane Crafting Terminal and the Wireless Essentia Terminal, including their AE2 wireless links.
- **MEGA Cells compatibility.** Added 1M, 4M, 16M, 64M, and 256M essentia storage cells, along with their components and advanced casing.
- Sneak-right-click an empty essentia storage cell to recover the casing, component, and installed upgrade cards. You can also upgrade a cell at a crafting table without losing its essentia, filters, or installed cards. (#21)

### Fixed

- Golems holding a wand with the Focus of the AE Wrench now look at their wand and turn their head while idle, even with Goggles of Revealing or an Occult Monitor nearby.
- Jade now shows the Arcane Assembly Chamber's primal buffer, nearby aura and per-recipe vis limit separately.
- Fixed an error in the message shown when the network runs out of essentia during filling.
- Fixed a ghost phial or jar appearing on the cursor when closing an Essentia Terminal immediately after filling a stack. This also affected the wireless terminal.
- Fixed the Essentia Terminal losing filled phials and jars when the creative inventory was full. Single containers now fill in place.
- Fixed wand-wielding golems repeatedly turning away from the Runic Matrix or snapping their heads from side to side.
- Fixed stray paragraph markers in the Simplified Chinese Thaumonomicon entries for essentia storage and advanced crystal growth.
- Added missing Traditional Chinese and Russian translations for Occult Monitor readings, JEI crafting requests and ECO Essentia Storage Matrices.
- The Focus of the AE Wrench shows its spell in JEI and comes out of the Arcane Workbench already inscribed.
- Ordinary AE2 terminals hide the Essentia filter option when essentia visibility is restricted.
- **Essentia Terminal.** Emptying phials and jars into ME returns every empty container to the player, including when the network only has essentia storage.
- Recipe transfer now counts the actual quantity available for each ingredient. The same stock cannot satisfy multiple slots, and ingredients that fit several slots are reserved for slots with no other source. (#14, #15)
- After Ctrl-clicking to request missing ingredients, the same Arcane Crafting Terminal can pull the completed ingredients from ME and fill the required Vis crystals. It first checks that the ingredients will still form the requested recipe in the current grid.
- ME restocking returns ingredients to the crafting grid after a regular craft. Arcane recipes consume the ingredients in the grid and leave matching stock in ME untouched. (#14)
- **Vis Connection Card.** Wands in an Arcane Crafting Terminal recharge with Vis from the bound P2P output at no AE cost. The input cannot recharge a wand.
- **ME Essentia Level Emitter.** Keeps its configured aspect after saving and reopening the world. Changes to its redstone threshold are saved too. (#20)
- **Essentia buses.** Returning undelivered essentia also refunds its energy cost. Energy the network cannot accept is kept for another attempt and survives a world save.
- **Advanced AE and ExtendedAE.** Fixed essentia filtering and transfer with an Essentia Access Card in Advanced AE's Advanced IO Bus and Stock Export Bus and in ExtendedAE's Extended Import Bus and Extended Export Bus.
- **Alchemy Provider and Wireless Receiver.** The provider retains outstanding energy refunds when ME can only take back part of the charge. Unlinking, relinking, or removing a receiver returns undelivered essentia to its original network when possible. Any excess drops in phials beside the receiver.
- **Infusion Provider.** If stock changes between a simulated and an actual withdrawal, the provider returns what it extracted. Essentia that ME cannot take back drops in phials beside the provider.
- **Arcane Assembly Chamber.** Pauses when there is insufficient power, so a stalled craft does not keep draining energy. Reloading the chunk resumes the craft from its saved progress. The chamber only offers patterns to ME if their Vis cost after equipment discounts fits within its current limit.
- **Occult Monitor.** The idle bubble shows the stability value and tier of the nearest matrix. The bubble shows essentia icons even for aspects the player has yet to discover. Fixed premature clipping when looking up at the panel. The opaque panel covers clouds and fluids behind it. Jade uses the same risk and stability readouts as the bubble. During infusion, missing ingredients and the amount of essentia still needed are marked in red. Essentia drawn so far is shown separately. When an infusion completes, each online monitor watching that matrix emits a strength-15 redstone pulse for 10 game ticks.
- Only the owner can recover a wireless backpack when picking up a golem. A golem that dies drops its backpack and installed facade, and the backpack keeps its link. The backpack now gives Store seals time to pick up the next task and lets golems finish Provide and Stock deliveries before depositing their cargo in ME.
- The Distillation Encoder keeps each player's aspect selection in their own menu, so multiple players can use the same encoder without changing each other's selection.
- The Essentia Cell Workbench refreshes its filters immediately after setting them from the cell's contents or clearing them.
- With substitutions disabled, the Knowledge Inscriber records the actual ingredient placed in each slot.
- Replacing the upper half of a Box of Probability also removes its base. If only part of a reward fits in the inventory, the remainder drops at the player's feet.

### Adjusted

- **Arcane Assembly Chamber.** The fifth upgrade slot lets you install four Acceleration Cards alongside a Vis Connection Card. Jade shows available chunk Vis up to the per-craft limit. It also shows how much Vis is missing, which aspect the chamber is waiting for from a relay, or which aspect exceeds its tank capacity. A Vis Connection Card raises the per-craft limit from 300 to 2700 Vis after armour discounts. Each of the six primal tanks holds 128 instead of 50. Each primal crystal costs 2 points of its own aspect, so the chamber can substitute up to 25 crystals of each type without a card or 64 with one. Recipes that exceed a tank's capacity stay off the crafting list. Removing the card locks the excess in the chamber until a card is installed again.
- Fully grown Thaumic Crystal Clusters now drop 4 crystals, plus up to 1 extra per level of Fortune, just like Certus Quartz Clusters in AE2. Silk Touch still drops the cluster itself.
- The Focus of the AE Wrench now has a Certus Quartz texture when mounted on a wand. Rotating or dismantling a device briefly lights up two corners of the targeted face.
- **Occult Monitor.** The bubble is visible from up to 10 blocks away and sits half a block lower. It has more room between the recipe, risk, pedestal ingredients, and essentia. Item and block icons use Minecraft’s inventory models. The risk line shows the recipe’s Thaumaturge JEI rating. The stability line shows the matrix’s current value and tier, such as 25.0 (Very Stable).
- The JEI transfer button uses AE2's colors and tooltip for craftable ingredients, and shows how many slots still need materials. (#21)
- **Essentia Vibration Chamber.** Pauses when its buffer cannot fit one tick of output and resumes the same burn as soon as there is room for exactly one tick.

### Changed

- Solve research notes at the Research Table to unlock machines and terminals. Notes come in three sizes, with random gaps and two to seven fixed aspects to connect. Storage cell upgrades and the Focus of the AE Wrench still cost aspects directly.
- The Arcane Assembly Chamber now waits for the relay to replenish each aspect it supplies. Each point of chunk Vis fills one point of a single missing aspect. For example, if the relay supplies Water and Fire, only the other four primals draw on local aura.
- Infusion draws essentia from nearby jars and reservoirs first, then uses Infusion Providers to cover the remainder. The monitor counts those sources in the same order.
- Craft standard and void essentia cell housings at an Arcane Workbench for 5 and 30 Vis respectively. Crafting a complete cell directly from raw materials costs the same amount.
- The Inscriber uses Salis Mundus to make a Mystic Processor.
- **Vis Connection Card.** New bindings record the P2P frequency and prefer the output you clicked when it is still available. If that output is unavailable, the card looks for an active output on the same frequency in the same ME network. Cards bound in earlier versions continue to use their saved output without rebinding. (#21)
- Essentia storage cells and components use AE2's tier-first naming. Essentia names use Thaumaturge's translations. (#21)

### Other

- Reworked the Simplified Chinese research notes and all 23 GuideME tutorials in English, Russian, Simplified Chinese and Traditional Chinese. The guides cover filling phials, measuring distillation yields before encoding a pattern, and supplying an infusion altar. Updated the English, Traditional Chinese and Russian notes on vis, wand charging and arcane crafting.
- Thaumic Upgrade Templates can appear in vanilla archaeology. When a loot roll already contains multiple items, it keeps those items alongside the template.

## 中文

### 新增

- GuideME新增12篇教程，介绍研究笔记的解法、元件分区、无线终端、红石补货、源质发电、魔力中继、奥术装配和傀儡注魔等。可从魔导手册直接打开对应设备的教程，也可从教程跳转至AE2指南查看频道、存储、供电和自动合成的说明。
- **GuideME。** 从AE2指南侧栏打开「神秘能源CE」，可以直达入门、总线、奥术合成、注魔供料或完整目录。英文、俄文和简繁中文教程里也能直接打开AE2的供电、频道和自动合成等章节。
- **傀儡注魔。** 手持法杖或揭示之护目镜右键自己的傀儡即可装备。给法杖装上AE扳手核心后，只要中心基座上放着物品，戴着护目镜的傀儡就会每秒向附近装有魔导手册的在线蕴魔观测器询问一次。原料和源质备齐后，它才会走近符文矩阵发起注魔。没戴护目镜，周围也没有观测器时，它会盯着矩阵发呆，低头看看手里的法杖，偶尔试着点一下矩阵。背上已绑定的傀儡无线背包后，傀儡会将注魔产物存入ME网络。空手潜行右键收起傀儡时，装备会一并掉落。
- **魔力访问卡。** 方块奥术合成终端、无线奥术合成终端和奥术装配室装卡后，可以使用周围3×3范围内已加载区块的Vis。方块终端和装配室以自身所在区块为中心，无线终端以玩家当前所在区块为中心。
- **蕴魔观测器。** 用法杖点击矩阵后，半径12格内的观测器会显示该矩阵的配方，支持跨区块。面板显示中心原料、产物图标及名称和周边基座原料，相同的周边基座原料合用一个图标，显示已备数量和总数，例如1/2。默认每行4个图标，列数可调。缺少的原料和未凑齐的源质数量以红色显示。中心原料找不到注魔配方时会显示橙色提示。面板实时更新基座原料与可用源质，重进存档后继续显示，仪式结束后回到待机气泡。
- 无线奥术合成终端和无线源质终端现在都能通过潜行左键解除绑定，同时清除AE2的无线链接。
- **MEGA Cells联动。** 新增1M、4M、16M、64M、256M源质存储元件，以及对应的存储组件和高级外壳。
- 潜行右键空的源质存储元件可取回外壳、组件和已安装的升级卡。也可以在工作台升级元件，保留其中的源质、分区和升级卡。（#21）

### 修复

- 修复了傀儡戴上揭示之护目镜或靠近蕴魔观测器后，待机时不再抬手看法杖、转头张望的问题。
- Jade现在会分别显示奥术装配室的元始要素缓存、周边灵气和单次合成的魔力上限。
- 修复了装填途中网络源质耗尽时，缺货提示可能报错的问题。
- 修复了整组装填后立即关闭ME源质终端或无线源质终端时，光标上偶尔会多显示1个安瓿或罐子的问题。
- 修复了创造模式下背包已满时，在源质终端左键装填会吞掉安瓿或罐子的问题。单个容器现在会原位装填。
- 修复了持杖傀儡注视符文矩阵时频繁看向别处、脑袋左右抽动的问题。
- 修复简中魔导手册里「数字化源质」和「高级水晶培育」换段时显示多余字符的问题。
- 补齐蕴魔观测器、JEI缺料合成提示和ECO源质存储矩阵缺少的繁体中文与俄文翻译。
- 修复AE扳手核心在JEI配方和奥术工作台成品上显示「未刻印法术」的问题。
- 限制源质可见性时，普通AE2终端会隐藏源质筛选选项。
- **源质终端。** 将安瓿或罐子中的源质倒进ME后，会完整返还空容器。网络只装源质存储元件时也能取回空安瓿和空罐子。
- 奥术合成终端转移配方时，会按材料的实际可用数量判断缺料。同一份库存不会被重复算给多个格位，能用在多个格位的材料会优先留给没有其他来源的格位。（#14、#15）
- 用`Ctrl`点击请求合成缺少的材料后，返回同一台奥术合成终端时会从ME补入做好的材料，再补齐配方需要的魔力水晶。终端会先检查补料后的网格能否组成原配方。
- 普通配方从ME取出的补料会放回合成格。奥术配方只消耗合成格里的材料，ME中备有同种材料时也不会重复扣除。（#14）
- **魔力访问卡。** 奥术合成终端里的法杖通过绑定的P2P输出端回充Vis，回充不消耗AE。输入端不能给法杖回充。
- **ME源质发信器。** 保存并重新进入世界后，保留所选要素。修改红石阈值后也会保存新设定。（#20）
- **源质总线。** 退回未送达的源质时同步返还电费。网络暂时收不下的电费会留下来，保存世界后仍可继续退还。
- **Advanced AE和ExtendedAE。** 修复源质访问卡联动。Advanced AE的进阶输入输出总线、库存输出总线，以及ExtendedAE的扩展输入总线、扩展输出总线，装卡后可正常筛选和搬运源质。
- **炼金供应器与炼金无线接收器。** ME只能收回部分电费时，供应器保留剩余退款。接收器解绑、改绑或拆除时，未送达的源质会尝试退回原网络，退不回的部分会装入源质瓶，掉在接收器旁。
- **注魔供应器。** 模拟抽取和实际抽取之间库存发生变化时，退回已抽出的源质。ME收不下的余量会装入源质瓶，掉在供应器旁。
- **奥术装配室。** 供电不足时先暂停，避免机器不推进合成却持续扣电。重新加载区块时会按保存的进度继续合成。计算装备折扣后仍超过当前上限的样板不会出现在ME的可合成列表里。
- **蕴魔观测器。** 待机气泡显示最近一座符文矩阵的稳定度数值和档位。气泡会显示尚未发现的要素图标。修复抬头时气泡提前消失的问题。面板会遮住后方的云层和流体。Jade和气泡共用风险与稳定度读数。注魔途中，缺少的基座原料和仍需补充的源质量会用红色标出，已抽取量单独显示。仪式完成时，在线且正在监视该矩阵的观测器会发出持续10个游戏刻的15级红石信号。
- 收起傀儡时，只有主人能取下无线背包。傀儡死亡时会掉落背包和已安装的装饰外壳，背包保留原有链接。 无线背包会先等待存放印记接手，并保留供给和补货任务待交付的物品。
- 蒸馏编码台里选中的要素只对打开菜单的玩家生效，多人同时使用时不会覆盖对方的选择。
- 源质元件工作台按元件内容设置分区或清空分区后，界面会立即更新过滤条件。
- 知识记录仪关闭替换时，编码样板会保留各格实际放入的材料。
- 替换概率之箱上半部时会一并移除底座。背包装不下全部奖励时，剩余奖励会掉在玩家脚边。

### 调整

- **奥术装配室。** 新增第5个升级槽，可同时安装4张加速卡和1张魔力访问卡。Jade按单次合成上限显示可调用的区块灵气。灵气不足时，Jade会显示还缺多少Vis。若装配室正在等待中继供魔，或某种要素的需求超过了容量，提示中也会注明对应的要素和数量。装上魔力访问卡后，单次合成上限从300点Vis提高到2700点Vis，按护甲减免后的消耗计算。6种元始要素的容量从每种50点提高到128点。每颗元始水晶消耗2点对应要素，未装卡时每种最多替代25颗，装卡后最多替代64颗。单种需求超过槽位容量的配方不会列入合成清单。拔卡后，超出的部分仍保存在装配室里，重新装卡即可使用。
- 成熟的神秘水晶簇现在与AE2的赛特斯石英簇掉落规则一致。基础掉落4颗神秘水晶，每级时运使掉落上限增加1颗。精准采集仍会掉落水晶簇本身。
- AE扳手核心装上法杖后会显示赛特斯石英的晶面纹理。旋转或拆卸设备时，命中面的两个对角会短暂闪烁。
- **蕴魔观测器。** 气泡可见距离提高到10格，面板下移半格，配方、风险、基座原料和源质之间增加留白。物品和方块图标沿用Minecraft的物品栏模型。风险一行显示Thaumaturge JEI的配方评级。稳定度一行显示矩阵的实时数值和档位，例如25.0（非常稳定）。
- JEI转移按钮使用AE2的颜色和提示来区分可合成的缺料，并在按钮上显示缺料格数。（#21）
- **源质振动室。** 缓冲区装不下一刻的发电量时暂停，腾出刚好够一刻的空间后继续烧完这份燃料。

### 更改

- 解锁机器和终端需要在研究台上解开研究笔记。笔记分为大、中、小3种，盘面上会随机留出空洞，需要连通的固定要素有2至7个。升级存储元件、解锁AE扳手核心等研究仍可直接消耗要素。
- 奥术装配室按要素种类分配供魔来源。中继能供应的要素只由中继补充，其余要素每补1点消耗1点区块Vis。例如中继只供应水和火时，装配室只会用区块灵气补充另外4种要素。
- 注魔优先抽取附近罐子和源质库里的源质，再由注魔供应器从ME补足缺口。观测器按同样的顺序统计可用量。
- 普通和虚空源质元件外壳统一在奥术工作台制作，分别消耗5和30点Vis。用原材料直接制作完整元件时，消耗相同。
- 在压印器里制作神秘水晶处理器时，中槽改用世界盐。
- **魔力访问卡。** 新绑定会记录P2P频率，并优先使用绑定时点选的输出端。点选的输出端不可用时，会在同一ME网络中查找同频且在线的输出端。旧版已绑定的卡仍可从原输出端供魔，无需重新绑定。（#21）
- 源质存储元件和组件改用AE2的等级前置命名，源质名称沿用Thaumaturge的翻译。（#21）

### 其他

- 重写了简体中文魔导手册研究笔记，以及英文、俄文、简体和繁体中文的全部23篇GuideME教程，补充安瓿存取、元件分区、蒸馏产量计算和注魔供料的操作步骤。同步更新英文、繁体中文和俄文研究中有关灵气取用、法杖回充和奥术合成的说明。
- 原版考古有机会刷出神秘升级模板。若战利品已有多个物品，刷出模板时会保留原有物品。

# Thaumic Energistics CE 2.7.6.5 / Minecraft 26.1.2 / NeoForge

## 中文

### 修复

- 挖掉概率之箱上半格时不再多掉一个箱子。上半格连带拆掉箱子的掉落只发一次，重复进来的移除回调发现实体已经不在了就直接跳过。（#17）

## English

### Fixes

- Breaking the upper half of a Gacha Box no longer drops a second Box. The upper half spawns it exactly once, and a repeated removal callback finds the block entity already gone and does nothing. (#17)

# Thaumic Energistics CE 2.7.6.4 / Minecraft 26.1.2 / NeoForge

## 中文

### 新增

- **Neo ECO AE 联动。** 新增 L4、L6、L9 源质存储矩阵，容量分别为 16、64、256 MiB，每个矩阵可存储最多 63 种源质。矩阵有专用外壳，装入 ECO 驱动器后显示对应的源质材质。
- **GuideME 炼金塔教程。** 新增简体中文和英文教程，包含有线、无线自动化的交互式搭建示意图。

### 自动化与源质

- 概率之箱上半部沿用主体的挖掘速度和工具判定，修复上下半部拆除速度不同的问题。

- 隐藏遗留的概率之箱聚合器物品，概率之箱放置时会自动生成上半部。

- 炼金供应器的能量缓存提高到 1.6 kAE。无线接收器由供应器供能，无需 ME 频道。
- 修复扳手拆除蕴魔观测器时的重复掉落，并补上尚未接入 AE2 拆卸流程的机器支持。

- 修复炼金塔合成时，炼金供应器和无线炼金供应器因目标收不下而丢失源质的问题。供应端按目标能接收的量提取。目标停止请求后，待交付的源质会退回 ME。断网时暂停退款，网络收不下时保留余量并重试。拆除持有缓存的方块会丢弃缓存。
- 取消 AE2 合成 CPU 任务时，奥术装配室停止对应合成，并退回仍在机器内的原料。ME 收不下的物品会掉在装配室旁。
- 取消含源质的 AE2 合成任务时，原生 ME 样板供应器会退回该批次尚未发出的原料，包括源质。网络离线或收不下时，余量留在发送缓存。
- 在装有源质访问卡的奥术合成终端或源质终端右键倒入罐中源质后，空罐留在原处，标签返还到背包。背包满时，标签掉在玩家脚边。
- 装有源质访问卡的 AAE 库存输出总线、AAE 进阶输入输出总线和 EAE 扩展输入输出总线也能存取源质。
- AE2 样板供应器把源质访问卡槽并入原生升级栏，卡片可以和加速卡、容量卡一起放。
- 修复蕴魔观测器在注魔过程中丢失源质图标的问题。需要的源质全部抽取后，图标和数量会保留到仪式结束。
- 炼金无线接收器的选框和碰撞体积随六个安装朝向匹配模型。ME 炼金供应器使用 AE2 原生的 Jade 能量存储提示。

### 研究、配方与 JEI

- 普通和高级源质存储外壳改用神秘金属板、虚空金属板。存储元件的直接组装配方同步使用板。

- 魔导手册的相关研究页可直接打开对应的 GuideME 页面，并更新了设备说明。

- 减少重复的理论笔记。本模组研究的背包材料要求只检查是否持有，完成研究时保留材料。
- 为部分进度配方补上研究门槛。部分已有的外壳和工具配方移到奥术工作台，消耗 1 点魔力。源质存储元件的两种组装方式保留普通工作台配方，研究门槛位于存储组件制作环节。
- 知识记录仪的合成材料从知识核心改为成型核心。奥术装配室的注魔配方以元始杖芯替代原来的权杖。
- 知识记录仪新增替换开关，关闭后样板只认编码时格子里摆的具体物品，默认允许矿物词典中的等价物。
- 神秘水晶粉改在压印器制作，1 颗神秘水晶压出 1 个粉，与 AE2 的水晶压粉配方一致，不再消耗魔力。粉回凝为水晶的配方移到坩埚，1 个粉加 5 点水晶源质换 1 颗。
- 修复接受任意要素的配方在 JEI 中显示「未知魔力水晶碎片」的问题。转入奥术合成终端时会保留所选水晶的要素。
- 修复 JEI 转移时误判奥术合成终端格内已有的材料为缺料，以及普通配方合成后 ME 补料未回到合成格的问题。（#14）
- 普通或奥术配方缺料时，若 ME 中有相应样板，按住 Ctrl 点击 JEI 的蓝色转移按钮可以请求自动合成缺少的材料。（#15）

### 联动版本

- Neo ECO AE 联动使用 26.2.17 和 LDLib2 26.1.2.47，已验证可与 AE2 Lightning Tech 2.1.0 一起加载。

## English

### Additions

- **Neo ECO AE integration.** Added L4, L6, and L9 Essentia Storage Matrices with 16, 64, and 256 MiB of capacity respectively. Each matrix holds up to 63 essentia types. The matrices have a dedicated housing and display an essentia texture when installed in an ECO drive.
- **GuideME Thaumatorium tutorial.** Added a tutorial in English and Simplified Chinese with interactive wired and wireless builds.

### Automation and essentia

- Matched the Box of Probability’s upper section mining speed and tool checks to its base.

- Hid the legacy Box of Probability Aggregator item. Placing the Box of Probability creates its upper section automatically.

- Raised the Alchemy Provider’s energy buffer to 1.6 kAE. Wireless receivers use the provider’s power and need no ME channel.
- Fixed duplicate drops when wrenching an Occult Monitor and added wrench support to machines outside AE2’s dismantling path.

- Fixed essentia loss when a Thaumatorium could not accept a delivery. Alchemy Providers and Wireless Alchemy Receivers extract only what the target can accept. Undelivered essentia returns to ME when the target stops requesting it. Refunds pause while disconnected and retry if storage is full. Breaking the block that holds the buffer discards its contents.
- Canceling an AE2 crafting CPU job stops the associated Arcane Assembly Chamber craft and returns the inputs still in the chamber. Items that do not fit in ME drop next to the chamber.
- Canceling an AE2 crafting job that uses essentia makes the native ME Pattern Provider return unsent ingredients from that batch, including essentia. Ingredients stay buffered while the network is offline or full.
- Right-clicking to deposit essentia from a jar in an Arcane Crafting Terminal or Essentia Terminal with an Essentia Access Card keeps the empty jar in place and returns its label. The label drops at the player's feet if the inventory is full.
- Advanced AE's Stock Export Bus and Advanced IO Bus and Extended AE's Extended Import and Export Buses accept the Essentia Access Card.
- AE2 pattern providers merge the essentia card slot into their native upgrade bar, so the card can sit next to Acceleration and Capacity Cards.
- Fixed missing essentia icons in the Occult Monitor. Icons and quantities stay visible after the last essentia is drawn and remain until the infusion ends.
- Matched the Wireless Alchemy Receiver's outline and collision to its model on all six faces. The ME Alchemy Provider now uses AE2's native energy storage readout in Jade.

### Research, recipes, and JEI

- Storage Casings and Advanced Storage Casings now use Thaumium Plates and Void Metal Plates. Direct cell assembly recipes use the matching plates as well.

- Linked Thaumonomicon research entries to their GuideME pages and updated device instructions.

- Reduced repetitive theory notes. This mod's research checks whether the player holds the required items and leaves them in the inventory when the research completes.
- Added missing research gates to progression recipes. Some existing housing and tool recipes now use the Arcane Workbench and cost 1 Vis. Both essentia cell assembly recipes use regular crafting, with research required to craft their storage components.
- Replaced the Knowledge Inscriber's Knowledge Core ingredient with a Formation Core and the Arcane Assembly Chamber's scepter with a Staff Core of the Primal.
- Added a substitution toggle to the Knowledge Inscriber. Turned off, a pattern accepts only the exact item shown in the grid; by default it also accepts equivalents from item tags.
- Mystic Crystal Dust is now inscribed in the Inscriber: one Mystic Crystal yields one dust, matching AE2's crystal dust recipes, with no Vis. Melting it back into a crystal moved from the Arcane Workbench to the Crucible: one dust and 5 Vitreus.
- Fixed JEI displaying an unknown crystal shard for recipes that accept any aspect. Transferring a recipe to the Arcane Crafting Terminal preserves the selected crystal's aspect.
- Fixed JEI reporting ingredients already in the Arcane Crafting Terminal's grid as missing. ME restocking after a regular craft now replenishes the crafting grid. (#14)
- Ctrl-click JEI's blue transfer button to request autocrafting for missing ingredients that have ME patterns. This works for regular and arcane recipes. (#15)

### Compatibility

- The ECO integration uses Neo ECO AE 26.2.17 and LDLib2 26.1.2.47. This combination was tested with AE2 Lightning Tech 2.1.0.

# Thaumic Energistics CE 2.7.6.3 / Minecraft 26.1.2 / NeoForge

## English

- Allow JEI aspect drag-and-drop into the configuration slots of ME Interfaces fitted with an Essentia Access Card.
- Align the ME Arcane Crafting Terminal and Thaumic Processor research titles with their item names. Remove extra spaces between Chinese characters and Latin letters or digits in research text.
- Add the Wireless Essentia Terminal and Wireless Arcane Crafting Terminal to AE2WTLib's Universal Terminal. Standalone terminals support Energy Cards, and both wireless terminals accept Forge Energy from compatible item chargers.
- In the Essentia Terminal, left-click to fill a held container or take a filled phial from network stock with an empty cursor. Right-click to empty a filled container or store an empty one. Click a craftable-only aspect to request autocrafting.
- Use the pointer position at click time to identify essentia slots. Recognize containers through Thaumaturge's capability, excluding void jars, essentia crystals and mana beans.
- Add a threshold, a redstone mode toggle and Crafting Card modes to the ME Essentia Level Emitter. Set the filter with a filled container or drag an aspect from JEI. Storage buses can pull essentia from attached containers to fulfill waiting crafting jobs.
- Preserve Arcane Assembly Chamber Vis requirements and inputs across chunk unloads. Correct leftover Vis when paying from the aura and guard crystal payment against a non-positive conversion rate.
- Prevent quick-moving items out of read-only slots in the Arcane Assembly Chamber and Distillation Encoder. Preserve essentia cell partitions when swapping cells in keep-on-remove mode and match AE2's disabled slot styling.
- Preserve Alchemy Provider buffers on chunk unload, prevent the Essentia Vibration Chamber from mixing aspects, refund partial pulls in the Flux Transfer Interface, and prevent Infusion Providers from accepting essentia they cannot store.
- Skip zero-amount entries in pattern-provider return storage. Handle unavailable return inventories and hosts in the Lightning Tech Pigmee integration.
- Consume the block used to reskin a Golem Wireless Backpack in survival, fix the Arcane Assembly Chamber's fallback-layout tooltip.
- Add an in-game config screen. Essentia access in arcane terminals and hiding essentia in ordinary terminals default to on. The access card and upgrade panel explain when arcane terminal essentia access is disabled.
- Update NeoForge to 26.1.2.122 and update AE2, GuideME, JEI, Jade and Lithostitched. Thaumaturge remains on 1.1.0.
- Update Lightning Tech 2.1.0 overload-processing and Crystal Catalyzer recipes to the current ingredient format, fixing a world-loading failure and restoring the catalyzer recipes.

## 中文

- 装有源质访问卡的ME接口支持从JEI拖入要素设置配置槽。
- 统一ME奥术合成终端和神秘水晶处理器的研究标题与物品名称。去掉中文研究文案中汉字与英文字母、数字之间的多余空格。
- 无线源质终端和无线奥术合成终端可加入AE2WTLib通用终端。独立无线终端支持能量卡，两种终端均可通过兼容的FE物品充能设备充电。
- 源质终端左键装填手持容器，空手左键可从网络取一瓶源质。右键倒空满容器或存入空容器。点击仅可合成的要素可发起自动合成。
- 按点击时的鼠标位置判断源质槽。通过Thaumaturge的源质能力识别容器，虚空罐、要素水晶和魔力豆不参与操作。
- ME源质发信器支持阈值、红石模式和合成卡模式，可用装有源质的容器设置过滤，也可从JEI拖入要素。存储总线可从相邻容器抽取源质，交给正在等待该要素的合成任务。
- 奥术装配室跨区块卸载保存Vis需求和原料，修正从灵气付款后的剩余Vis。水晶替代步骤在转换常量非正时停止换算。
- 修复奥术装配室与蒸馏编码台的只读槽可被快速取出的问题。源质元件工作台在保留分区模式下换元件时保留分区，禁用槽采用AE2样式。
- 炼金供应器跨区块卸载保留源质缓冲。源质谐振仓不混用要素，咒波传输接口抽取不足时退还已抽出的源质，注魔供应器拒收无法保存的源质。
- 样板供应器读取回流库存时跳过零数量的源质条目。闪电科技Pigmee联动处理回流库存或菜单宿主不可用的情况。
- 生存模式下傀儡无线背包换外观会消耗方块。修复奥术装配室兜底布局的提示框问题。
- 增加游戏内配置界面。奥术终端源质访问和普通终端隐藏源质默认开启。关闭奥术终端源质访问时，访问卡与升级面板会显示原因。
- NeoForge升级至26.1.2.122，同时更新AE2、GuideME、JEI、Jade和Lithostitched。Thaumaturge仍以1.1.0为准。
- 更新闪电科技2.1.0的过载处理和水晶催化配方格式，修复世界加载失败及催化配方丢失。

# Thaumic Energistics CE 2.7.5.5 / Minecraft 26.1.2 / NeoForge

## 中文

- 样板供应器界面复用现有升级面板，修复安装 Applied Flux 时重复注册面板的问题。（#8）
- 奥术合成终端能匹配小于九宫格的有序配方，并从正确的槽位消耗材料。无法支付时仍显示配方开销，并提示合成失败的原因。已绑定中继器的 Vis 变化时，终端会刷新合成结果。
- JEI 会标出奥术配方缺少的材料。神秘能源 CE 配方所需的原始要素水晶碎片从顶部连续排列。普通工作台配方也可一键转入奥术合成终端，合成时无需消耗 Vis。
- 可用只含一种要素的安瓿标记源质存储元件的分区槽，标记时不会消耗安瓿。
- 源质元件工作台的禁用分区槽不会再遮挡工具栏提示。
- 研究笔记的要素与设备功能对应。入门研究的谜题较简单，高级存储与自动化研究的笔记更复杂。
- 标准源质存储元件与 MEGA 源质存储元件装入 ME 驱动器时使用不同的贴图。
- 奥术合成终端会记住每位玩家选择的是水晶优先还是法杖优先。
- 源质存储元件在专用的源质元件工作台配置。工作台采用 AE2 的布局，并可保留分区设置供下一个元件使用。
- 模组名称和创造模式物品栏标签去掉了冒号。奥术合成终端、源质终端、源质输入与输出总线以及源质发信器的名称和界面标题统一使用 ME 前缀。
- 源质存储组件的配方接受任意要素的魔力水晶碎片。在源质元件工作台用安瓿标记时，标记对象是瓶内的源质。
- 在 ME 终端用鼠标拿着魔导透镜时，可按 Thaumaturge 的物品栏扫描规则逐个扫描网络里的物品。已发现的要素显示在物品提示中。
- 奥术合成终端新增两个按钮，可将合成材料和水晶退回 ME 网络或玩家背包。放不下的物品留在原槽位。
- 部分机器、无线终端和水晶生长相关配方使用了与其功能对应的原始要素水晶碎片。
- JEI 可从 ME 网络或玩家背包补入配方所需的水晶碎片。法杖优先时，只补支付预览仍需要的水晶碎片。
- 游戏内指南提供简体中文、繁体中文、英文和俄文，涵盖入门、源质存储、终端、奥术合成、自动化和水晶生长，并演示如何用 ME 网络为注魔供料及接收完成信号。
- 库存和槽位容量允许时，按住 Shift 从 JEI 转移配方，会向奥术合成终端填入多份材料及所需的水晶碎片。
- JEI 可将坩埚配方与产物固定的注魔配方转为处理样板。输入依次为被转化的物品、其他材料，以及各类源质及其用量。
- 闪电科技的水晶催化器和过载处理工厂支持神秘水晶生产链。ExtendedAE 与 ExtendedAE Plus 的对应机器可切出神秘电路板并装配神秘处理器。
- 奥术工作台可消耗 5 Vis，将 2 份神秘水晶粉重新凝成 1 颗神秘水晶。
- 奥术合成终端放大了可用 Vis 读数。灵气不足以完成当前配方时，下方以红字显示「可用vis不足」。终端还会显示当前配方所需的 Vis 和减免比例，悬停费用图标可查看对应要素及消耗量。

- 修复 26.1.2 加载考古掉落修饰器时报告旧版注册格式错误。

## English

- Add both wireless terminals to the AE2WTLib Universal Terminal and keep standalone terminals available without AE2WTLib.
- Align Essentia Terminal container gestures and keep craftable-only entries on the autocrafting path.
- Add the ME Essentia Level Emitter threshold, redstone and crafting modes, and aspect filters from containers or JEI.
- Pattern provider screens reuse an existing upgrade panel, preventing duplicate registration when Applied Flux is installed. (#8)
- Arcane Crafting Terminals match smaller shaped recipes and consume ingredients from the correct grid positions. They retain cost information when payment is unavailable, show why crafting was refused, and refresh the result when linked relay Vis changes.
- JEI highlights missing ingredients for arcane recipes. Required primal Vis Crystals in Thaumic Energistics CE recipes are listed from the top without gaps. The Arcane Crafting Terminal also accepts ordinary crafting recipes from JEI and crafts them without spending Vis.
- A phial containing a single aspect can mark an essentia cell partition slot without consuming the phial.
- Disabled partition slots no longer cover toolbar tooltips in the Essentia Cell Workbench.
- Research notes use aspects that reflect what each device does, with easier introductory puzzles and more involved notes for advanced storage and automation.
- Standard and MEGA essentia cells have distinct textures when installed in an ME Drive.
- The Arcane Crafting Terminal remembers whether each player prefers crystals or wand Vis for payment.
- The Essentia Cell Workbench uses AE2's workbench layout and can retain and copy a partition to the next cell. Essentia cells are configured in this dedicated workbench.
- The mod name and creative tab display without a colon. The Arcane Crafting Terminal, Essentia Terminal, Essentia Import and Export Buses, and Essentia Level Emitter use the ME prefix in their item names and screen titles.
- Essentia storage components accept any Vis Crystal aspect, and their workbench only offers to mark the essentia inside a phial.
- A Thaumometer held on the cursor scans individual stored items in ME terminals using Thaumaturge's inventory scanning rules. Discovered aspects appear inside the item tooltip.
- Two buttons in the Arcane Crafting Terminal return ingredients and crystals to the ME network or the player's inventory. Items that do not fit stay in their slots.
- Selected machine, wireless terminal, and crystal growth recipes use primal Vis Crystals that reflect their functions.
- JEI fills recipe crystal slots from ME storage or the player inventory. In wand-first mode it fills crystals that the payment preview still requires.
- An in-game guide covers getting started, essentia storage, terminals, arcane crafting, automation, and crystal growth in English, Simplified Chinese, Traditional Chinese, and Russian. It includes a worked example of ME-fed infusion and explains the completion signal.
- Shift-transfer in JEI fills the Arcane Crafting Terminal with multiple sets of ingredients and their required crystals when stock and slot capacity allow.
- JEI transfers crucible and fixed-output infusion recipes into processing patterns with the catalyst first, followed by any other items and the required essentia amounts.
- The Crystal Catalyzer and Overload Processing Factory support the Thaumic Crystal production chain. ExtendedAE and ExtendedAE Plus machines can cut Thaumic Circuit Boards and assemble Thaumic Processors.
- The Arcane Workbench reforms two Thaumic Crystal Dust into one Thaumic Crystal for 5 Vis.
- The Arcane Crafting Terminal displays the available Vis more prominently and shows a red warning when there is too little aura to craft. It also shows the required Vis and any discount, and each cost icon has a tooltip with its aspect and amount.
- Removed the legacy registration file that caused a loot modifier loading error on 26.1.2.
