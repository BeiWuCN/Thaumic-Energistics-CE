---
navigation:
  title: 蒸餾樣板
  position: 110
  icon: thaumicenergistics_ce:distillation_encoder
item_ids:
- thaumicenergistics_ce:distillation_encoder
---

# 蒸餾樣板

蒸餾樣板記錄每份原料能為ME網路提供多少源質。只有樣板列出的產物全數回到網路，合成CPU才會將工作標記為完成。例如，樣板列出了2種源質，卻只有1種接回網路，即使蒸餾爐已經停爐，合成CPU仍會等待另一種源質。

## 測量實際產量

為收集罐接上[輸入匯流排](essentia-buses.md)。暫停向蒸餾爐進料，並關閉其他生產或消耗同種源質的裝置。等管道和罐子排空後，記下源質終端中各種源質的庫存。

將1份原料放入蒸餾爐。等罐子再次排空，比較蒸餾前後的庫存。每種源質增加的數量就是樣板中對應的產量。如果某種源質的庫存沒有增加，請檢查收集它的罐子是否已接上網路。

## 編碼

將空白樣板放入<ItemLink id="thaumicenergistics_ce:distillation_encoder" />，從JEI將原料圖示拖至輸入欄。這樣就能指定原料，無須消耗物品。選取要回收的源質，分別填入剛才測得的產量，再編碼為<TECEGuideLink page="ae2:items-blocks-machines/patterns.md">處理樣板</TECEGuideLink>。

將<TECEGuideLink page="ae2:items-blocks-machines/pattern_provider.md">樣板供應器</TECEGuideLink>對準蒸餾爐的進料口，插入樣板。現在可以從終端訂購樣板中列出的源質。若蒸餾結束後工作仍未完成，請在合成狀態中查看尚未入庫的源質，檢查對應的收集罐和輸入匯流排。
