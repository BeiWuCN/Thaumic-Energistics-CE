---
navigation:
  title: 蒸馏样板
  position: 110
  icon: thaumicenergistics_ce:distillation_encoder
item_ids:
- thaumicenergistics_ce:distillation_encoder
---

# 蒸馏样板

蒸馏样板记录每份原料能为ME网络提供多少源质。只有样板上列出的产物全部回到网络，合成CPU才会将任务标记为完成。例如，样板列出了2种源质，却只有1种接回网络，即使蒸馏炉已经停炉，合成CPU仍会等待另一种源质。

## 测量实际产量

给收集罐接上[输入总线](essentia-buses.md)。暂停向蒸馏炉进料，并关闭其他生产或消耗同种源质的设备。等管道和罐子排空后，记下源质终端中各项源质的库存。

将1份原料放进蒸馏炉。等罐子再次排空，比较蒸馏前后的库存。每种源质的增量就是样板中对应的产量。如果某种源质的库存没有增加，检查收集它的罐子是否接入了网络。

## 编码

将空白样板放入<ItemLink id="thaumicenergistics_ce:distillation_encoder" />，从JEI拖动原料图标到输入槽。这样就能指定原料，无需消耗物品。选中要回收的源质，分别填入刚才测得的产量，然后编码为<TECEGuideLink page="ae2:items-blocks-machines/patterns.md">处理样板</TECEGuideLink>。

将<TECEGuideLink page="ae2:items-blocks-machines/pattern_provider.md">样板供应器</TECEGuideLink>对准蒸馏炉的进料口，插入样板。现在可以从终端订购样板中列出的源质。如果蒸馏结束后任务仍未完成，请在合成状态中查看尚未入库的源质，检查对应的收集罐和输入总线。
