---
navigation:
  title: 源質與奧術自動化
  position: 140
  icon: thaumicenergistics_ce:alchemy_provider
---

# 源質與奧術自動化

一般合成由分子裝配室依合成樣板執行。奧術配方還需要Vis，因此要將配方寫入知識核心，交給能供魔的<ItemLink id="thaumicenergistics_ce:arcane_assembler" />執行。以下以ME源質元件外殼為例。

## 把奧術配方交給合成CPU

在<ItemLink id="thaumicenergistics_ce:knowledge_inscriber" />裡把已經解鎖的配方寫進知識核心，再把核心放進聯網的[奧術裝配室](assembly.md)。接下來就和<TECEGuideLink page="ae2:ae2-mechanics/autocrafting.md">AE2自動合成指南</TECEGuideLink>裡一樣了。選中終端裡的外殼，輸入數量，確認合成計劃。<TECEGuideLink page="ae2:items-blocks-machines/crafting_cpu_multiblock.md">合成CPU</TECEGuideLink>負責安排原料，裝配室負責供魔，做好的外殼會回到網路。

若在終端找不到外殼，請先切換到顯示可合成物品的模式。若其他可合成物品都正常顯示，請確認知識核心已記錄外殼的配方，並檢查配方所需的Vis是否超過裝配室的單次合成上限。

## 鍊金和注魔

[神秘鍊金塔](alchemy-automation.md)和[注魔祭壇](infusion-automation.md)透過各自的供應器從ME網路抽取源質。供應器只輸送源質，催化劑需另行送入鍊金塔，注魔材料則要放到對應的基座上。

若要讓合成CPU在庫存不足時自動補充源質，先用[輸入匯流排](essentia-buses.md)將蒸餾所得的源質送回網路，再將每份原料的實際產量寫入[蒸餾樣板](distillation-patterns.md)。
