---
navigation:
  title: Level Emitter
  position: 90
  icon: thaumicenergistics_ce:essentia_level_emitter
item_ids:
- thaumicenergistics_ce:essentia_level_emitter
---

# ME Essentia Level Emitter

The ME Essentia Level Emitter compares the network's stock of one aspect with a threshold and outputs a redstone signal. A hopper stops transferring items while powered, so connecting the two gives you a simple way to control a furnace.

## Keeping 500 Ignis in stock

Feed coal to the furnace through the hopper.

Connect the emitter to a cable with its redstone output facing the hopper. Select Ignis, enter **500** and choose the mode that emits when the amount is **at or above** the setting. Use an [import bus](essentia-buses.md) to bring the Ignis back into the network.

At 500 the hopper locks. Use a single point and the hopper can feed the furnace again. You'll often end up with a little more than 500, since anything already in the furnace still gets processed.
