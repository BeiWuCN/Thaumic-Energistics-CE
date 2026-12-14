---
navigation:
  title: Essentia Buses
  position: 80
  icon: thaumicenergistics_ce:essentia_access_card
item_ids:
- thaumicenergistics_ce:essentia_access_card
---

# Moving Essentia with ME Buses

An <ItemLink id="thaumicenergistics_ce:essentia_access_card" /> lets AE2's import, export and storage buses transfer essentia. Install the card in the bus and attach the bus to a face of the jar that accepts essentia connections.

## Moving essentia and storing it

Import and export are relative to the network. For example, on a jar of Ignis:

- An <ItemLink id="ae2:import_bus" /> **empties** the jar into your cells. Put one at the end of a distillation line.
- An <ItemLink id="ae2:export_bus" /> **fills** the jar. Set its filter to Ignis and your network will keep topping it up.
- An <ItemLink id="ae2:storage_bus" /> **leaves the Ignis in the jar**. Open a terminal and you'll see it alongside the Ignis in your cells. Disconnect the bus and that much disappears from the list.

An import bus and an export bus set to the same aspect on the same jar will circulate it indefinitely. To stop the furnace when you have enough, try a [level emitter](level-emitter.md).

<TECEGuideLink page="ae2:ae2-mechanics/import-export-storage.md">AE2 · Import, export and storage buses</TECEGuideLink>
