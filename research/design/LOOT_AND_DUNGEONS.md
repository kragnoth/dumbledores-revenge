# Loot and generated dungeons (job D)
Marks: **[M]** measured for this page, **[R]** read (source linked), **[G]** general knowledge. Unmarked tables and sentences are proposals. Sources: Hallmarked at commit [`f9c47af`](https://github.com/kragnoth/Hallmarked/tree/f9c47af7dc72f44745fac6ed4ecc679cb48653e8) (MIT, same author as this game, so names and rules may be reused) and this repository at `d1774a1`.
## 1. The most useful findings
1. **Gear can be a plain int too.** Give each graded piece its own number from `1 << 20` up, pointing into a saved book on the server. Bags, chests, drops, belts and funnels already move `int`s and need no new format. Section 3.
2. **Without protected walls a dungeon has no order.** In 6,000 generated test dungeons a player who digs got into rooms behind locked gates in all 6,000. With a warded shell and locked gates it happened in none, and every room could still be reached with the keys. [M]
3. **TNT cannot open obsidian, but a hand can.** 0 of 60 charges opened an obsidian wall (resistance 14); all of 60 opened stone, basalt and meteor. [M] Digging has no hardness: any breakable block goes at one click. [R `GameServer.handle`] So a resistance number is not enough; the server must refuse the dig.
4. **Loot has almost nothing to improve yet.** There is no health, damage, digging time, worn gear or enemy. [R] Reach, walking, jumping and pick-up range can work first; section 4 marks what each affix waits for.
5. **There is room for 5 floors below land and 3 to 4 below the sea.** [M] The world is 128 high, so endless depth needs another world, later.
6. **A generated chest would be empty today.** `Use` creates a new empty chest, and breaking an untouched one gave only the chest itself. [M] One function, `chestAt`, has to fill it first. Section 7.
7. **Block numbers are scarce.** 82 of 128 are used [M] and slabs and stairs are coming. Dungeons should take at most 12.
8. **Adding dungeons through `Terrain.VERSION` would set every existing world aside.** [R `Storage.setAsideIfOutdated`] Use a per-world switch instead. Section 3.
## 2. What to take from Hallmarked
| Idea | In Hallmarked | In Jaffa |
|---|---|---|
| Grades | Shoddy, Common, Journeyman, Masterwork, Gearwrought [R [GRADES](https://github.com/kragnoth/Hallmarked/blob/f9c47af7dc72f44745fac6ed4ecc679cb48653e8/docs/GRADES.md)] | keep names, affix counts and roll ranges |
| Stored rolls | an item keeps 0 to 1 per affix, not the final number, so later balancing also reaches old items [R GRADES] | keep, as one byte per roll |
| Workmanship | base stats roll in a band set by the grade, shown as 1 to 10 [R [WORKMANSHIP](https://github.com/kragnoth/Hallmarked/blob/f9c47af7dc72f44745fac6ed4ecc679cb48653e8/docs/WORKMANSHIP.md)] | keep |
| Unappraised finds, salvage, altar | good finds stay hidden until appraised; scrap by grade; one gamble per piece [R [LOOT_LOOP](https://github.com/kragnoth/Hallmarked/blob/f9c47af7dc72f44745fac6ed4ecc679cb48653e8/docs/LOOT_LOOP.md)] | keep; the altar stands only deep in dungeons |
| Sets | bonuses by pieces worn, smart drops, trade-in of spares [R [SETS](https://github.com/kragnoth/Hallmarked/blob/f9c47af7dc72f44745fac6ed4ecc679cb48653e8/docs/SETS.md)] | keep, one set per dungeon theme |
| Luck | shifts grade weights in a straight line, 15 % per point [R GRADES] | replace by one number, danger (section 4) |
| 53 qualities, charms, cantrips, inlays, fusions, parcels | extra layers [R [README](https://github.com/kragnoth/Hallmarked/blob/f9c47af7dc72f44745fac6ed4ecc679cb48653e8/README.md)] | leave out at first: one item should be readable at a glance |
## 3. Identity: how one piece of gear stays itself
**Number ranges.** 0 nothing; 1-127 blocks; 128 and up materials; `block + 4096` is reserved for eighths of a block (told by the main session, not in the code yet); **`1 << 20` and up: one single piece of gear**, never reused.

```java
public final class Gear {                       // core, pure
    public static final int FIRST = 1 << 20;
    public static boolean is(int item) { return item >= FIRST; }
    /** rolls and work are 0..255. title: two word numbers, or -1. special: unique or set piece, or -1. seed decides the altar. */
    public record Piece(int id, short base, Grade grade, byte flags, short wear, short special, int title, long seed, byte[] work, short[] affixes, byte[] rolls) {}
    public enum Grade { SHODDY, COMMON, JOURNEYMAN, MASTERWORK, GEARWROUGHT, UNIQUE, SET }   // append only
    // flags: 1 unappraised, 2 tempered, 4 found (not crafted)
}
final class GearBook {                          // server
    private final Map<Integer, Gear.Piece> all; private int next = Gear.FIRST;   // next is saved
    Gear.Piece make(...); Gear.Piece get(int id); void replace(Gear.Piece p); void destroy(int id);
}
```
Rejected: an item object everywhere (touches every message, machine, recipe, screen and save at once) and stats packed into a `long` (six affixes with rolls do not fit).

**Rules that keep it safe**
1. The count of a gear number is always 1, and it is in exactly one place: a bag, a worn slot, a chest or a drop.
2. The client can never name gear into being: `Give`, and `Throw`/`Use` with `bag=false`, refuse it. Today a free throw of 5 makes 5 new items [M]; for gear that would copy a unique piece.
3. `Items.valid` stays "is a stackable thing" and stays false for gear (it already is [M]). Each place that uses it (`Stow`, `Use` twice, `Throw`, `give`, `Storage.loadBag` and the client's pick-block [R]) then chooses on purpose whether gear is welcome too.
4. A new message, `ToClient.GearInfo(id, base, grade, flags, wear, special, title, work, affixes, rolls)`, is sent before the first `Bag`, `Chest` or `Drop` that names an id, and again when the piece changes. For an unappraised piece affixes and rolls are left empty, so a changed client cannot peek. `seed` is never sent.

| Place | What happens to an id from `1 << 20` | Change |
|---|---|---|
| `Items.name` | throws `ArrayIndexOutOfBounds` [M] | gear branch first; ask the book for the full name |
| Bag, chest, belt, press, smelting | work as they are; a piece takes one of the 48 kinds in a chest [R] | none |
| Piles on the ground | only equal ids merge, so gear never does [R `tickDrops`] | keep gear longer than 5 minutes; when over 800 drops, remove stackables first |
| Funnel filter | would let through that one piece only | compare by filter class: same grade for gear |
| Crushing wheels | `crush` returns null [R] | gear gives scrap (section 5) |
| Crafter | refused as long as `Items.valid` is false [R] | keep it so |
| Hotbars file | stores names, for all worlds together [R `Main.saveHotbars`] | save 0 for gear; keep gear slots with the player in the world |
| `Renderer.item` | looks up a list by `id - 128` [R] | draw the base, tinted by grade |

**Saves.** New file `gear.bin`: version, `next`, count, then the pieces. A trial record without `seed` averaged 20 bytes (28 with it, calculated); 100,000 pieces took 2.0 MB. [M]
- Bag text (`idxcount`) and `machines.bin` keep their layout, because ids are still ints. Old worlds simply have no `gear.bin`.
- Write `gear.bin` **before** `machines.bin` and the players, so a crash leaves unused pieces, never names without a piece.
- On load: an id without a piece is dropped with a log line; an id found twice stays in the first place read (chests, then drops, then bags). Players are read when they join, so check again then.
- An older build silently loses gear from a bag [M]. It also accepts any negative version of `machines.bin` [R], so a new number there would not stop it. Make the loader refuse versions it does not know now, before gear exists.
- Pieces that nothing names are removed once at start-up, after reading **all** player files, also of people who are offline.

**Dungeons in old worlds.** Write `dungeons=1` into `level.properties` only when a world is created. `Terrain` gets it as a setting; a world without it generates as before. No version change.
## 4. Grades, danger and affixes
**Danger** `D = floor - 1 + tier`, 0 to 8. Tier by distance from the home region: 0 below 800 blocks, 1 below 1,600, 2 below 3,200, 3 beyond. A secret adds 1, the heart adds 2. The weight of a grade is `base x growth^D`:
| Grade | Colour | Base | Growth | Affixes | Affix roll | Workmanship band | Durability | Scrap |
|---|---|---|---|---|---|---|---|---|
| Shoddy | grey | 20 | 0.75 | 1 flaw | 0-100 % | 0-35 % | x0.75 | 1 |
| Common | white | 45 | 0.88 | none | - | 15-70 % | x1 | 1 |
| Journeyman | blue | 27 | 1.10 | 1-2 | 0-60 % | 30-80 % | x1.1 | 2 |
| Masterwork | yellow | 7.6 | 1.35 | 3-4 | 25-85 % | 50-95 % | x1.25 | 4 |
| Gearwrought | gold | 0.4 | 1.50 | 5-6 | 60-100 % | 70-100 % | x1.5 | 8 |

Affix counts, both bands, durability and scrap are Hallmarked's [R GRADES, WORKMANSHIP, LOOT_LOOP, README]; weights and growth are new. Resulting chances in percent [M, calculated]:
| D | Shoddy | Common | Journeyman | Masterwork | Gearwrought | Scrap per piece |
|---|---|---|---|---|---|---|
| 0 | 20.0 | 45.0 | 27.0 | 7.6 | 0.4 | 1.7 |
| 2 | 12.0 | 37.3 | 34.9 | 14.8 | 1.0 | 2.2 |
| 4 | 6.3 | 27.0 | 39.5 | 25.2 | 2.0 | 2.7 |
| 6 | 2.9 | 17.0 | 38.9 | 37.4 | 3.7 | 3.3 |
| 8 | 1.2 | 9.5 | 34.0 | 49.3 | 6.0 | 3.8 |

Scrap per piece was corrected after the loot core was built: 600,000 finds each, iron gear, with the bonus for workmanship from section 5. [M] The first version left the bonus out, so the scrap in the dungeon table of section 6 is about a sixth too low.

Crafted gear always uses D 0, with Masterwork and Gearwrought at half weight, so finding stays exciting and crafting stays useful. Material caps: wood at most Journeyman with rolls up to 40 %, stone up to 60 % [R LOOT_LOOP]; iron has no cap.

**Workmanship** scales the base: damage x0.80-1.30, digging speed x0.85-1.20, armour x0.80-1.25 [R WORKMANSHIP]. The display shows `1 + round(9 x average)`. What a sword becomes, times its plain damage and swing speed, 100,000 rolls each [M]:
| Grade | Low (5 %) | Middle | High (95 %) | Best seen |
|---|---|---|---|---|
| Shoddy | 0.73 | 0.80 | 0.87 | 0.88 |
| Common | 0.89 | 1.01 | 1.14 | 1.15 |
| Journeyman | 0.98 | 1.12 | 1.27 | 1.39 |
| Masterwork | 1.13 | 1.30 | 1.48 | 1.66 |
| Gearwrought | 1.30 | 1.48 | 1.64 | 1.74 |

The better grade usually wins, but not always: a Common sword beat a Journeyman one in 20 % of pairs, a Masterwork a Gearwrought in 12 %. [M] Keep total gear power below x2, so that new materials still matter.

**Affixes.** An item never takes two from one group. Slots: W weapon, D digger, H head, B body, F feet. "Waits for" says what the game needs first.
| Prefix | Group | Slots | Range | Weight | Waits for |
|---|---|---|---|---|---|
| Honed / Heavy | edge | W | +4-14 % / +8-22 % damage | 10 / 6 | health |
| Balanced | tempo | W D | +3-10 % swing speed | 8 | swing |
| Quarrier's | bite | D | +8-25 % digging speed | 10 | digging time |
| Long-hafted | reach | W D | +0.3-1.0 block | 5 | nothing |
| Magpie's | pick-up | all | +0.5-2.0 blocks | 5 | nothing |
| Lamplit | light | D H | light 4-9 | 5 | moving light |
| Riveted / Padded | plate / knock | H B F / H B | +3-10 % armour / 5-15 % less knock-back | 10 / 7 | health |
| Fleet / Sprung | walk / jump | F | +3-9 % speed / +0.15-0.5 block | 8 / 6 | worn gear |

| Suffix | Group | Slots | Range | Weight | Waits for |
|---|---|---|---|---|---|
| of Keeping | wear | all | +15-50 % durability | 8 | wear |
| of Fortune | luck | all | +0.2-0.8 danger for ore and chest rolls | 4 | loot tables |
| of the Mole | deep | D | +10-30 % digging below y 30 | 8 | digging time |
| of Echoes | echo | D | a hit sounds hollow within 3-8 blocks of a secret | 5 | dungeons, sound |
| of Embers / Bleeding | ignite / bleed | W | 8-20 % chance | 6 / 6 | enemies |
| of the Reaper | leech | W | heal 1-3 per kill | 4 | enemies |
| of Vigour | health | H B F | +1-4 health | 9 | health |
| of the Tide / Soft Landing | swim / fall | H F / F | +10-30 % swim speed / 20-50 % less fall damage | 6 / 7 | worn gear / health |
| of the Salamander / Reprisal | burn / reprisal | H B F / B | 15-40 % less fire damage / 10-25 % returned | 7 / 5 | health |

Flaws: Warped (W, -5 to -15 % damage), Dull (D, -8 to -20 % digging), Brittle (all, -20 to -40 % durability), Leaden (H B F, -2 to -6 % speed). Every slot has at least 3 prefix and 3 suffix groups, so 100,000 Gearwrought rolls (20,000 per slot) all found 5 affixes. [M] Keep that as a test. An affix whose "waits for" is missing has weight 0; it never appears as a dead line. Limits over all worn gear: reach +1.5, walking +25 %, jump +0.75, digging x2, pick-up +4. `inReach` must use the player's own reach, and the server must apply the limits.
## 5. After the find
**Appraisal.** Found Masterwork and better is unappraised: grade colour and base show, affixes sleep. Free at a marking bench; the walk home is the drum roll.

**Salvage.** Only found gear gives scrap; crafted gear gives none, by hand, by crushing wheels or at the altar, or planks would become scrap without end. Scrap by grade, -1 for workmanship 1-3 (never below 1), +1 for 7-9, +2 for 10 [R WORKMANSHIP]. By hand at the bench, or let crushing wheels do it at 75 %, rounded down but at least 1. Funnels filter by grade, so a belt can sort a haul and crush the poor pieces: loot becomes something to build a machine for.
| Use of scrap | Cost |
|---|---|
| Mend a quarter of the durability | 1, or 2 from Masterwork up |
| Roll one chosen affix again (new affix, same grade) | 4, then 8, 16, 32 on the same piece |
| Craft with a stamp: at least Journeyman | 6 |
| Steady the altar: 10 points of Marred or Shattered become Silent | 12 |

**Ashen altar.** Only on floor 3 and deeper, so you must carry the piece down and back. One use per piece, for good. It takes one ember, found only from floor 3 on. No uniques or sets. All odds are shown before you confirm.
| Result | Low flame | High flame | Effect |
|---|---|---|---|
| Ascend | 25 | 40 | one grade up, affixes and workmanship rolled again; at Gearwrought: Forbidden |
| Forbidden | 25 | 30 | a sixth or seventh affix with a price, e.g. +25 % digging but it eats durability twice as fast |
| Marred | 30 | - | adds a flaw |
| Silent | 20 | - | nothing |
| Shattered | - | 30 | the piece is gone and leaves twice its scrap (none if it was crafted) |

The low flame is Hallmarked's table [R LOOT_LOOP]; the high flame is new. Fine work helps: good results x `1 + (W - 5.5) x 0.08`, bad ones x `1 -` the same [R WORKMANSHIP]. In percent [M, calculated]:
| Workmanship | Low: ascend / forbidden / marred / silent | High: ascend / forbidden / shattered |
|---|---|---|
| 1 | 17 / 17 / 44 / 22 | 30 / 22 / 48 |
| 5 | 24 / 24 / 31 / 20 | 39 / 29 / 32 |
| 10 | 32 / 32 / 18 / 19 | 48 / 36 / 17 |

The result comes from the piece's own `seed`, not from a running random number, so quitting without saving cannot buy a second try.

**Uniques**: fixed stats, one rule-bending effect, one line of lore, 1 % of found gear with a matching base, once per dungeon at most. First four:
| Unique | Base | Effect |
|---|---|---|
| The Foreman's Whistle | iron hammer | belts you stand on run twice as fast |
| Wellspoken | iron shovel | digging next to water never lets the water in for 10 seconds |
| Last Shift | iron pickaxe | the more worn it is, the faster it digs, up to +40 % |
| Quiet Fuse | iron sword | right click puts out lit TNT |

**Sets**: four pieces, one set per theme, only from floor 3 of that theme, 8 % of gear there. Bonuses at 2, 3 and 4 pieces: a stat, a comfort, an ability (Forge: lava light, less burning, walk on lava for 3 seconds). 60 % of set drops pick a piece you lack [as R SETS]; two spares buy a missing one. With 9 deep pieces per full run, 20,000 trials [M]:
| Set chance | Pure luck: median / slowest tenth | With smart drops and trade |
|---|---|---|
| 6 % | 14 / 27 runs | 8 / 14 |
| **8 %** | 11 / 21 | **6 / 11** |
## 6. Dungeons
**Where.** At landmarks first, because players already walk towards them. In 2,880 landmark cells over five seeds half were empty; counts and ground heights [M]:
| Landmark (found) | Theme | Shell / own stone | Traps | Floors |
|---|---|---|---|---|
| Obsidian altar (353) | Black Vault: silent, runes, crystal light | obsidian, basalt / marble | darts, floor that gives way | 5 |
| Oil pool, oil seep (255 + 212) | Buried Hall: sandstone, sand, oil. The seep near home is the starter | sandstone / claystone | loose sand, TNT floors | 5; starter 3 |
| Blood shrine (249) | Red Cistern: pools, stepped rings | cobblestone, rune / stone | red pools, spikes | 5 |
| Crater field (158) | Star Pit: dark brick, meteor glow, low light; entry down the crater | shale, meteor / iron ore | falls, darts | 3-4 |
| Volcano (110) | The Forge: built round the lava pipe | basalt / obsidian | lava gutters, belts into spikes | 5 |
| Sea pagoda (43) | Undercroft: redwood posts, screens; stairs down inside the stilts | stone, redwood / marble | rooms that flood | 3-4 |
| Giant tree island (39) | Root Cellar: roots as pillars | dirt behind logs / amber stone | spikes, falling earth | 3-4 |
| Oil geyser (40), slime island | none: the oil tank fills the ground; the island floats | | | |

Floors = `(ground - 7) / 8`, at most 5. Median ground is 53 at land sites, and 40 to 41 in the sea and in craters. [M] For lands without a landmark, later: one-floor places on their own grid (swamp crypt, redwood stump, snow cellar, plains barrow). The Moon-style brick dungeon of [the MoonQuest notes](../notes/moonquest/082-107.md) (dark, cannot be dug, boss drops the key) [R] is the model for the Star Pit.

**Shape.** A floor is 5 x 5 cells of 12 x 12 x 8 blocks, 60 x 60 in all; a room fills a cell, 10 x 10 x 6 inside. Landmark centres stay 90 blocks from the edge of their 320 cell [R `Terrain`], so a dungeon never crosses it, and because 320 = 20 chunks each chunk has one cell to ask. The four fixed landmarks near home are not centred that way, so every chunk checks them too. For the Forge the middle cell stays empty: the lava pipe is 3.6 blocks in radius [R `Structures`].

**Making a floor** (from the world seed and the landmark only, so any chunk can be made first):
1. From the stairs, walk 4 to 6 rooms without crossing. The last room holds the stairs down (on the last floor: the heart). Its door is a **locked gate**.
2. Hang 3 to 5 side rooms on what is before the gate. The dead end furthest from the stairs holds the **key**; other dead ends hold treasure.
3. Add 1 or 2 secret rooms behind a **weak wall**.
4. Neighbours in the same zone get an extra door (20 %) or weak wall (20 %): loops and shortcuts, never past a gate.
5. If the walk is stuck, start again with the next random numbers.

Tested with 1,000 seeds each for 3, 4 and 5 floors, with and without the empty middle [M]:
| Floors | Rooms (least-most) | Treasure | Secrets | On the needed way | Layout / filling the blocks |
|---|---|---|---|---|---|
| 3 | 31.5 (25-38) | 5.5 | 4.5 | 62 % | 0.05 / 0.08 ms |
| 5 | 52.3 (44-60) | 9.1 | 7.5 | 62 % | 0.04 / 0.12 ms |

No layout failed; 3 to 10 % needed another try. One chunk of land takes 1.2 ms to make [M], so dungeons cost next to nothing. The trial used plain rooms and simple stair holes, not the text rooms, and ran outside the game. 52 rooms are a long evening; ship 3 floors first.

**Rooms** are text: [rooms.txt](../../core/src/main/resources/dungeon/rooms.txt) has 17, read by `jaffa.core.dungeon.RoomSet`. A script checked that all four doors of each connect on foot with steps of one block, without entering spikes, liquid or giving floors, and that each chest, key, altar and heart can be reached. [M] It does not judge the traps. The first check found a brazier blocking a door in one room; it is fixed.

**Walls you can break, and walls you cannot**
| Wall | Rule | How you know |
|---|---|---|
| Shell: outer blocks of every room | the server refuses digging, and explosions skip it, while the dungeon is sealed | a row of runes at knee height; a dull thud and a line of text |
| Weak wall | breaks by hand or TNT; leads only to a secret or a room of the same zone | one stone that does not belong: cobblestone in stone, claystone in sandstone |
| Furniture, pillars, braziers | break freely, also as a weapon: TNT, sand, water | |
| Gate | opens with this floor's key, for everyone, for good | a lock with the floor's sign |
| After the heart is taken | **the seal falls: everything can be dug**, and the place is yours to quarry or live in | the runes go dark |

Building inside is allowed: bridging spikes is clever, and no block passes a gate. The check needs no new block: `Dungeon.sealed(x, y, z)` is worked out from the seed, plus one saved bit per dungeon. Break, explosions, falling sand and running liquids must all ask it; `set` is the one place they share [R].

**Traps** show themselves before they hurt, hit enemies too, and can be taken apart for parts. Spikes and darts wait for health; these work with rules we have [R `tickTnt`, `settle`, `Fluids`, `Gears`]:
| Trap | Sign | Built from | Beat it by |
|---|---|---|---|
| Powder room | plate, dark dust in the floor cracks | TNT lit by a plate | jump over, or dig out the TNT and keep it |
| Sand clock | grains falling | sand, a support that vanishes | build a roof, dig out |
| Flood | wet lines on the wall | a spring behind a gate | block the inlet, swim |
| Belt line | the noise of a motor | belts, motor, spikes | walk against it, break a shaft, take the motor |
| Lava gutter | glow through a grate | lava behind a gate | pour water: it turns to stone |

Generated machines need care: `Gears` keeps parts outside the chunk [R], so the server must add them when it first makes a chunk with machines in it.

**Why go deeper**
| Floor | New here |
|---|---|
| 1-2 | supplies, first keys; from 2 false floors, sand and powder rooms |
| 3 | embers, the altar, set pieces |
| 4 | gear with one affix above its normal limit (+15 %) |
| 5, or the last | the heart: choose 1 of 3 pieces at danger +2, never below Journeyman; the seal falls; a rubbing marks the next unopened dungeon one tier up |

A lift by the heart opens a way back to the entry, so nobody walks 5 floors home. Contents: dead end 1 piece, secret half a piece on average, other rooms 5 % and supplies. A full clear, 3,000 runs each [M]:
| Tier, floors | Pieces | Masterwork | Gearwrought | Scrap | Runs to the first Gearwrought: median / slowest tenth |
|---|---|---|---|---|---|
| 0, 3 | 9.3 | 1.7 | 0.16 | 19 | 4 / 15 |
| 0, 5 | 15.0 | 3.1 | 0.31 | 32 | 3 / 8 |
| 3, 5 | 14.8 | 5.3 | 0.63 | 41 | 2 / 4 |

The slowest tenth waits too long on small dungeons: from the 6th heart without Gearwrought, each heart adds 1 danger until one drops.

**New blocks, 12**: dungeon brick, mossy brick, gate, brazier, bars, spikes, pressure plate, dart stone, key stand, marking bench, ashen altar, heart. Themes come from blocks we have.
## 7. Data and code (new files, pure where possible)
```java
public final class Dungeon {                                   // core; the same from any chunk, on server and in tests
    public record Room(int id, int floor, int cx, int cz, int zone, Role role, int layout, int turn) {}
    public record Join(int a, int b, Kind kind, int key) {}    // DOOR, GATE, WEAK, STAIRS
    public record Plan(Landmark mark, Theme theme, int floors, List<Room> rooms, List<Join> joins) {}
    public static Plan plan(Landmark m, int floors, long seed);
    static void build(Plan p, Canvas c);                       // after caves and ores, before trees
    public static boolean shell(Plan p, int x, int y, int z);
    public static Room roomAt(Plan p, int x, int y, int z);
}
public final class RoomSet { static List<Layout> read(Reader in); }   // core/src/main/resources/dungeon/rooms.txt
public final class Loot {
    public static double[] odds(double danger);
    public static Gear.Piece roll(long seed, int id, int base, double danger);
    public static Map<Integer, Integer> supplies(long seed, Dungeon.Theme t, int floor);
}
```
Server, `dungeons.bin`: per dungeon the landmark position, a bit per opened gate, seal broken, heart taken. `chestAt(key)` replaces every direct look into the `chests` map: `Use`, funnels, breaking, explosions. If a generated chest has no entry it makes one and fills it from `mix(world seed, position)`. Opened chests already keep an entry, also when empty, so nothing refills; a chest placed by a player gets its entry in `set` before anyone asks [R]. In multiplayer `/seed` lets people calculate loot: mix in a secret number from `level.properties`.
## 8. Build order
| Step | Contents | Needs | Done when |
|---|---|---|---|
| 1 | `Gear`, `GearBook`, `gear.bin`, `GearInfo`; safe handling in bag, chest, drop, funnel, hotbar; `/gear` command | tools (being added) | tests 1-6 |
| 2 | `Loot.odds`, workmanship, affixes that wait for nothing, name and colours, tooltip | 1, digging time | tests 7-10 |
| 3 | `Dungeon.plan`, room reader, one theme (Buried Hall, 3 floors), seal, gates, weak walls | per-world switch | tests 11-16 |
| 4 | Chest contents, secrets, heart with choice, marking bench, salvage by hand and by crusher | 2, 3 | tests 17-19 |
| 5 | Traps from existing rules, floors 4-5, altar, embers | 4 | test 20 |
| 6 | Health, enemies, worn gear, the remaining affixes, guards | mobs | |
| 7 | Other themes, sets, uniques, one-floor places | 5; sets need worn gear | |
| 8 | Endless dungeon in another world | other worlds | |

Steps 1 and 3 do not depend on each other and can be built at the same time.
## 9. Tests without graphics
| # | Test | Passes when |
|---|---|---|
| 1 | move a piece bag, drop, belt, funnel, chest, bag, 1,000 random moves | exactly one place holds it, count 1, all stats equal |
| 2 | save, load, save again | both files are byte for byte equal |
| 3 | load a world without `gear.bin`; a bag with an unknown id; one id in a chest and a bag | no crash; dropped; kept once |
| 4 | `Give`, free `Throw` and free `Use` with a gear id | nothing appears |
| 5 | every id-taking function with 0, 127, 128, 4097, `1 << 20`, -1 | no exception |
| 6 | the fake client gets an unappraised piece | `GearInfo` came first and has no affixes |
| 7 | `odds(D)` for D 0 to 8 | sums to 1; Masterwork and Gearwrought always rise, Shoddy always falls |
| 8 | 20,000 rolls per slot and grade | affix counts and ranges right, no group twice |
| 9 | same seed, same piece; saved order of grades and affixes against a fixed list | equal |
| 10 | gear power | no roll above x2; limits hold with the best gear everywhere |
| 11 | 1,000 plans per theme | none fails; every room can be reached with the keys |
| 12 | **digger test**: fill outward from the surface through everything that can be broken | no room behind a closed gate is entered |
| 13 | the same with the seal off | rooms are skipped, or the test itself is broken |
| 14 | the chunks of a dungeon made in two different orders | equal blocks |
| 15 | every layout, turned and mirrored | 10 x 10, doors connected, chests reachable |
| 16 | 50 TNT charges at a gate and at the shell; then take the heart and try again | nothing breaks; then it does |
| 17 | break, blow up, funnel out and open an untouched chest | same contents each way, never twice |
| 18 | crush 1,000 pieces | scrap agrees with the table |
| 19 | quit without saving after an altar, load, try again | same result |
| 20 | trigger each trap with the fake player, and take it apart first | it works; it stays quiet |
## 10. How this was measured, and what was not
Java programs outside the repository, run against the compiled game classes: landmark census (five seeds), TNT against walls (60 charges each), item handling, 6,000 dungeon plans filled into blocks and searched, loot trials. They are not committed; tests 7, 8, 11, 12 and 13 replace them. Timings are from one 4-core cloud machine.
**Not measured:** how any of it feels, how long a run takes, the traps, and the look. Nothing here has been built into the game or seen on screen. Hallmarked was read, not run. All numbers for weights, costs and ranges are first guesses to be tuned by playing.
