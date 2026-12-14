---
navigation:
  title: 自动合成入门
  position: 140
  icon: thaumicenergistics_ce:alchemy_provider
---

# 源质与奥术自动化

普通合成由分子装配室按照合成样板执行。奥术配方还需要Vis，因此要把配方写入知识核心，交给能供魔的<ItemLink id="thaumicenergistics_ce:arcane_assembler" />执行。下面以ME源质元件外壳为例。

## 把奥术配方交给合成CPU

在<ItemLink id="thaumicenergistics_ce:knowledge_inscriber" />里把已经解锁的配方写进知识核心，再把核心放进联网的[奥术装配室](assembly.md)。接下来就和<TECEGuideLink page="ae2:ae2-mechanics/autocrafting.md">AE2自动合成指南</TECEGuideLink>里一样了。选中终端里的外壳，输入数量，确认合成计划。<TECEGuideLink page="ae2:items-blocks-machines/crafting_cpu_multiblock.md">合成CPU</TECEGuideLink>负责安排原料，装配室负责供魔，做好的外壳会回到网络。

如果终端里找不到外壳，先将显示模式切换到可合成物品。若其他可合成物品都能正常显示，请检查知识核心中是否已记录外壳的配方，以及配方所需的Vis是否超过装配室的单次合成上限。

## 炼金和注魔

[神秘炼金塔](alchemy-automation.md)和[注魔祭坛](infusion-automation.md)通过各自的供应器从ME网络抽取源质。供应器只输送源质，催化剂需另行送入炼金塔，注魔材料则要放到对应的基座上。

要让合成CPU在库存不足时自动补充源质，先用[输入总线](essentia-buses.md)把蒸馏所得的源质送回网络，再将每份原料的实际产量写入[蒸馏样板](distillation-patterns.md)。
