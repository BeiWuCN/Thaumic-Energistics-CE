---
navigation:
  title: 自動化注魔
  position: 170
  icon: thaumicenergistics_ce:infusion_provider
item_ids:
- thaumicenergistics_ce:infusion_provider
---

# 自動化注魔

罐子裡的源質不夠做完一次注魔時，<ItemLink id="thaumicenergistics_ce:infusion_provider" />能從ME網路裡補上差額。旁邊那本攤開的書是<ItemLink id="thaumicenergistics_ce:occult_monitor" />。它能告訴你祭壇上還缺什麼，做完了還會發出紅石訊號。

<GameScene zoom="2.35" interactive={true} background="transparent">
  <ImportStructure src="assets/infusion-setup.snbt" />
  <IsometricCamera yaw="205" pitch="30" />
  <LineAnnotation color="#9b78ff" from="1.5 2 5.5" to="3.5 3.5 2.5" alwaysOnTop={true} thickness="0.06" />
  <LineAnnotation color="#f0bd62" from="5.5 2 5.5" to="3.5 3.5 2.5" alwaysOnTop={true} thickness="0.06" />
</GameScene>

圖中紫線連著供應器，金線連著觀測器。拖動場景就能看到祭壇背後的線纜。

## 接到現有的祭壇上

如果還沒有祭壇，照魔導手冊擺好四角的柱子，用世界鹽讓它們成形。符文矩陣放在中央奧術基座正上方2格，外圍基座儘量成對擺放。

把兩臺裝置接入ME網路，放在符文矩陣周圍12格內。往觀測器裡放一本魔導手冊，走到離它10格以內，書上方就會顯示祭壇的穩定度。

## 做一根元始杖芯

這張配方正好用到8個外圍基座。把它們擺成相對的4對，選其中一對，各放1個元始魔力。剩下的6個基座各放一種杖柄，分別是黑曜石、寒霜、石英、甘蔗、烈焰和白骨杖柄。中央基座上放銀樹杖柄。

這次注魔的基礎消耗是風、火、水、地、秩序和混沌各32點，外加64點魔力，一共256點。附近罐子和源質庫裡已經有的部分，供應器就不用再從網路裡取了。

用法杖右擊符文矩陣後，[蘊魔觀測器](monitor.md)會顯示這座祭壇的配方。**材料齊全時，儀式會立即開始。** 若元始魔力旁顯示1/2，表示祭壇上只有1個元始魔力，請在相對的基座上補放另1個。

儀式進行中缺了源質，直接往網路裡補就行。如果儀式還沒開始，補齊材料後再右擊矩陣。

## 取走成品

注魔成功時，觀測器會發出持續10刻的15級紅石訊號。你可以用它觸發收料裝置，等中央基座空出來再放下一份原料。儀式失敗時沒有這個訊號。

也可以讓[傀儡](golem-infusion.md)代你揮杖。給它裝上綁定好的傀儡無線背包，讓<TECEGuideLink page="ae2:items-blocks-machines/wireless_access_point.md">ME無線訪問點</TECEGuideLink>覆蓋祭壇，它還能把成品送回ME物品庫存。

## 相關教學

- [蘊魔觀測器](monitor.md)
- [傀儡揮杖與收料](golem-infusion.md)
