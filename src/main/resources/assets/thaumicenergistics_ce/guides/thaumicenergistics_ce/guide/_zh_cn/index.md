---
navigation:
  title: 神秘能源CE
  position: 0
---

# 神秘能源CE

把装满源质的罐子存进ME物品元件，网络只能整罐存取。要让设备按配方用量抽取源质，可以把源质倒入[源质存储元件](essentia-storage.md)，也可以用[存储总线](essentia-buses.md)将罐子接入网络。

## 从一罐源质开始

初次搭建ME网络时，可参考<TECEGuideLink page="ae2:getting-started.md">AE2入门</TECEGuideLink>。已有ME驱动器的网络只需[安装源质存储元件](getting-started.md)，再接上[源质终端](terminals.md)，就能存取罐中的源质。

[神秘炼金塔](alchemy-automation.md)和[注魔祭坛](infusion-automation.md)可以共用网络里的源质。用量较大的源质适合常备，让[发信器](level-emitter.md)根据库存控制蒸馏炉的进料即可。偶尔才用到的源质可以写进[蒸馏样板](distillation-patterns.md)，等合成时按需生产。

## 奥术合成

在[奥术合成终端](arcane-crafting.md)里，你可以直接取用ME网络中的材料制作奥术物品。要批量合成元件外壳，可以把配方写入知识核心，交给[奥术装配室](assembly.md)执行。制作装配室用到的处理器需要先[培育神秘水晶](thaumic-crystals.md)。

[自动化](automation.md)一页介绍了哪些工作可以直接交给合成CPU。

## 相关教程

- **研究与工具**　[研究笔记怎么解](research-notes.md) · [概率之箱](probability.md) · [AE扳手核心](wrench.md)
- **存储、供电与无线访问**　[源质元件分区与复制](cell-workbench.md) · [ME源质发信器与自动补货](level-emitter.md) · [源质谐振仓](vibration-chamber.md) · [无线终端与覆盖范围](wireless.md)
- **奥术合成与咒波**　[魔力中继与法杖回充](vis-relay.md) · [奥术装配室与知识核心](assembly.md) · [咒波传输接口](flux-transfer.md)
- **注魔与收料**　[蕴魔观测器](monitor.md) · [傀儡挥杖与收料](golem-infusion.md)
