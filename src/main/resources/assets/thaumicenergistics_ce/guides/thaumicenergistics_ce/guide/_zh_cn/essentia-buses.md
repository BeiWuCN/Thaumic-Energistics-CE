---
navigation:
  title: 源质总线
  position: 80
  icon: thaumicenergistics_ce:essentia_access_card
item_ids:
- thaumicenergistics_ce:essentia_access_card
---

# 用ME总线输送源质

输入总线把罐中的源质转入ME存储元件，输出总线则从网络向罐子补充源质。要让网络直接存取罐中的源质，可以使用存储总线。下面以蒸馏炉旁收集火源质的罐子为例。

把总线装在线缆上，贴住罐子能存取源质的一面，再给它装上<ItemLink id="thaumicenergistics_ce:essentia_access_card" />。和<TECEGuideLink page="ae2:ae2-mechanics/import-export-storage.md">AE2总线指南</TECEGuideLink>里一样，输入和输出都是以ME网络为准的。

## 把罐子腾出来

<ItemLink id="ae2:import_bus" />会把火源质抽进网络。只要[元件](essentia-storage.md)还有空间，炉子就能继续往这只罐子里送源质。要是罐子一直很满，暂停进料，看看液面有没有下降。总线的过滤设置和元件的分区都得允许火源质通过。

## 把罐子当作存储

换成<ItemLink id="ae2:storage_bus" />，终端里同样能看到火源质，罐子却还是满的。从终端取走一瓶，罐子里才少10点。这样，原先接在罐子上的管道和ME网络就能共用这罐源质。

## 把罐子装满

<ItemLink id="ae2:export_bus" />做的事正好相反。把过滤条件设为火要素，它就会从网络里取火源质装进罐子。给需要从管道吸取源质的设备供料时，这很方便。

如果你想控制的是炉子什么时候进料，可以用<ItemLink id="thaumicenergistics_ce:essentia_level_emitter" />[控制进料漏斗](level-emitter.md)。
