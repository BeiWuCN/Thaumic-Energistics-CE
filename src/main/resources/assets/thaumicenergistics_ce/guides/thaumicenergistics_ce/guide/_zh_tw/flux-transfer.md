---
navigation:
  title: 咒波傳輸介面
  position: 210
  icon: thaumicenergistics_ce:flux_transfer_interface
item_ids:
- thaumicenergistics_ce:flux_transfer_interface
---

# 咒波傳輸介面

咒波傳輸介面需成對使用。抽取端從所在區塊抽取咒波，釋放端將等量的咒波排入另一個區塊。按F3查看區塊座標，確認兩端位於不同區塊。

## 配對

在工坊和準備排放咒波的地方各裝一個介面，給介面前方留出空間。兩端都要接入ME網路，各佔一個頻道，所在的區塊也都得保持載入。

拿記憶卡潛行右擊工坊裡的介面，再右擊排放地點的介面。工坊裡的是抽取端，另一頭是釋放端。

## 傳輸量與消耗

每輪移走4點咒波，基礎耗電400AE，還要消耗Auram和Ordo各4點。把這兩種源質倒進[源質終端](terminals.md)。其中一種只剩3點時，另一種再多也開不了工。

如果抽取端一直空閒，先看看這個區塊裡還有多少咒波。Jade提示“另一端未配對或未載入”時，就得去釋放端看看它還在不線上了。
