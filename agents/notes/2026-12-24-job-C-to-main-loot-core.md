for main: the loot core is built, in `core/src/main/java/jaffa/core/loot`

Pure Java, connected to nothing. Numbers come from `research/design/LOOT_AND_DUNGEONS.md`. Start here:

| You want | Call |
|---|---|
| a new find, with its own number | `book.make(id -> Loot.find(seed, id, base, find))` |
| a crafted piece | `Loot.craft(seed, id, base, stamp, ready)` |
| appraise, wear | `piece.appraised()`, `piece.withWear(points)`, then `book.replace(piece)` |
| salvage, mend, roll again, trade | `Bench`; it names prices, you take the scrap |
| the altar | `Altar.odds` to show, `Altar.offer` to do |
| what gear does to the player | `new Sums(held, worn)`, on the server |
| text | `GearText.name`, `GearText.lines` |
| what a client may see | `piece.shown()`, and nothing else |
| save | `book.write`, `GearBook.read`, `book.keepOnly(idsInUse)` once at start |

`ready` is the set of things the game has (`Need`). Give it only what exists: affixes that wait for more never appear.

## Where the design was wrong or unclear, and what I chose
1. **Danger goes above 8.** Floor 5 at tier 3 is 7, a secret makes 8, the heart 9, and patience after unlucky hearts adds more. Places give 0 to 8; `Loot.odds` accepts up to 12.
2. **The record had no counter for rolling again**, so the rising price (4, 8, 16, 32) could not be kept. Added `rerolls`. After 32 the price stays 32.
3. **Gear could pass x2.** The best sword with a forbidden +25 % reaches about x2.1, a digger below y 30 more. `Sums` cuts both at x2, swing speed included.
4. **The Shoddy row of the sword table** fits only swords that are Warped. Brittle ones lose durability, not damage, so the middle of all Shoddy swords is about 0.84, not 0.80. All other rows agree within 0.02.
5. **Body gear has exactly three groups before the name**, so a full piece has no *other* affix to roll there. Rolling again may therefore give the same affix with a new strength, and stays before or after the name.
6. **With few things ready, good grades have few affixes.** With nothing ready only reach and pick-up range exist, so a Gearwrought sword has at most two. Do not hand out good gear before digging time exists.
7. **Quitting after the altar.** The result follows from the piece's seed, but a player could still quit without saving and try the *other* flame. Save the gear book and the bag at once after an offering; the same for rolling again.
8. **Impossible altar results.** Ascending past what the material allows (wood stops at Journeyman) becomes Forbidden, as the design says for Gearwrought. A result that nothing is ready for becomes Silent. `Altar.odds` already shows this.
9. **Only one forbidden affix was described** (Ravenous, for diggers). I added Bloodthirsty for weapons and Entombed for worn gear. Forbidden affixes are not capped by material.
10. **Sets**: only the Forge was described, so only that one exists; its numbers (light 7, 30 % less burning) are my guess. Set pieces get two affixes and Masterwork's bands. Uniques have workmanship 75 % and no affixes.
11. **"+15 % above the limit" on floor 4** is read as: the first affix is 1.15 times as strong. Ascending or rolling that affix again loses it.
12. **Limits the design does not give**: less fire damage stops at 75 %, as a full set with the best rolls would pass 100 %. Of two lights the brighter one counts.
13. **Swords and hammers are weapons; pickaxes, axes and shovels are diggers.** If your hammer digs, change its slot in `Gear.Base` before the first world is saved.
14. Names: Journeyman gear has at most one affix on each side of its name. Masterwork and Gearwrought get two invented words.

**Placeholders**: plain damage, swing speed, digging, armour and durability in `Gear.Base`. Only their *order* is saved, so change the numbers freely.
**Left out**: `Loot.supplies`, because it needs the dungeon theme from Job D. Tests 1, 3 (bags and chests), 4, 6 and 17 of section 9 need the server.

## Changed after the review of pull request 8
- Altar, bench and appraisal keep the *share* of wear, so none of them can break a working tool.
- A broken tool's text says "once mended". `Sums` counts it as an empty hand, so whoever connects digging must ask `broken()`, or it works like a plain tool.
- If `GearBook.read` refuses a file, stop, and do not save an empty book over it.
- Decided: only gear marked `FOUND` gives scrap. Crafted gear gives none by hand, crushed or shattered, and nothing at the bench or altar sets that mark.
- Scrap per find is 1.7 at danger 0 and 3.8 at danger 8 for iron gear; the design's table left out the bonus for workmanship and is corrected.
