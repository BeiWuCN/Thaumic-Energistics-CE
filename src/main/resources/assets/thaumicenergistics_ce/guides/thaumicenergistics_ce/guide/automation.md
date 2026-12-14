---
navigation:
  title: Autocrafting
  position: 140
  icon: thaumicenergistics_ce:alchemy_provider
---

# Autocrafting

AE2 uses the outputs of a recipe to decide which device can fulfill a crafting request. An Arcane Assembly Chamber supplies this information from a Knowledge Core. For machines such as the alchemical furnace, you specify the inputs and outputs in a processing pattern.

## Arcane workbench recipes

For example, record the recipe for an ME Essentia Cell Housing on a Knowledge Core in the <ItemLink id="thaumicenergistics_ce:knowledge_inscriber" /> and put the core in the <ItemLink id="thaumicenergistics_ce:arcane_assembler" />. The [chamber](assembly.md) advertises the recipe to the network and takes care of the Vis when you order the housing.

## Machines outside the network

For an alchemical furnace, use a **processing pattern**. A <TECEGuideLink page="ae2:items-blocks-machines/pattern_provider.md">Pattern Provider</TECEGuideLink> sends the item to the furnace. An [import bus](essentia-buses.md) brings the essentia back. The [distillation encoder](distillation-patterns.md) lets you tell the crafting CPU which aspects to expect.

## Supplying essentia to machines

A [Thaumatorium](alchemy-automation.md) can request essentia while you feed it catalysts. An [infusion altar](infusion-automation.md) can do the same, though you'll still need something to put the ingredients on the pedestals.
