---
navigation:
  title: 源質儲存
  position: 40
  icon: thaumicenergistics_ce:essentia_cell_1k
item_ids:
- thaumicenergistics_ce:essentia_cell_1k
- thaumicenergistics_ce:essentia_cell_4k
- thaumicenergistics_ce:essentia_cell_16k
- thaumicenergistics_ce:essentia_cell_64k
- thaumicenergistics_ce:essentia_cell_256k
---

# 源質儲存

源質儲存元件的容量同時受位元組數和要素種類數限制。同一張元件存放的種類越多，留給源質的空間就越少。

## 位元組和種類

源質元件也遵循<TECEGuideLink page="ae2:ae2-mechanics/bytes-and-types.md">AE2的位元組與種類</TECEGuideLink>裡講的規則。每種要素要用8位元組記錄種類，餘下的空間每位元組能裝8點源質。拿一張有1024位元組的1k元件來說：

- 只存火，能裝(1024−8)×8＝8128點。
- 再存一種水，火和水合起來能裝(1024−16)×8＝8064點。

每張元件最多存**63種**要素。到了這個數，還有空位也只能往裡添已有的要素。想存第64種，給驅動器再添一張元件就行。

如果佔地方的是幾種用量特別大的源質，就值得換張大元件了。普通元件從1k到256k，裝有MEGA Cells時還可以做1M到256M的元件。

## 分區

你也許不想讓幾千點火源質擠佔其他要素的空間。把一張空元件放進<ItemLink id="thaumicenergistics_ce:essentia_cell_workbench" />，用火源質安瓿點一下分區槽，裝回驅動器後它就只收火了。要一次設定好幾張元件，見[複製分區](cell-workbench.md)。

## 相關教學

- [源質諧振倉](vibration-chamber.md)
- [源質元件分區與複製](cell-workbench.md)

<TECEGuideLink page="ae2:ae2-mechanics/bytes-and-types.md">AE2 · 位元組與種類</TECEGuideLink>
