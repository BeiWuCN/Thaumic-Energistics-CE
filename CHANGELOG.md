# Unreleased / Minecraft 26.1.2 / NeoForge

## English

- Allow JEI aspect drag-and-drop into the configuration slots of ME Interfaces fitted with an Essentia Access Card.
- Align the ME Arcane Crafting Terminal and Thaumic Processor research titles with their item names. Remove extra spaces between Chinese characters and Latin letters or digits in research text.

## 中文

- 装有源质访问卡的ME接口支持从JEI拖入要素设置配置槽。
- 统一ME奥术合成终端和神秘水晶处理器的研究标题与物品名称。去掉中文研究文案中汉字与英文字母、数字之间的多余空格。

# Thaumic Energistics CE 2.7.6.3 / Minecraft 26.1.2 / NeoForge

## English

- Add the Wireless Essentia Terminal and Wireless Arcane Crafting Terminal to AE2WTLib's Universal Terminal. Standalone terminals support Energy Cards, and both wireless terminals accept Forge Energy from compatible item chargers.
- In the Essentia Terminal, left-click to fill a held container or take a filled phial from network stock with an empty cursor. Right-click to empty a filled container or store an empty one. Click a craftable-only aspect to request autocrafting.
- Use the pointer position at click time to identify essentia slots. Recognize containers through Thaumaturge's capability, excluding void jars, essentia crystals and mana beans.
- Add a threshold, a redstone mode toggle and Crafting Card modes to the ME Essentia Level Emitter. Set the filter with a filled container or drag an aspect from JEI. Storage buses can pull essentia from attached containers to fulfill waiting crafting jobs.
- Preserve Arcane Assembly Chamber Vis requirements and inputs across chunk unloads. Correct leftover Vis when paying from the aura and guard crystal payment against a non-positive conversion rate.
- Prevent quick-moving items out of read-only slots in the Arcane Assembly Chamber and Distillation Encoder. Preserve essentia cell partitions when swapping cells in keep-on-remove mode and match AE2's disabled slot styling.
- Preserve Alchemy Provider buffers on chunk unload, prevent the Essentia Vibration Chamber from mixing aspects, refund partial pulls in the Flux Transfer Interface, and prevent Infusion Providers from accepting essentia they cannot store.
- Skip zero-amount entries in pattern-provider return storage. Handle unavailable return inventories and hosts in the Lightning Tech Pigmee integration.
- Consume the block used to reskin a Golem Wireless Backpack in survival, restore the Box of Probability Aggregator to the creative tab, and fix the Arcane Assembly Chamber's fallback-layout tooltip.
- Add an in-game config screen. Essentia access in arcane terminals and hiding essentia in ordinary terminals default to on. The access card and upgrade panel explain when arcane terminal essentia access is disabled.
- Update NeoForge to 26.1.2.122 and update AE2, GuideME, JEI, Jade and Lithostitched. Thaumaturge remains on 1.1.0.
- Update Lightning Tech 2.1.0 overload-processing and Crystal Catalyzer recipes to the current ingredient format, fixing a world-loading failure and restoring the catalyzer recipes.

## 中文

- 无线源质终端和无线奥术合成终端可加入AE2WTLib通用终端。独立无线终端支持能量卡，两种终端均可通过兼容的FE物品充能设备充电。
- 源质终端左键装填手持容器，空手左键可从网络取一瓶源质。右键倒空满容器或存入空容器。点击仅可合成的要素可发起自动合成。
- 按点击时的鼠标位置判断源质槽。通过Thaumaturge的源质能力识别容器，虚空罐、要素水晶和魔力豆不参与操作。
- ME源质发信器支持阈值、红石模式和合成卡模式，可用装有源质的容器设置过滤，也可从JEI拖入要素。存储总线可从相邻容器抽取源质，交给正在等待该要素的合成任务。
- 奥术装配室跨区块卸载保存Vis需求和原料，修正从灵气付款后的剩余Vis。水晶替代步骤在转换常量非正时停止换算。
- 修复奥术装配室与蒸馏编码台的只读槽可被快速取出的问题。源质元件工作台在保留分区模式下换元件时保留分区，禁用槽采用AE2样式。
- 炼金供应器跨区块卸载保留源质缓冲。源质谐振仓不混用要素，咒波传输接口抽取不足时退还已抽出的源质，注魔供应器拒收无法保存的源质。
- 样板供应器读取回流库存时跳过零数量的源质条目。闪电科技Pigmee联动处理回流库存或菜单宿主不可用的情况。
- 生存模式下傀儡无线背包换外观会消耗方块。补上概率之箱聚合器的创造栏条目，修复奥术装配室兜底布局的提示框问题。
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
