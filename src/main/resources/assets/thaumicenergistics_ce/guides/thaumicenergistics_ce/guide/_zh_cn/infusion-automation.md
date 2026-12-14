---
navigation:
  title: 自动化注魔
  position: 170
  icon: thaumicenergistics_ce:infusion_provider
item_ids:
- thaumicenergistics_ce:infusion_provider
---

# 自动化注魔

罐子里的源质不够做完一次注魔时，<ItemLink id="thaumicenergistics_ce:infusion_provider" />能从ME网络里补上差额。旁边那本摊开的书是<ItemLink id="thaumicenergistics_ce:occult_monitor" />。它能告诉你祭坛上还缺什么，做完了还会发出红石信号。

<GameScene zoom="2.35" interactive={true} background="transparent">
  <ImportStructure src="assets/infusion-setup.snbt" />
  <IsometricCamera yaw="205" pitch="30" />
  <LineAnnotation color="#9b78ff" from="1.5 2 5.5" to="3.5 3.5 2.5" alwaysOnTop={true} thickness="0.06" />
  <LineAnnotation color="#f0bd62" from="5.5 2 5.5" to="3.5 3.5 2.5" alwaysOnTop={true} thickness="0.06" />
</GameScene>

图中紫线连着供应器，金线连着观测器。拖动场景就能看到祭坛背后的线缆。

## 接到现有的祭坛上

如果还没有祭坛，照魔导手册摆好四角的柱子，用世界盐让它们成形。符文矩阵放在中央奥术基座正上方2格，外围基座尽量成对摆放。

把两台设备接入ME网络，放在符文矩阵周围12格内。往观测器里放一本魔导手册，走到离它10格以内，书上方就会显示祭坛的稳定度。

## 做一根元始杖芯

这张配方正好用到8个外围基座。把它们摆成相对的4对，选其中一对，各放1个元始魔力。剩下的6个基座各放一种杖柄，分别是黑曜石、寒霜、石英、甘蔗、烈焰和白骨杖柄。中央基座上放银树杖柄。

这次注魔的基础消耗是风、火、水、地、秩序和混沌各32点，外加64点魔力，一共256点。附近罐子和源质库里已经有的部分，供应器就不用再从网络里取了。

用法杖右击符文矩阵后，[蕴魔观测器](monitor.md)会显示这座祭坛的配方。**材料齐全时，仪式会立即开始。** 若元始魔力旁显示1/2，说明祭坛上只有1个元始魔力，请在相对的基座上补放另1个。

仪式进行中缺了源质，直接往网络里补就行。如果仪式还没开始，补齐材料后再右击矩阵。

## 取走成品

注魔成功时，观测器会发出持续10刻的15级红石信号。你可以用它触发收料装置，等中央基座空出来再放下一份原料。仪式失败时没有这个信号。

也可以让[傀儡](golem-infusion.md)代你挥杖。给它装上绑定好的傀儡无线背包，让<TECEGuideLink page="ae2:items-blocks-machines/wireless_access_point.md">ME无线访问点</TECEGuideLink>覆盖祭坛，它还能把成品送回ME物品库存。

## 相关教程

- [蕴魔观测器](monitor.md)
- [傀儡挥杖与收料](golem-infusion.md)
