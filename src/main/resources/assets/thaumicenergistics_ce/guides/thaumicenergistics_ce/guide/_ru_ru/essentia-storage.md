---
navigation:
  title: Хранение эссенции
  position: 40
  icon: thaumicenergistics_ce:essentia_cell_1k
item_ids:
- thaumicenergistics_ce:essentia_cell_1k
- thaumicenergistics_ce:essentia_cell_4k
- thaumicenergistics_ce:essentia_cell_16k
- thaumicenergistics_ce:essentia_cell_64k
- thaumicenergistics_ce:essentia_cell_256k
---

# Хранение эссенции

В один МЭ-накопитель можно поставить и ячейки для предметов, и ячейки для эссенции. Куда попадёт содержимое пузырька, зависит от вас. Если положить пузырёк в хранилище предметов, он так и останется полным. Чтобы эссенцией мог воспользоваться алтарь, перелейте её через [терминал](terminals.md).

## Вместимость ячейки на 1к

Из 1024 байт первые 8 уйдут на запись типа аспекта. В каждом из оставшихся 1016 байт помещается по 8 единиц эссенции. Если хранить один Ignis, войдёт **8128 единиц**.

Стоит добавить немного Aqua, и на второй тип уйдёт ещё 8 байт. Теперь на оба аспекта остаётся **8064 единицы** в любой пропорции. Всего в ячейке может быть до 63 типов.

Обычные ячейки выпускаются объёмом до 256к, а с MEGA Cells доступны и ячейки от 1М до 256М. Чтобы выделить одну из них под Ignis, понадобится <ItemLink id="thaumicenergistics_ce:essentia_cell_workbench" />.

<TECEGuideLink page="ae2:ae2-mechanics/bytes-and-types.md">AE2 · Байты и типы</TECEGuideLink>

## См. также

- [Вибрационная камера эссенции](vibration-chamber.md)
- [Разметка ячеек](cell-workbench.md)
