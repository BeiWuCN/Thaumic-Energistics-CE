---
navigation:
  title: Essentia Storage
  position: 40
  icon: thaumicenergistics_ce:essentia_cell_1k
item_ids:
- thaumicenergistics_ce:essentia_cell_1k
- thaumicenergistics_ce:essentia_cell_4k
- thaumicenergistics_ce:essentia_cell_16k
- thaumicenergistics_ce:essentia_cell_64k
- thaumicenergistics_ce:essentia_cell_256k
---

# Essentia Storage

An essentia cell fits in the same ME Drive as your item cells. You can mix them freely. Just remember to empty your [phials](terminals.md) first if you want the altar to have access to what's inside.

## Cell capacity

Start with 1,024 bytes. The first aspect takes 8 bytes to keep track of its type. Each of the remaining 1,016 bytes holds 8 points, so you can fit **8,128 points of Ignis** in the cell.

Add Aqua and you spend another 8 bytes on the new type. That leaves room for **8,064 points between them**. You get to decide how much of each, right up until the cell runs out of bytes or reaches 63 types.

Regular cells go up to 256k. MEGA Cells adds sizes from 1M to 256M. If you'd like to keep a whole cell for Ignis, use the <ItemLink id="thaumicenergistics_ce:essentia_cell_workbench" />.

<TECEGuideLink page="ae2:ae2-mechanics/bytes-and-types.md">AE2 · Bytes and types</TECEGuideLink>

## Related guides

- [Essentia Vibration Chamber](vibration-chamber.md)
- [Cell Partitions and Copy Mode](cell-workbench.md)
