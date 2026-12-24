# The history under the grass

Written 2026-12-24 against `origin/main` at `b610e87`. **[M]** measured with a trial of about 100 lines of Java on the game's own `Terrain`. **[C]** read in our code. **[W]** read on the web. Everything else is a proposal. The names, signs and texts are our own. The idea of simulating a history before play begins, with nations that found, fight and vanish, is known from Dwarf Fortress [W 1]; only the idea is used.

## In one minute
Each world has a past of about 1,200 years. Five to seven nations settle, make things, rob each other and disappear. The day the player arrives, nobody is left. What stands is what they built; what lies in the chests is what they made or **stole**. A fine piece carries the list of its owners. The last name on it is the player's.

> **Moss Crown, Iron Helmet**
> Made in Othwen, 591
> Taken by Xotubo, 661. Taken back, 765. Taken again, 812
> Taken by Dolusk, 896. Lost 1156
> **Taken by you, 1242**

That chain was not written by hand: it came out of seed 14 [M]; only the kind of thing, a helmet, is my choice. The player is the next thief in a long line. That is the whole tone: dry, a little guilty, never a sermon.

**It is cheap.** Making the terrain object, asking 121 places for their land and running the history took about 2 ms on average and 6 ms at worst (480 seeds, several runs) [M]. The same seed gave the same history in all 500 seeds [M].

## 1. The ages
Fixed by the year, so that a player learns to date a wall by looking at it.

| Age | Years | Built with | Things left behind |
|---|---|---|---|
| Quiet | 0 to about 40 | nothing | nothing; the land as it is |
| Hearths | to 249 | field stone, earth, bone, flint | stone circles, cairns, painted hides, flint blades |
| Bronze | 250 to 549 | big rough blocks, first bricks | step mounds, altars, cast bells, bronze tools |
| Roads | 550 to 849 | cut stone, roof tiles, bridges | bridges, wells, waystones, mills, coins |
| Banners | 850 to about 1090 | towers, glass, iron | towers, armour, banners, machines |
| The Emptying | the last century | repairs with planks | doors shut, chests half packed |

**The Emptying has no explanation.** Nations that are still alive at the end shrink and leave within about 90 years, one after the other. Boards over windows, a cart loaded and left, one mill still turning. That fits [the empty farm village](FARM_VILLAGE.md). Do not explain it in a text anywhere; players will do that better.

## 2. The nations
Not peoples with traits, but **ways of building**. There are eight, one for each land. A world gets five to seven nations (middle: six [M]), the first four always of different ways. Ocean has none.

| Way | Homeland | Main stone / second | Colours | Sign | Known for | Names sound like |
|---|---|---|---|---|---|---|
| Field | plains | limestone / roof tile | wheat, brick red | an ear of wheat | mills, granaries, lanes | Lormer, Bredwick |
| Wood | forest | cobblestone / planks | dark green, cream | a leaf with three points | halls, bows, carved posts | Othwen, Elaswen |
| Fen | swamp | claystone / shale | black, moss | an eel in a ring | stilts, bells, lamp oil | Plugush, Domulm |
| Dune | desert | sandstone / marble | ochre, deep blue | a half sun | buried halls, glass, oil | Quezesk, Zakush |
| Frost | snow | stone / basalt | white, iron blue | a hook | iron, long walls, cairns | Skurgar, Hrolinn |
| Giantwood | redwood | redwood / stone | rust, black | a ring in a ring | bridges, big gears | Dolusk, Terock |
| Vine | jungle | mossy stone / amber stone | jade, yellow | a stair | step mounds, gold | Xotubo, Nepoxa |
| Glimmer | magic forest | marble / silverwood | silver, violet | an open eye | crystal, runes, clocks | Lunys, Myvora |

- **One sign, two colours, one stone.** The sign must read at 8x8 pixels: on a brick, a coin, a button, a banner, the corner of an item picture. Three pieces of information are enough to know a nation at a glance, and more would be forgotten.
- **Names** are built from three syllables of the way, and a name that is not allowed is simply drawn again. See "Which names are allowed" below.
- **No way is evil or better.** Who wins is luck and size.

### Which names are allowed
The first syllables made 1,900 names. All were read. The ways of the desert, the jungle and the magic forest came out too close to real languages and names (Tarim, Tonali, Ariel), and "Haram", "Hammer" and "Londen" were in there as well. So some **syllables were changed**, and what is left goes through a rule and a list.

| Way | First | Middle | Last | Allowed |
|---|---|---|---|---|
| Field | Bre Mo We Ta Lo Hu | l r m n d | den ley wick mer dow | 81 |
| Wood | El O Fa Ny Si Ve | r l th n s | wen ash orn ith ael | 184 |
| Fen | Mu Glo Ub Do Plu Sho | g b m d l | mok ulm og ush umb | 151 |
| Dune | Za Que Es Ke Tu Vo | r z h m k | eth ush esk une ark | 222 |
| Frost | Sk Hro Ga Ji Ul Sta | v r k l d | gar inn holt ekk ur | 305 |
| Giantwood | Do Ha Bo Gru Te Ro | r m rr nd l | dun ock usk und ost | 99 |
| Vine | Xo To Ca Yo Pa Ne | l c t p n | ubo eri oxa imu alu | 88 |
| Glimmer | Ae Lu I Se My Vi | l v ss n r | iel ume ai ora ys | 83 |

If the first syllable ends in a consonant, one of a e i o u comes after it. Together 1,213 names, all different, at most 8 letters.

- **Rule 1, clumsy:** no two letters twice in a row (Ubub), no stammering start (Mum), no heap of consonants (ndd, rrd), never three equal letters. As a pattern: `(..)\1|^([^aeiouy])[aeiouy]\2|[^aeiouy]dd|rrd|(.)\3\3`
- **Rule 2, silly or rude parts:** toxa sith fath shog bush bom ham nepal romun bum pub dum dog anal stalin tard lol mom mug welley senor gog
- **The list, 217 names:** Aeliel Aelora Aerai Aeriel Aerora Aerys Boldun Bolock Bolund Bordun Borund Bredley Bremden Bremley Brenden Brenley Brerley Caleri Calimu Calubo Caneri Capalu Caperi Catalu Cateri Dolush Domost Dorund Elanorn Elanwen Elarwen Elathorn Elerith Elilorn Elinorn Elisael Elorwen Fanorn Fanwen Farash Gadur Galinn Gargar Garinn Garur Gavgar Gavur Grumost Haldun Handost Hardun Harund Hrodgar Hrokur Hudley Huldow Hulley Humley Hummer Hunden Hunley Hunwick Hurden Hurdow Hurley Ilai Ilora Ilys Inai Inora Inys Irai Iriel Irora Irys Issai Ivai Ivora Ivys Jilinn Kehark Kemark Kerark Keresk Kereth Kerune Kezune Lodden Lomden Lomley Lommer Londen Londow Lonley Lonwick Lorden Lordow Lunai Lunora Lurai Lurora Lussai Lussora Luvai Luviel Modley Molden Molley Monden Monley Morden Mordow Morley Mormer Mulog Mylai Mylys Mynai Myriel Myrys Netalu Neteri Olorn Olwen Orwen Paceri Paleri Palimu Panimu Panoxa Panubo Pateri Plugulm Quemark Rolund Romdun Romost Selai Selora Selys Senai Serai Serora Sevai Sevys Sholog Silorn Sinorn Sirith Skadinn Skalholt Skarholt Skarinn Skidekk Skodinn Skolinn Skovgar Stadekk Stadholt Stadur Stakur Stargar Starinn Stavinn Tadden Tadley Talden Talley Tamden Tamley Tammer Tanden Tanley Tanmer Tarley Terost Terund Toloxa Tolubo Tonalu Toneri Topalu Toperi Topoxa Tuhark Tumark Turark Turune Tuzune Uludgar Velash Verith Vilai Vilora Vinai Vinora Vinys Virai Viriel Virora Virume Virys Vokune Wedden Weddow Wedley Welden Welmer Wenden Werden Werley Wermer Xolubo Yolubo Yopalu Zamark Zaresk

**How they were checked [M].** Every name was read by me, and compared by script with the names and other spellings of 237,941 towns and villages (GeoNames, places from about 500 people [W 2]), the names of all languages (ISO 639-3 [W 3]) and all countries. No name that is left is on any of these lists. Not checked: family names, brands, characters in books and films beyond those I know, and what a name means in other languages. Some are still one letter away from a real town, as any short name will be.

## 3. How the history is made
**The map.** 11 x 11 cells of 320 blocks, the grid the landmarks already use [C], with the start in the middle: 3,520 blocks across. Each cell has at most one holder at a time. Further out, each such square has a history of its own, made when somebody first gets near. Nations do not cross from one square to the next.

**Seats.** The first nation sits in one of the nine cells round the start if one of them fits, so there is always something near. The others prefer to be about three cells from the next one: close enough to quarrel.

**One turn is ten years.** The chances per nation and turn in the trial:

| Event | Chance | What it does |
|---|---|---|
| Spread | 22 % | takes a free cell next door; after 500 with a road |
| Great work | 5 % | the landmark or a large ruin of a cell gets this nation as builder; once per cell |
| Famous piece made | 6 % | a new relic with a name |
| War | 8 % | against the nearest nation within five cells; the winner takes the cell or burns it, and may carry off a relic |
| Plague | 1.5 % | a cell is left; half the strength is gone |
| Burial | 2 %, half of them count | a relic goes into the ground on purpose |
| Falling star, or fire in the jungle | one turn in 40, anywhere | whoever lives there is gone |

A nation without cells ends, and its relics are carried off or lost. What is still alive a century before today gets the Emptying.

**What came out, 500 seeds [M]**

| | Lowest tenth | Middle | Highest tenth |
|---|---|---|---|
| Events | 108 | 152 | 200 |
| Relics | 13 | 20 | 28 |
| Relics within 900 blocks of the start | 3 | 7 | 13 |
| Cells of 121 that were ever held | 24 | 36 | 47 |
| Years a place has stood empty | 37 | 77 | 585 |

- Of the nine cells round the start, five were held at some time in the middle case, by 2.5 different nations. In 500 seeds none had an empty start.
- How places ended: left 70 %, burned in war 22 %, plague 7 %, star or fire under 1 %. **Stars should be about four times as frequent**, because they give the best places; in the trial most fell on empty land.
- Half of all relics never changed hands. **Raise that**: let the winner carry off a relic in each war for a seat, and let burial wait until a piece has had two owners. The long lists are the fun.
- Checked on every seed: no owner outlived the nation, no piece was taken before it was made, every relic is somewhere, every place has an end.

**Saving.** Write the result into `history.bin` when a square is first made: about 3 kB each (calculated: 152 events of 14 bytes, 121 places of 8). Then a later change to the rules does not rewrite the past of an old world. Do not touch `Terrain.VERSION` for it; `dungeons=1` in `level.properties` shows the way [C, plan in LOOT_AND_DUNGEONS].

## 4. What each event leaves in the land
**The same ruin, told differently.** A cell keeps three things: who held it last, when it was built, and how it ended. They pick stone, wear and contents.

| End | How it looks | In the chest |
|---|---|---|
| Left | door shut, roof whole or one hole, planks over windows | little, tidy: food, a tool, a a note is never there |
| Burned | upper third gone, coal among the stones, posts charred on one side, gravel in front of the breach | broken pieces; the best thing is under the floor, because the robbers missed it |
| Plague | everything whole, windows bricked up from inside, a row of small mounds behind | full, and never opened: the richest kind |
| Star | walls lie flat, all in one direction, meteor pieces | scorched gear; meteor iron |
| Fire from the mountain | ash and basalt to knee height | what was above the ash is gone, what is under it is perfect |

**Years empty** decide the wear, apart from how it ended: up to 60 roof and doors; 60 to 200 walls and half a roof; 200 to 600 walls to the knee, a tree inside; over 600 only what is in the ground. Take blocks away by a noise at each block, from the top down, and nothing may be left floating.

**The fifteen ruins [C: names and lands from `ruins.txt`]**

| Ruin | Age | Who | What it means here |
|---|---|---|---|
| stone_circle, silver_ring | Hearths | first nation of the cell; the ring only Glimmer | the founding place. A relic may be buried in the middle |
| hollow_cairn | Hearths | Frost, Giantwood, Field | a grave: one piece of gear, always the maker's own |
| jungle_steps | Bronze | Vine | great work, small |
| buried_wall | Bronze to Roads | the side that lost | border. Stands between cells of two nations |
| old_digging | any | Frost, Giantwood, Wood, Dune | where the metal of a famous piece came from |
| dry_well, old_bridge, wayside_shrine | Roads | whoever laid the road | they stand along the line between two seats, so they lead somewhere |
| broken_tower, stilt_lookout | Banners | the holder | looks towards the enemy's seat |
| sun_shade | Roads | Dune | rest place on the way |
| fallen_hut, hunters_camp | the Emptying | the last ones | the newest things in the world; a stew pot, a bedroll |
| sunken_boat | the Emptying | any | loaded with too much. Somebody tried to take it all along |

`stone=` and `second=` already change by land [C]. They need to change by **way** instead, with the land as fallback. That is one more table, not new layouts.

**Dungeons: seven themes [C], seven reasons**

| Theme | What it was | Why loot is in it |
|---|---|---|
| Black Vault | treasury of the strongest nation around | everything they took from the others |
| Buried Hall | oil store of the Dune way | wages, lamps, a paymaster's chest |
| Red Cistern | place of oaths | gifts, each given by a different nation |
| Star Pit | they dug after the star | meteor gear, half finished |
| Forge | the works of a Frost or Giantwood nation | their own best pieces, unused |
| Undercroft | cellar of a harbour house | goods from everywhere |
| Root Cellar | winter store | seeds, food, and one thing somebody hid |

If no nation held the landmark's cell, the nearest seat owns it. So every dungeon has an owner.

**Roads.** Join each seat to its cells that were taken after 550. Gravel two wide with gaps, as in the farm village. Follow the ground and stop at water. This is the most useful trace of all: a player who finds a piece of road has a direction.

**Graves.** No bones to step over and no named dead. A mound, a stone with the sign, sometimes a small thing on top.

## 5. The loot
**Whose is it?** For a find in a place of nation N: 60 % N's own make, 30 % made by a nation that N has beaten or robbed before that year, 10 % by anyone alive then. If N beat nobody, its share is 90 %. So a robber nation's vault is colourful and a quiet nation's store is not.

**How much text by grade.** One look, one line.

| Grade [C] | What is said |
|---|---|
| Shoddy, common | nothing. The sign on the picture's corner is enough |
| Journeyman | "Dolusk make, about 700" |
| Masterwork | maker, year, and one deed |
| Gearwrought | a name of two words as today [C `GearText`], and its list of owners |
| Relic | as gearwrought, but the owners come from the history and the piece exists **once** |

A relic is not a new grade: it is a gearwrought piece lying in the place the history says, about 20 in a square. If the player finds one, it is gone from the world, as it should be.

**Lines, our own, filled in by the history.** At most 60 letters.

| Cause | Line |
|---|---|
| made for a war | Made in Skurgar the winter before the wall fell |
| taken in war | Taken from Lormer, 844. They asked for it back |
| taken back | Taken back, 972 |
| buried on purpose | Buried in Plugush by somebody who meant to return |
| plague | Never collected. Terock was empty by spring |
| star | Dug out from under the star of 918 |
| the Emptying | Packed, and then not taken |
| never used | Paid for. Never fetched |
| found in the owner's own grave | Nobody stole this one. Until now |
| the player | Taken by you, 1242 |

About forty lines in all are enough: four or five for each cause.

**What it needs in the code.** `GearText` picks the two words from `title`, 20 x 20 words [C]. Keep that. Add to `Piece` one number `origin`, -1 for crafted things: which history square, and which relic or which place in it. `GearBook` needs version 2 for it and must still read version 1; today it refuses other versions [C]. `Piece.shown()` must hide the origin of a piece that is not appraised, or a changed client could read ahead. The relic's own words come from the history, so its name and its list always fit.

- **"Taken by you"** is written when the piece is appraised, with the player's name in multiplayer. If a friend takes it from your chest, the list grows. That needs a short list of takers with the piece; keep the last four.
- **The four uniques** stay outside the history [C]. They are ours, not theirs.
- **Sets** belong to a way: the Forgekeeper's set is Frost or Giantwood, whichever nation holds the Forge.
- **Affixes** lean by way: Fen near water, Frost against wear, Dune with fire. Double the chance for two affixes, no more, so that a maker's sign is a hint and not a rule.

## 6. How the player learns it
No diaries, no speeches, no library. In the order in which it happens:

1. **Stone and colour.** After an hour you know that slimy claystone brick means bells and stilts. Nothing tells you.
2. **The sign** on a brick, a coin, a sword. You see the same half sun on a tower and, far away, on a chest in somebody else's vault. That is the moment it clicks.
3. **One line on a good piece.**
4. **Picture stones.** At seats and in dungeons stands a slab with three pictures in a row: sign, deed, sign. Half sun, flame, eel. Nine deeds are enough: settled, built, made, beat, burned, sick, star, buried, left. Marks below give the year, one for each hundred. **It is read without a single word**, also by somebody who does not know the language of the game.
5. **The travel book.** Rubbing a slab copies the row into the book and colours that nation's cells on the map page. The first empty page shows only grey outlines. A relic seen on a slab leaves its outline in the book with "?": something to look for. This is the only place where history can be read in one piece, and nobody has to.
6. **A name on arrival.** Walking into a seat shows two lines for three seconds: "Dolusk. Empty since 1156." Only at seats, only once per hour.

**Hint, not quest.** A slab that shows a buried relic also shows the direction by a notch on its edge. There is no marker on the screen.

## 7. Build order
| Step | What | Size | Worth it alone? |
|---|---|---|---|
| **1. Smallest version** | the history itself, tested without graphics; `origin` on gear; maker and year on masterwork and better; "Taken by you" | small | **yes**, and it needs no new block, no picture and no change to the land |
| 2 | ruins placed at all: today nothing outside its own tests uses `RuinSet` [C]. Stone by way, wear by years and ending | middle | yes |
| 3 | relics lie where the history says; dungeon owners; share of stolen goods | small, after 2 | yes |
| 4 | signs: one 8x8 picture each, on bricks and in the corner of gear pictures | small, 8 pictures | yes |
| 5 | picture stones, and pages in the travel book | middle, 9 more pictures | yes |
| 6 | roads between seats | middle: must follow the ground over chunk borders | yes |
| 7 | squares beyond the first | small | later |

Tests worth having: same seed, same bytes; no owner after the end of the nation; every relic at a place that exists; no line over 60 letters; under 20 ms.

## 8. Not checked, and open
- The trial knows cells, not real sites. Whether each cell has a level place for its ruin was not measured here; for the farm village only about a quarter of cell centres were level at the first try, and more than half after twelve tries [M, see FARM_VILLAGE].
- The numbers in section 3 are from the trial as it stands. The two changes asked for there (stars, more owners) were not run.
- The trial is not in the project. It is in the scratch folder and can be handed over as a start.
- Lands were read at the centre of each cell only.
- **Open choice, my advice in bold:** the year on the day of arrival is different in each world (1180 to 1260). **Keep it so**: then a year read on a wall means something only in your own world.
- **Never show a number of dead, and never make one of the ways the villains.** The ways are kept apart from real peoples on purpose, in names, dress and signs.

## Sources
1. [Dwarf Fortress wiki, world generation](https://dwarffortresswiki.org/index.php/v0.31:World_gen) and [Legends](https://dwarffortresswiki.org/index.php/v0.34:Legends), read through search extracts only: history has a last year, ages are named after the powers of their time, and most of it can stay hidden until somebody uncovers it. The last point is the one worth taking.
2. [GeoNames, cities500](https://download.geonames.org/export/dump/), read 2026-12-24, used only for comparing. Its licence asks for credit when the data is passed on; none of the data is in our files.
3. [ISO 639-3 language names](https://iso639-3.sil.org/code_tables/download_tables), read 2026-12-24, used only for comparing.
4. Our own files: `Terrain`, `Landmark`, `RuinSet`, `ruins.txt`, `dungeon/Theme`, `dungeon/Dungeon`, `loot/Gear`, `loot/GearBook`, `loot/GearText`, `loot/Unique` and the loot and dungeon plan.
