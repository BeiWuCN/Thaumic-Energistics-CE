---
navigation:
  title: 鍊金塔自動化
  position: 160
  icon: thaumicenergistics_ce:alchemy_provider
item_ids:
- thaumicenergistics_ce:alchemy_provider
- thaumicenergistics_ce:alchemy_provider_connection
- thaumicenergistics_ce:wireless_connector
---

# 鍊金塔自動化

神秘鍊金塔知道一份配方需要多少源質，所以你用不著給每種要素各接一根管道。把<ItemLink id="thaumicenergistics_ce:alchemy_provider" />貼在塔上，選好配方，塔就會透過它從ME網路裡取源質。你只要負責往裡送催化劑，再想辦法接住從正面飛出來的成品。

## 一座塔

<GameScene zoom="2.6" interactive={true} background="transparent">
  <ImportStructure src="assets/alchemy-wired.snbt" />
  <IsometricCamera yaw="22" pitch="22" />
</GameScene>

從下往上放好岩漿塊、坩堝和神秘鍊金塔。塔本身佔2格高。把鍊金供應器貼在塔下半部的側面，正面留給成品。圖中的能源接收器需要外部<TECEGuideLink page="ae2:ae2-mechanics/energy.md">供電</TECEGuideLink>，驅動器裡則要有存著所需源質的元件。

放入一份催化劑，選中你已經解鎖的坩堝配方。等第一件成品從塔裡彈出來，你就知道收料的漏斗該放哪兒了。把它放在出口前方低1格的位置，接到箱子上。再往塔下半部空著的一側接個漏斗，就能連續送入催化劑。

如果催化劑一直留在塔裡，看看坩堝有沒有加熱，塔有沒有收到暫停工作的紅石訊號。還差哪種源質，可以在[源質終端](terminals.md)裡查庫存。

## 再加一座塔

第二座塔不用再接一條ME線纜。在塔下半部裝上<ItemLink id="thaumicenergistics_ce:alchemy_provider_connection" />，讓它和第一座塔共用供應器。圖中的紫線就是這條無線連線。

<GameScene zoom="2.6" interactive={true} background="transparent">
  <ImportStructure src="assets/alchemy-wireless.snbt" />
  <IsometricCamera yaw="22" pitch="22" />
  <LineAnnotation color="#9b78ff" from="0.5 2 2.5" to="3.68 3.51 2.5" alwaysOnTop={false} thickness="0.06" />
</GameScene>

拿著<ItemLink id="thaumicenergistics_ce:wireless_connector" />，依次潛行右擊接收器和供應器。想知道一座塔接到了哪臺供應器上，直接右擊接收器就能看。

一臺供應器最多帶8臺接收器。接收器要在同一維度、距離供應器32格以內。它們不佔頻道，每臺會給供應器增加5AE/t的待機耗電。供應器本身能快取1.6kAE。

## 拆掉供應器之前

讓塔停止請求源質，等供應器把還沒送出去的部分退回原網路，再拆線。已經送到塔裡的源質會留在塔裡。如果元件滿了，拆下供應器時別忘了撿起地上的安瓿。
