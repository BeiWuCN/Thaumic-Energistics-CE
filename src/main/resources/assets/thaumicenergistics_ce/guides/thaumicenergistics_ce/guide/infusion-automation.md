---
navigation:
  title: Infusion Automation
  position: 170
  icon: thaumicenergistics_ce:infusion_provider
item_ids:
- thaumicenergistics_ce:infusion_provider
---

# Infusion Automation

The altar draws essentia from nearby jars and reservoirs before asking an <ItemLink id="thaumicenergistics_ce:infusion_provider" /> for the rest. An <ItemLink id="thaumicenergistics_ce:occult_monitor" /> lets you see what's still missing.

<GameScene zoom="2.35" interactive={true} background="transparent">
  <ImportStructure src="assets/infusion-setup.snbt" />
  <IsometricCamera yaw="205" pitch="30" />
  <LineAnnotation color="#9b78ff" from="1.5 2 5.5" to="3.5 3.5 2.5" alwaysOnTop={true} thickness="0.06" />
  <LineAnnotation color="#f0bd62" from="5.5 2 5.5" to="3.5 3.5 2.5" alwaysOnTop={true} thickness="0.06" />
</GameScene>

Drag the scene around to see the cable behind the two devices. Purple marks the provider, gold the monitor. Connect both to ME within **12 blocks of the matrix** and put a Thaumonomicon in the monitor. The provider takes essentia directly from the network, so there's no tube to attach.

## Making a Primal Staff Core

Build the altar as shown in the Thaumonomicon, with the matrix two blocks above the center pedestal. Form the four diagonal pillars with Salis Mundus. Arrange eight outer pedestals in opposite pairs.

Put a Silverwood Wand Core in the middle and two Primal Charms opposite each other. On the six remaining pedestals place one wand core each of Obsidian, Ice, Quartz, Reed, Blaze and Bone.

The base recipe calls for **32 of each primal aspect and 64 Praecantatio** and has an instability of 8. Check your pack's recipe and empty any extra pedestals. Remember to [empty filled phials](terminals.md) kept in item storage.

Right-click the matrix with your wand. This can start the infusion immediately. The [monitor](monitor.md) shows what the altar needs as it works. Wait for its completion pulse and remove the finished core before loading another batch. A [golem](golem-infusion.md) can handle the wand and collect the result for you.
