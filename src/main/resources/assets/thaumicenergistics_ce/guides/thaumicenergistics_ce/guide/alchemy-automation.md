---
navigation:
  title: Alchemy Automation
  position: 160
  icon: thaumicenergistics_ce:alchemy_provider
item_ids:
- thaumicenergistics_ce:alchemy_provider
- thaumicenergistics_ce:alchemy_provider_connection
- thaumicenergistics_ce:wireless_connector
---

# Thaumatorium Automation

Pick a crucible recipe you've researched. The Thaumatorium will ask an <ItemLink id="thaumicenergistics_ce:alchemy_provider" /> for the essentia it needs, leaving you with just two items to move around: the catalyst going in and the result coming out.

<GameScene zoom="2.6" interactive={true} background="transparent">
  <ImportStructure src="assets/alchemy-wired.snbt" />
  <IsometricCamera yaw="22" pitch="22" />
</GameScene>

Stack a magma block, a crucible and the two-block-tall Thaumatorium as shown. Put the provider against the side of the lower half, hook it up to ME and leave the front clear. Power the Energy Acceptor and put a stocked essentia cell in the drive.

Insert one catalyst and select the recipe in the tower. Watch where the result lands. Put a hopper **one block below that space** to catch the next one and feed more catalysts in through the side of the lower half.

## Sharing a provider

<GameScene zoom="2.6" interactive={true} background="transparent">
  <ImportStructure src="assets/alchemy-wireless.snbt" />
  <IsometricCamera yaw="22" pitch="22" />
  <LineAnnotation color="#9b78ff" from="0.5 2 2.5" to="3.68 3.51 2.5" alwaysOnTop={false} thickness="0.06" />
</GameScene>

Replace the provider at the tower with an <ItemLink id="thaumicenergistics_ce:alchemy_provider_connection" />. The purple line goes to the cabled provider, up to 32 blocks away in the same dimension. With the <ItemLink id="thaumicenergistics_ce:wireless_connector" />, sneak-right-click the receiver, then sneak-right-click the provider. Right-click the receiver normally to check the link.

One provider serves up to eight receivers. Each adds 5 AE/t and uses no extra channel. The provider buffers 1.6 kAE. Keep it loaded and check for a redstone signal at the tower if it stops asking for essentia.

Before disconnecting, let the provider return any undelivered essentia to the network. If storage is full, collect the phials when you break it. Anything already delivered stays in the tower.
