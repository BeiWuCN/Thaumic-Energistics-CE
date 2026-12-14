---
navigation:
  title: 源质终端
  position: 60
  icon: thaumicenergistics_ce:essentia_terminal
item_ids:
- thaumicenergistics_ce:essentia_terminal
---

# 源质终端

<ItemLink id="thaumicenergistics_ce:essentia_terminal" />按要素显示网络中的源质库存，输入要素名称即可筛选。存入ME物品元件的安瓿仍是完整的物品，只有将瓶中的源质倒入网络，终端才会计入这部分库存。

## 把源质倒进网络

拿起装有源质的安瓿或罐子，右击列表里的任意一格。即使列表还是空的也可以这么做。要省去拿起和放下的麻烦，按住**Shift右击**背包里的容器即可。

右击会一次倒空整叠容器。比如，64瓶源质需要640点空间。元件只剩下500点空间时，64瓶都会原样留下。拆出50瓶再倒，就刚好装得下。

## 从网络装瓶

拿起空容器，**左击**你要的要素。按住Shift可以一次装一叠。安瓿每瓶装10点，装不满一瓶的部分会留在网络里。比如库存有35点，拿一叠空安瓿去装，你会得到3瓶，网络里还剩5点。

罐子就没这么挑了。换个空罐子，剩下的5点也能取走。装好的容器会放进背包，背包满了就掉在脚下。手里只剩1个容器时，它会直接在原处装好。

主手和光标都空着时，左击要素还能从ME物品库存里取一只空安瓿来装。只装了源质元件的网络需要你自备空瓶。

## 离开终端

给<ItemLink id="thaumicenergistics_ce:wireless_essentia_terminal" />充电并绑定网络，在[无线覆盖范围](wireless.md)内就可以用同样的操作存取源质。访问点的接法见<TECEGuideLink page="ae2:items-blocks-machines/wireless_access_point.md">无线访问点指南</TECEGuideLink>。

如果你只想瞥一眼炉子旁还剩多少火源质，用扳手解锁ME存储监控器，拿火源质安瓿、罐子或标有火要素的标签右击面板，再锁上它。解锁后空手右击可以清除显示。要让库存直接控制炉子，用[ME源质发信器](level-emitter.md)。

## 扫描物品

在支持扫描的ME终端里，拿起魔导透镜，把光标移到物品上就能像在背包里一样扫描。只有样板而没有库存的物品得先做出一个来。

## 相关教程

- [ME源质发信器与自动补货](level-emitter.md)
- [无线终端与覆盖范围](wireless.md)
