# The empty farm village

A place for world generation. Written 2026-12-24 against `agent/job-D` and `agent/farming`. **[C]** read in or measured with our code. The layouts are our own.

## The scene
A wheat field that nobody has cut in years runs right up to a red roof with its east end gone. The chimney still stands. Behind it a barn, a well, a lane of gravel, and a **mill whose water wheel is still turning**, though nothing inside moves. No bodies, no diary, no explanation.

**The moment it is built for.** Inside the mill the wheel's shaft ends in thin air: one length is missing. It lies in the chest in the corner. Put it in and the crushing wheels start with a groan. The first machine a player ever starts is one that somebody left behind, and it shows in ten seconds what shafts are for.

## What stands there
| Place | Offset x, z from the centre | Size | What for |
|---|---|---|---|
| farmhouse_empty | 0, 0 | 11x9 | hearth with a cold furnace, a chest with bread, wheat and 3 iron plates: enough for a pan |
| mill_still_turning | -22, -4 | 9x11 | the machine above |
| barn_open_roof | 20, -6 | 9x13 | ladder to the loft; seeds and planks |
| field_gone_wild | -10, 20 and 14, 18 | 16x16 | channel, ripe wheat, broken fence |
| dry_well (exists) | 0, -13, behind the house | 5x5 | its level ground is not part of the survey below |

Lane: gravel, 2 wide, from the farmhouse door to each place, 1 in 4 cells missing. Follows the ground. Never through a building.
Two or three sheep once herds are in.

**Smallest version:** farmhouse and one field near the start. **New block ids: none.**

## Where
- **One near the start**, about 150 to 250 blocks away. Test the ground at grid points 10 apart, plots differing by 3 at most, plains or forest, 75 or more from the fixed landmarks. In 10 seeds this gave 832 to 1,136 fitting points within 110 to 400 blocks [C, measured]. Take one by the seed.
- **More of them far out.** `Terrain.cell` leaves a fifth of plains and forest cells empty (roll .8 and up) [C]. Use those, so no other landmark moves. The exact cell centre is level enough in only 36 of 145 cases; with 12 tries inside the cell 83 of 145 fit [C, measured, 8 seeds]. The nearest was then 729 to 1,881 blocks out.
- Each house stands at the middle height of its own outline. That keeps slopes natural.
- This changes what a seed makes. `Terrain.VERSION` sets old worlds aside [C]: add it together with other new places.

## What is missing in the code
1. **Nothing places ruins yet.** `RuinSet` is read and tested, but on job-D no other class uses it [C].
2. **More letters**, with shapes:

| Letter | Block and shape |
|---|---|
| `V` `^` `>` `<` | roof tile, slope with the high side to the south, north, east, west: `0x10A0`, `0x100A`, `0x1088`, `0x1022` (all legal [C, run]) |
| `f` | fence of planks, joining by itself |
| `T` | upper half slab of planks, a table: `0xF0` |
| `L` | ladder on the one full block beside it |
| `F` | furnace, front to the open side |
| `H` / `w` | farmland, wet if near water / wheat, ripe |
| `O` `s` `c` `X` | water wheel, shaft, cog, crushing wheel, all along z |
| `B` | gearbox, axis 1 (upright) |

3. **Machines from world generation** must be told to `Gears` when their chunk is first made. Chests need the same step.
4. **A test to loosen:** `RuinSetTest` allows water only in the ocean. Better: allowed where the four sides and the bottom are filled in the layout.
5. `WHEAT`, `WHEAT_SEEDS`, `BARLEY_SEEDS` need agent/farming.

## Checked
Run in a copy with the letters added: all four are read, nothing floats, no water has an open side, chests have air above. The mill was run in `Gears` itself: with the gap the crushing wheels stand still; with the shaft added they turn at 8 against each other and count as a crushing pair, with no jam. Not placed in a world or seen in the game.

## Could go wrong
- *Someone takes the whole mill apart for parts.* Fine. That is loot.
- *Free crusher too early?* Speed 8 is slow, and it stands far from most bases. It makes the player want their own.
- *Looks like a finished base.* Roof holes, gaps in fence and lane, and plants indoors must stay.

## Layouts, ready for ruins.txt
```
ruin farmhouse_empty  lands=PLAINS,FOREST  meets=level  slope=3  weight=1  stone=COBBLESTONE  second=STONE  holds=BREAD:1-3@60,WHEAT:3-9@80,COAL:2-6@60,IRON_PLATE:3-3@100
layer 0
###########
#=========#
#=========#
#=========#
#=========#
#========.#
#=======.=#
#=========#
###########
layer 1
W#########W
#---------#
#--TT-----#
#-------?--
#F-------R-
#-------?g#
#-C----Rg-#
#---------#
W###-#####W
layer 2
WS-SSSS-SS-
S---------S
S----------
#----------
#----------
#----------
S----------
S---------S
WS-S-SS-SSW
layer 3
WSSSSSSSS--
S----------
S----------
#----------
#----------
#----------
S----------
S----------
WSSSSSSSS--
layer 4
VVVVVVVV---
S----------
S----------
#----------
#----------
#----------
S----------
S----------
^^^^^^^^^--
layer 5
...........
VVVVVVVVV--
S----------
#----------
#----------
#----------
S----------
^^^^^^^^^--
...........
layer 6
...........
...........
VVVVVVV----
#----------
#----------
#----------
^^^^^^^^---
...........
...........
layer 7
...........
...........
...........
VVVVVV-----
#RRRRR-----
^^^^^^^----
...........
...........
...........
layer 8
...........
...........
...........
-..........
#..........
-..........
...........
...........
...........
layer 9
...........
...........
...........
...........
?..........
...........
...........
...........
...........

ruin barn_open_roof  lands=PLAINS,FOREST  meets=level  slope=3  weight=1  stone=COBBLESTONE  second=STONE  holds=WHEAT_SEEDS:6-14@100,BARLEY_SEEDS:4-10@60,PLANKS:6-16@70,IRON_INGOT:1-3@40
layer 0
#########
#.......#
#.......#
#.......#
#.......#
#.......#
#.......#
#.......#
#.......#
#.......#
#.......#
#.......#
#########
layer 1
W=======W
=-------=
=-------=
=---W---=
W---L---W
=-------=
=fff----=
=-------=
W-g--g--W
=-------=
=-------=
=-------=
W==---==W
layer 2
W=======W
=-------=
=-------=
=---W---=
W---L---W
=-------=
=-------=
=-------=
W-------W
=-------=
=-------=
=-------=
W==---==W
layer 3
W=======W
=========
=========
=========
W---L---W
=-------=
=-------=
=-------=
W-------W
=-------=
=-------=
=-------=
W===-===W
layer 4
>===-===<
>-C-----<
>-------<
>-------<
>-------<
>-------<
>-------<
>-------<
>-------<
>-------<
>-------<
>-------<
>=======<
layer 5
.>=====<.
.>-----<.
.>-----<.
.>-----<.
.>-----<.
.>-----<.
.------<.
.>-----<.
.>-----<.
.>-----<.
.>-----<.
.>-----<.
.>=====<.
layer 6
..>===<..
..>---<..
..>---<..
..>---<..
..>---<..
..----<..
..----<..
..----<..
..>---<..
..>---<..
..>---<..
..>---<..
..>===<..
layer 7
...>R<...
...>R<...
...>R<...
...>R<...
...>R<...
...--<...
...--<...
...-R<...
...>R<...
...>R<...
...>R<...
...>R<...
...>R<...

ruin mill_still_turning  lands=PLAINS,FOREST  meets=level  slope=3  weight=1  stone=COBBLESTONE  second=STONE  holds=SHAFT:1-1@100,WHEAT:6-12@100,COG:1-3@50
layer -1
#########
#########
#########
.........
.........
.........
.........
....#....
.........
.........
.........
layer 0
#########
#~~~~~~~#
#########
#########
#=======#
#=======#
#=======#
#===-===#
#=======#
#=======#
#########
layer 1
---------
---O-----
---s-----
W##s####W
#-------#
#--ccc--#
#--s-B--#
#--X-X--#
#-------#
#C------#
W#####-#W
layer 2
---------
---------
---------
W#######W
#-------#
#-------#
#-------#
---------
#-------#
#-------#
W#####-#W
layer 3
---------
---------
---------
WSSSSSSSW
S-------S
S-------S
S-------S
S-------S
S-------S
S-------S
WSSSSSSSW
layer 4
.........
.........
.........
VVVVVVVVV
S-------S
S-------S
S-------S
S-------S
S-------S
S-------S
^^^^^^^^^
layer 5
.........
.........
.........
.........
VVVVVVV--
S--------
S--------
S--------
S--------
^^^^^^^^^
.........
layer 6
.........
.........
.........
.........
.........
VVVVVV---
S--------
S--------
^^^^^^^^^
.........
.........
layer 7
.........
.........
.........
.........
.........
.........
VVVVVV---
^^^^^^^^^
.........
.........
.........

ruin field_gone_wild  lands=PLAINS,FOREST  meets=level  slope=3  weight=1  stone=COBBLESTONE  second=STONE
layer -1
................
................
.......#........
.......#........
.......#........
.......#........
.......#........
.......#........
.......#........
.......#........
.......#........
.......#........
.......#........
.......#........
................
................
layer 0
................
.HHHHHHHHHHHHHH.
.HHHHHH~HHHHHHH.
.HHHHHH~HHHHHHH.
.HHHHHH~HHHHHHH.
.HHHHHH~HHHHHHH.
.HHHHHH~HHHHHHH.
.HHHHHH~HHHHHHH.
.HHHHHH~HHHHHHH.
.HHHHHH~HHHHHHH.
.HHHHHH~HHHHHHH.
.HHHHHH~HHHHHHH.
.HHHHHH~HHHHHHH.
.HHHHHH~HHHHHHH.
.HHHHHHHHHHHHHH.
................
layer 1
ffff..fffff.ffff
fwwwwwwwwwwwwwwf
f--ww-w.--w--wwf
.--w-w-.w-w--w-f
fwwww--.--wwfwwf
f--ww--.ww---wwf
fw-w-w-.-w-w-w-.
f-ww---.w---ww-.
f-wwwww.----www.
fw-w--w.w--w-w-f
f-ww--w.-ww-ww-f
fwwwwww.wwwwwwwf
.--ww-w.--w--wwf
f--w-w-.w-w--w-f
fwwww-----wwwwwf
ffffffff..ffffff
layer 2
................
................
................
................
............f...
................
................
................
................
................
................
................
................
................
................
................
```
