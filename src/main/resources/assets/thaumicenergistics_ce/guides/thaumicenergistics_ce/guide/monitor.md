---
navigation:
  title: Occult Monitor
  position: 180
  icon: thaumicenergistics_ce:occult_monitor
item_ids:
- thaumicenergistics_ce:occult_monitor
---

# Occult Monitor

Put a Thaumonomicon in the networked monitor and stand within **10 blocks** to read it. It can see a matrix up to **12 blocks** away, even across a chunk boundary.

While idle, the monitor shows the current stability of the nearby altar. Right-click a matrix with a wand to select it. **A ready recipe starts on that click.** The risk you see beside the recipe is fixed, even if the altar's stability changes.

## Reading a shortage

Follow the arrow from the center item to the result. If no recipe matches, check the center item. If a different recipe matches, check the outer pedestals. A plank marked **1/2** means you need a second plank on another pedestal.

Say the altar needs 150 Ignis. Your jars and reservoirs have 140, so the provider needs 10 from ME. If ME has 4, the display shows a shortage of **6**. Add those through the [terminal](terminals.md). A running infusion will carry on by itself. If it never started, use the wand again.

On success the monitor emits a **strength 15** redstone pulse for **10 ticks**. Use this pulse to trigger collection from the center pedestal.
