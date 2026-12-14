---
navigation:
  title: 咒波传输接口
  position: 210
  icon: thaumicenergistics_ce:flux_transfer_interface
item_ids:
- thaumicenergistics_ce:flux_transfer_interface
---

# 咒波传输接口

咒波传输接口成对使用。抽取端从所在区块抽走咒波，释放端将等量的咒波排入另一个区块。按F3查看区块坐标，确保两端位于不同区块。

## 配对

在工坊和准备排放咒波的地方各装一个接口，给接口前方留出空间。两端都要接入ME网络，各占一个频道，所在的区块也都得保持加载。

拿内存卡潜行右击工坊里的接口，再右击排放地点的接口。工坊里的是抽取端，另一头是释放端。

## 传输量与消耗

每轮移走4点咒波，基础耗电400AE，还要消耗Auram和Ordo各4点。把这两种源质倒进[源质终端](terminals.md)。其中一种只剩3点时，另一种再多也开不了工。

如果抽取端一直空闲，先看看这个区块里还有多少咒波。Jade提示“另一端未配对或未加载”时，就得去释放端看看它还在不在线了。
