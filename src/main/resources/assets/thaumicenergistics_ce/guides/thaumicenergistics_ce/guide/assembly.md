---
navigation:
  title: Arcane Assembly
  position: 150
  icon: thaumicenergistics_ce:arcane_assembler
item_ids:
- thaumicenergistics_ce:arcane_assembler
- thaumicenergistics_ce:knowledge_core
- thaumicenergistics_ce:knowledge_inscriber
---

# Arcane Assembly Chamber

The Arcane Assembly Chamber makes the recipes on its Knowledge Core available to the ME crafting system. It can supply the Vis for those recipes itself, so the crafting CPU only has to schedule the ingredients.

## Teaching the chamber a recipe

Put a **Knowledge Core** in the upper right slot of the Knowledge Inscriber. Lay out the recipe for an ME Essentia Cell Housing after unlocking it in the Thaumonomicon, check the result and save it. Move the core to a connected chamber. With a free <TECEGuideLink page="ae2:items-blocks-machines/crafting_cpu_multiblock.md">Crafting CPU</TECEGuideLink>, you can now order housings from your terminal just like any other craftable item. The five upgrade slots on the right hold up to four Acceleration Cards and one Vis Connection Card.

## Recipe limits

The limits apply to **one craft** after armor discounts. It can spend up to 300 Vis and holds 50 points of each primal aspect separately. A Vis Connection Card raises those limits to **2,700 Vis** and **128 per aspect**.

Each crystal costs two points of its aspect. A recipe calling for 32 Ignis crystals needs 64 Ignis. Without the card it won't fit, even if you order just one. With the card and 50 Ignis on hand, the chamber accepts the job and waits for 14 more.

If a [relay](vis-relay.md) supplies Ignis, those 14 have to come from the relay. For aspects it doesn't supply, one point of aura fills one point of one reserve.
