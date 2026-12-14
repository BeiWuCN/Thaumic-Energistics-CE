---
navigation:
  title: 用ME匯流排輸送源質
  position: 80
  icon: thaumicenergistics_ce:essentia_access_card
item_ids:
- thaumicenergistics_ce:essentia_access_card
---

# 用ME匯流排輸送源質

輸入匯流排將罐中的源質移入ME儲存元件，輸出匯流排則從網路補充罐中的源質。若要讓網路直接存取罐中的源質，可以使用儲存匯流排。以下以蒸餾爐旁收集火源質的罐子為例。

把匯流排裝線上纜上，貼住罐子能存取源質的一面，再給它裝上<ItemLink id="thaumicenergistics_ce:essentia_access_card" />。和<TECEGuideLink page="ae2:ae2-mechanics/import-export-storage.md">AE2匯流排指南</TECEGuideLink>裡一樣，輸入和輸出都是以ME網路為準的。

## 把罐子騰出來

<ItemLink id="ae2:import_bus" />會把火源質抽進網路。只要[元件](essentia-storage.md)還有空間，爐子就能繼續往這隻罐子裡送源質。要是罐子一直很滿，暫停進料，看看液面有沒有下降。匯流排的過濾設定和元件的分區都得允許火源質透過。

## 把罐子當作儲存

換成<ItemLink id="ae2:storage_bus" />，終端裡同樣能看到火源質，罐子卻還是滿的。從終端取走一瓶，罐子裡才少10點。這樣，原先接在罐子上的管道和ME網路就能共用這罐源質。

## 把罐子裝滿

<ItemLink id="ae2:export_bus" />做的事正好相反。把過濾條件設為火要素，它就會從網路裡取火源質裝進罐子。給需要從管道吸取源質的裝置供料時，這很方便。

如果你想控制的是爐子什麼時候進料，可以用<ItemLink id="thaumicenergistics_ce:essentia_level_emitter" />[控制進料漏斗](level-emitter.md)。
