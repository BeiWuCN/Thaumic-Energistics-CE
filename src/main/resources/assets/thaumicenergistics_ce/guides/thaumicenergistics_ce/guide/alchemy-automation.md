---
navigation:
  title: Thaumatorium Automation
  position: 15
  parent: thaumicenergistics_ce:automation.md
  icon: thaumicenergistics_ce:alchemy_provider
item_ids:
- thaumicenergistics_ce:alchemy_provider
- thaumicenergistics_ce:alchemy_provider_connection
- thaumicenergistics_ce:wireless_connector
---

# Thaumatorium Automation

A <ItemLink id="thaumicenergistics_ce:alchemy_provider" /> feeds a Thaumaturge Thaumatorium from ME storage. The tower chooses the recipe and requests its aspects. A separate item path supplies catalysts and collects the output.

## Build the Tower

<GameScene zoom="2.6" interactive={true} background="transparent">
  <ImportStructure src="assets/alchemy-wired.snbt" />
  <IsometricCamera yaw="22" pitch="22" />
</GameScene>

1. Stack a magma block, a crucible, and a Thaumatorium in that order from bottom to top. Leave room above the Thaumatorium for its upper half.
2. Leave the front of the tower clear for the result. Place the Alchemy Provider against one side of the lower half of the tower and cable the provider to your powered ME network. The scene shows an energy acceptor and drive. Supply the acceptor with power and put an essentia cell in the drive.
3. Put a catalyst in the tower and select an unlocked crucible recipe in its interface. Check the required aspects in the essentia terminal. The tower requests them as it runs.
4. Once one craft works, feed catalysts into the side of the lower half with a hopper. Put a hopper one block below the space in front of the tower to collect ejected items, then direct it into a chest or import those items into ME.

## Use a Wireless Receiver

<GameScene zoom="2.6" interactive={true} background="transparent">
  <ImportStructure src="assets/alchemy-wireless.snbt" />
  <IsometricCamera yaw="22" pitch="22" />
  <LineAnnotation color="#9b78ff" from="0.5 2 2.5" to="3.68 3.51 2.5" alwaysOnTop={false} thickness="0.06" />
</GameScene>

The purple line shows the wireless link. Connect the ME cable only to the provider. The receiver uses no ME channel. The provider stores up to 1.6 kAE.

1. Place an <ItemLink id="thaumicenergistics_ce:alchemy_provider_connection" /> against the side of the lower half of the tower. Place the cabled provider within 32 blocks in the same dimension.
2. Hold the <ItemLink id="thaumicenergistics_ce:wireless_connector" /> and sneak-right-click the receiver first, then the provider. Right-click the receiver with the tool to check its link.

## If It Stops

- Check the heat source, catalyst, selected recipe, and whether a redstone signal is pausing the tower.
- Check that the provider is connected to a powered ME network and that the network contains the requested aspect. The source provider must be loaded for a wireless receiver to draw from ME.
- When the tower stops requesting an aspect, the supplier returns any undelivered essentia to ME as storage becomes available. While the provider is offline or the receiver is unlinked, undelivered essentia stays in the block. Breaking the block discards its buffer. Essentia the tower already accepted stays in the tower.
