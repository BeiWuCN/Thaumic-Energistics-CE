---
navigation:
  title: 傀儡挥杖与收料
  position: 190
  icon: thaumicenergistics_ce:golem_wifi_backpack
item_ids:
- thaumicenergistics_ce:golem_wifi_backpack
---

# 傀儡挥杖与收料

手持法杖的傀儡可以启动[注魔](infusion-automation.md)。戴上揭示之护目镜后，它会根据[蕴魔观测器](monitor.md)的提示挥杖。若傀儡没有佩戴护目镜，附近也没有观测器，它只会偶尔尝试启动矩阵。

## 让它知道什么时候该挥杖

给法杖装上[AE扳手核心](wrench.md)，拿着法杖右击自己的傀儡。再拿揭示之护目镜右击它。这样它就能向观测器询问配方是否齐全了。

把观测器和符文矩阵都划进傀儡的工作范围。记得给它留条路，它得走进以矩阵为中心的5×5×5范围才能挥杖。

先放好外围材料，再将中央原料放上基座。此后，傀儡每20刻向观测器查询一次备料情况。材料齐全后，它会走到矩阵旁启动注魔。若傀儡一直等候，请确认观测器内放有魔导手册，并检查显示为红色的缺料提示。

## 顺手把成品带回来

用内存卡把傀儡无线背包绑定到存放成品的网络，给傀儡装上背包。<TECEGuideLink page="ae2:items-blocks-machines/wireless_access_point.md">ME无线访问点</TECEGuideLink>要能覆盖中央基座和傀儡取货时走过的地方。

如果傀儡一直捧着成品，看看驱动器里有没有地方存这件物品。装满源质元件的驱动器可放不下一根杖芯。要取下背包，拿傀儡使铃铛潜行右击傀儡。
