---
navigation:
  title: 炼金塔自动化
  position: 160
  icon: thaumicenergistics_ce:alchemy_provider
item_ids:
- thaumicenergistics_ce:alchemy_provider
- thaumicenergistics_ce:alchemy_provider_connection
- thaumicenergistics_ce:wireless_connector
---

# 炼金塔自动化

神秘炼金塔知道一份配方需要多少源质，所以你用不着给每种要素各接一根管道。把<ItemLink id="thaumicenergistics_ce:alchemy_provider" />贴在塔上，选好配方，塔就会通过它从ME网络里取源质。你只要负责往里送催化剂，再想办法接住从正面飞出来的成品。

## 一座塔

<GameScene zoom="2.6" interactive={true} background="transparent">
  <ImportStructure src="assets/alchemy-wired.snbt" />
  <IsometricCamera yaw="22" pitch="22" />
</GameScene>

从下往上放好岩浆块、坩埚和神秘炼金塔。塔本身占2格高。把炼金供应器贴在塔下半部的侧面，正面留给成品。图中的能源接收器需要外部<TECEGuideLink page="ae2:ae2-mechanics/energy.md">供电</TECEGuideLink>，驱动器里则要有存着所需源质的元件。

放入一份催化剂，选中你已经解锁的坩埚配方。等第一件成品从塔里弹出来，你就知道收料的漏斗该放哪儿了。把它放在出口前方低1格的位置，接到箱子上。再往塔下半部空着的一侧接个漏斗，就能连续送入催化剂。

如果催化剂一直留在塔里，看看坩埚有没有加热，塔有没有收到暂停工作的红石信号。还差哪种源质，可以在[源质终端](terminals.md)里查库存。

## 再加一座塔

第二座塔不用再接一条ME线缆。在塔下半部装上<ItemLink id="thaumicenergistics_ce:alchemy_provider_connection" />，让它和第一座塔共用供应器。图中的紫线就是这条无线连接。

<GameScene zoom="2.6" interactive={true} background="transparent">
  <ImportStructure src="assets/alchemy-wireless.snbt" />
  <IsometricCamera yaw="22" pitch="22" />
  <LineAnnotation color="#9b78ff" from="0.5 2 2.5" to="3.68 3.51 2.5" alwaysOnTop={false} thickness="0.06" />
</GameScene>

拿着<ItemLink id="thaumicenergistics_ce:wireless_connector" />，依次潜行右击接收器和供应器。想知道一座塔接到了哪台供应器上，直接右击接收器就能看。

一台供应器最多带8台接收器。接收器要在同一维度、距离供应器32格以内。它们不占频道，每台会给供应器增加5AE/t的待机耗电。供应器本身能缓存1.6kAE。

## 拆掉供应器之前

让塔停止请求源质，等供应器把还没送出去的部分退回原网络，再拆线。已经送到塔里的源质会留在塔里。如果元件满了，拆下供应器时别忘了捡起地上的安瓿。
