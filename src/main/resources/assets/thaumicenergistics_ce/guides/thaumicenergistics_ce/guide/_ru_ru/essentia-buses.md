---
navigation:
  title: МЭ-шины для эссенции
  position: 80
  icon: thaumicenergistics_ce:essentia_access_card
item_ids:
- thaumicenergistics_ce:essentia_access_card
---

# МЭ-шины для эссенции

<ItemLink id="thaumicenergistics_ce:essentia_access_card" /> позволяет обычным шинам AE2 работать с эссенцией. Вставьте карту в шину и установите шину на ту сторону банки, к которой можно подвести трубку для эссенции.

## Направление передачи

Шина импорта переносит эссенцию в сеть, а шина экспорта забирает её из сети. Рассмотрим банку с Ignis.

- <ItemLink id="ae2:import_bus" /> заберёт Ignis из банки и отправит в ячейки. Так удобно освобождать банки у печи.
- <ItemLink id="ae2:export_bus" /> будет пополнять банку из сети. Укажите Ignis в фильтре шины.
- <ItemLink id="ae2:storage_bus" /> оставит Ignis в банке. В терминале он прибавится к запасу из ячеек. Если отсоединить шину, из списка пропадёт ровно столько, сколько было в банке.

Если поставить на одну банку и импорт, и экспорт того же аспекта, эссенция пойдёт по кругу. Чтобы вовремя остановить печь, [следите за запасом в сети](level-emitter.md).

<TECEGuideLink page="ae2:ae2-mechanics/import-export-storage.md">AE2 · Шины импорта, экспорта и хранения</TECEGuideLink>
