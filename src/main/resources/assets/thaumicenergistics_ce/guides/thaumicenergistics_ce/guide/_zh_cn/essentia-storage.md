---
navigation:
  title: 源质存储
  position: 40
  icon: thaumicenergistics_ce:essentia_cell_1k
item_ids:
- thaumicenergistics_ce:essentia_cell_1k
- thaumicenergistics_ce:essentia_cell_4k
- thaumicenergistics_ce:essentia_cell_16k
- thaumicenergistics_ce:essentia_cell_64k
- thaumicenergistics_ce:essentia_cell_256k
---

# 源质存储

源质存储元件的容量受字节数和要素种类数共同限制。同一张元件存放的种类越多，留给源质的空间就越少。

## 字节和种类

源质元件也遵循<TECEGuideLink page="ae2:ae2-mechanics/bytes-and-types.md">AE2的字节与种类</TECEGuideLink>里讲的规则。每种要素要用8字节记录种类，余下的空间每字节能装8点源质。拿一张有1024字节的1k元件来说：

- 只存火，能装(1024−8)×8＝8128点。
- 再存一种水，火和水合起来能装(1024−16)×8＝8064点。

每张元件最多存**63种**要素。到了这个数，还有空位也只能往里添已有的要素。想存第64种，给驱动器再添一张元件就行。

如果占地方的是几种用量特别大的源质，就值得换张大元件了。普通元件从1k到256k，装有MEGA Cells时还可以做1M到256M的元件。

## 分区

你也许不想让几千点火源质挤占其他要素的空间。把一张空元件放进<ItemLink id="thaumicenergistics_ce:essentia_cell_workbench" />，用火源质安瓿点一下分区槽，装回驱动器后它就只收火了。要一次设置好几张元件，见[复制分区](cell-workbench.md)。

## 相关教程

- [源质谐振仓](vibration-chamber.md)
- [源质元件分区与复制](cell-workbench.md)
