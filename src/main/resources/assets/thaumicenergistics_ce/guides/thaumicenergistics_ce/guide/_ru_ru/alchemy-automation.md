---
navigation:
  title: Автоматизация алхимии
  position: 160
  icon: thaumicenergistics_ce:alchemy_provider
item_ids:
- thaumicenergistics_ce:alchemy_provider
- thaumicenergistics_ce:alchemy_provider_connection
- thaumicenergistics_ce:wireless_connector
---

# Автоматизация алхимии

Выберите знакомый рецепт для тигля. Катализатор понадобится подать в тауматорий, а эссенцию по его запросу выдаст <ItemLink id="thaumicenergistics_ce:alchemy_provider" />.

<GameScene zoom="2.6" interactive={true} background="transparent">
  <ImportStructure src="assets/alchemy-wired.snbt" />
  <IsometricCamera yaw="22" pitch="22" />
</GameScene>

На блок магмы поставьте тигель, а над ним оставьте два блока по высоте для тауматория. К нижней половине тауматория сбоку приставьте поставщик и подведите к нему МЭ-кабель. На схеме питание поступает через приёмщик энергии, а эссенция хранится в ячейке в накопителе.

Положите в тауматорий один катализатор и выберите рецепт. Готовый предмет вылетит вперёд. Поставьте воронку на блок ниже того места, куда он падает. Через вторую воронку сбоку подавайте катализаторы в нижнюю часть тауматория.

## Один поставщик на несколько тауматориев

<GameScene zoom="2.6" interactive={true} background="transparent">
  <ImportStructure src="assets/alchemy-wireless.snbt" />
  <IsometricCamera yaw="22" pitch="22" />
  <LineAnnotation color="#9b78ff" from="0.5 2 2.5" to="3.68 3.51 2.5" alwaysOnTop={false} thickness="0.06" />
</GameScene>

У каждого тауматория вместо поставщика ставится приёмник. Для соединения понадобятся:

- <ItemLink id="thaumicenergistics_ce:alchemy_provider_connection" />
- <ItemLink id="thaumicenergistics_ce:wireless_connector" />

Возьмите соединитель и, удерживая Shift, щёлкните правой кнопкой сначала по приёмнику, затем по поставщику. Отпустите Shift и щёлкните по приёмнику ещё раз, чтобы проверить связь. На схеме она показана фиолетовой линией.

К одному поставщику можно подключить до восьми приёмников в том же измерении в радиусе 32 блоков. Каждый расходует ещё 5 АЕ/т, зато отдельный канал ему не нужен. Запас энергии поставщика составляет 1,6 кАЕ.

Если подача прервалась, проверьте, загружен ли чанк поставщика и нет ли у тауматория сигнала красного камня. Перед разборкой дайте поставщику вернуть остатки в сеть. Если ячейки полны, подберите выпавшие пузырьки. Уже полученная эссенция останется в тауматории.
