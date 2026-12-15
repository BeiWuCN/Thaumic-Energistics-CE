---
navigation:
  title: 奥术合成
  position: 120
  icon: thaumicenergisticsce:arcane_crafting_terminal
item_ids:
- thaumicenergisticsce:arcane_crafting_terminal
---

# 奥术合成

<ItemLink id="thaumicenergisticsce:arcane_crafting_terminal" />用起来和ME合成终端很像。你可以直接从网络里拿材料摆配方，合成格旁边还多了放法杖和魔力水晶碎片的槽。你在奥术工作台上学会的配方，在这里也能用。

## 摆一张配方

把法杖放进专用槽，摆好材料，看看产物旁边列出的消耗。配方需要魔力水晶碎片时，你可以直接放入水晶，也可以让终端优先用法杖里的Vis。侧栏的按钮会记住你的选择。

常用JEI转移配方的话，选**水晶优先**。这样转移时，终端会连同原料一起从ME物品库存里取出水晶。

如果ME网络能合成缺少的材料，按住Ctrl点击该材料，输入数量并确认<TECEGuideLink page="ae2:ae2-mechanics/autocrafting.md">合成计划</TECEGuideLink>。材料入库后，再从JEI转移一次配方。

换配方时，产物右边的两个按钮都能清空合成格和水晶槽。上面的把材料送回网络，下面的放回背包。放不下的会留在槽里。

## 附近的灵气

装上魔力访问卡，终端就能取用周围3×3个区块的灵气。只有加载中的区块能供魔。固定终端和[奥术装配室](assembly.md)以自己所在的区块为中心，无线奥术合成终端则跟着你走。

给法杖回充还要用到[魔力中继](vis-relay.md)。拿魔力访问卡潜行右击P2P输出端，再把卡装回终端。法杖从这个输出端获得Vis，回充不消耗AE。

批量制作奥术物品的步骤见[奥术自动化](automation.md)。

## 相关教程

- [魔力中继与法杖回充](vis-relay.md)
- [奥术装配室与知识核心](assembly.md)
- [咒波传输接口](flux-transfer.md)
