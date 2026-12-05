---
navigation:
  title: 炼金塔自动化
  position: 15
  parent: thaumicenergistics_ce:automation.md
  icon: thaumicenergistics_ce:alchemy_provider
item_ids:
- thaumicenergistics_ce:alchemy_provider
- thaumicenergistics_ce:alchemy_provider_connection
- thaumicenergistics_ce:wireless_connector
---

# 炼金塔自动化

<ItemLink id="thaumicenergistics_ce:alchemy_provider" /> 可以从 ME 库存向炼金塔发配源质。炼金塔负责选择配方和请求要素，催化剂的投入和产物的收集走独立的物品路线。

## 搭建炼金塔

<GameScene zoom="2.6" interactive={true} background="transparent">
  <ImportStructure src="assets/alchemy-wired.snbt" />
  <IsometricCamera yaw="22" pitch="22" />
</GameScene>

1. 从下往上放置岩浆块、坩埚和炼金塔。炼金塔占两格高，放置时顶部要留空。
2. 留出塔的正面作为产物出口。把炼金供应器贴在塔下半部的一侧，用线缆接入供电的 ME 网络。示意图用能源接收器和驱动器。给接收器供电，并在驱动器里放入源质存储元件。
3. 在塔的界面里放入催化剂并选中已解锁的坩埚配方。到源质终端核对配方要求的要素，炼金塔开工后会按需请求。
4. 先确认单次合成能完成，再用漏斗从下半部侧面送入催化剂。在正面出口前方的下方放漏斗，接住弹出的产物，再送入箱子或导回 ME。

## 无线接线

<GameScene zoom="2.6" interactive={true} background="transparent">
  <ImportStructure src="assets/alchemy-wireless.snbt" />
  <IsometricCamera yaw="22" pitch="22" />
  <LineAnnotation color="#9b78ff" from="0.5 2 2.5" to="3.68 3.51 2.5" alwaysOnTop={false} thickness="0.06" />
</GameScene>

紫线表示无线绑定。接收器不占用频道，ME 线缆只接供应器。供应器内置 1.6 kAE 缓存。

1. 把 <ItemLink id="thaumicenergistics_ce:alchemy_provider_connection" /> 贴在塔下半部的侧面。炼金供应器接 ME，放在同一维度、距离接收器 32 格以内。
2. 手持 <ItemLink id="thaumicenergistics_ce:wireless_connector" />，先潜行右击接收器，再潜行右击供应器。绑定后可用工具普通右击接收器查看连接信息。

## 不开工时检查

- 确认塔下方的热源、催化剂和已选配方，并检查塔是否被红石信号暂停。
- 确认供应器已接入供电的 ME 网络，且网络中有当前请求的要素。无线发配还需要供应器所在区块已加载。
- 塔停止请求后，未交付的源质会在 ME 有空间时退回。供应器离线或无线接收器解绑时，未交付的源质留在方块内。拆除方块会丢弃它的缓存。已经被炼金塔接收的源质仍保留在塔内。
