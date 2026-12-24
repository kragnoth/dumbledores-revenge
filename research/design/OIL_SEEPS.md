# Oil that seeps up through cracks

Written 2026-12-24 against `agent/job-D`. **[C]** read or measured in our code. **[R]** see sources. The rest is our own first guess. Goes with idea 6 in `IDEAS.md` (pump, barrel, pipe).

## The scene
In the swamp the grass gives out. The ground is grey-brown and slick, split by cracks that shine black. In the middle, where they meet, thick oil stands ankle deep. A bubble swells, holds, and bursts with a fat *blop*. Follow the widest crack and it leads you to where the oil comes from.

**What is real about it.** Oil comes up through breaks in the rock, usually slowly. Light parts evaporate and a sticky black tar stays; old tar can look like worn paving. Gas comes with it, and where there is enough it can burn for ages. People made boats and buildings watertight with it. [R1, R2, R3]

## What the player sees and does
1. **Finds it** by the dark patch, the smell line in the travel book ("something here smells of tar") and the sound, heard 16 blocks away.
2. **Walks on it.** Mud: 80 % speed, a smack at each step. Cracks and oil: 60 %, black footprints for the next 12 steps. Nobody sinks or dies.
3. **Takes some.** A bucket on an oil cell takes it. The cell **fills again after 10 minutes** while players are near. Small, but it never runs dry; pools and geysers are large and do.
4. **Lights a vent.** At one spot gas hisses. A torch turns it into a small blue-yellow flame that stays lit, light 12. Rain does not put it out. It never spreads.
5. **Digs down.** Under the middle a crack one block wide goes 12 to 20 deep to a pocket of 40 to 60 oil. That is the first reason for a pump.

**Smallest version:** mud, cracks, middle pool, bubbles. No refill, no flame.

## One new block id
`OIL_MUD`, with a note in the shape number (see `FARMING_AND_COOKING.md`, section 4):

| Bits | Meaning |
|---|---|
| 0-3 | crack runs to the west, east, north, south side |
| 4-5 | crack is 0 dry, 1 damp, 2 brim full |
| 6 | gas vent |
| 7 | vent burns |

The full cells in the middle are the OIL block we have, one deep. Solid, full cube, dug by shovel, drops 1 mud. Light depends on bit 7, so the light code must ask for it as it does for a lit furnace.

**Pictures, 32x32.** *Mud:* grey-brown with green in it, a few round pebbles, one wet highlight from top left. *Crack:* an uneven black line 3 to 5 pixels wide from the middle to each joined side, one lighter pixel along the lower edge; at 2 it is 6 to 8 wide with a violet-green glint. Draw five overlays (4 arms and the middle) and combine them: 16 crack forms x 3 fills = 48 layers, or 15 overlays if a second card is cheap. *Vent:* a small dark mouth with a pale crust.
**Faces:** the cracks are in the picture, so a seep costs no more than a plain meadow without grass. But different notes cannot be merged into one large face.
**Sounds:** three bubbles of different size, one every 4 to 9 seconds at a random pool cell; wet step; quiet gas hiss; soft flame.

## Shape
Take a circle of radius 10 with a wavy edge. From the middle 5 or 6 arms run outwards, 9 to 14 steps, turning up to 26 degrees a step, each step to a neighbouring cell. Chance of a side arm 6 % a step, half as long. The first 1 to 3 steps of each arm are oil. Set the crack bits **along the walked path only**, not towards every neighbour, or tangles turn into black squares.

One made by a small script (`O` oil, `+` crack, `m` mud, `.` old ground):
```
.....................
......mmm...+........
....mmmmmmm.+........
....mmmmmmmm+........
...mmmmmmmmm+m.......
...mmmmmmmm++mmm.....
...mmmmmmmm++mmmmm...
...mmmmmmmO++mmmmmm..
...mmmmmmmOm+mmmmmmm.
.++++++mmmOm+mmmmmmm.
.++.mm+++OOOO+++++mmm
.++.mmmm+mmm+++mm+++.
..+mm++++mmmm+++++mm.
...mm+mmmmmmm+++++++.
...m++mm++++++mmm+...
...m+m+++mm+mmmm.++..
...m+mmmmm++mm.......
....mmmmmm+mm........
.....mmmmm+..........
......mmm.+..........
..........+..........
```
Cells in 200 of these: fewest at 5 %, middle value, most at 95 %.
```
O 6 9 13
m 155 171 187
+ 43 60 78
```

Lower the ground by 1 inside radius 5. Remove tall plants inside radius 8 and set 4 to 7 dead bushes at the edge. A tree within 12 blocks has lost its leaves.

## Where
- **Swamp first.** `Terrain.cell` puts no landmark in swamp [C]. Of 162 swamp cells in 8 seeds, 109 had a level place of 21x21 above water within 12 tries [C, measured]. Use half of them.
- **Near the start:** one in the home swamp. The home sea already has the geyser [C], so the seep can be the first hint of it: its widest crack points towards the geyser.
- **Later:** a dry kind in the desert around today's OIL_SEEP, with sandstone instead of mud: old tar, grey and hard, cracks with a black heart.
- Not under villages or dungeon doors. Add with other new places at one time, because it changes what a seed makes.

## With machines
Pump on the pocket below: fast and finite. A funnel does not take oil. Tar as an item: 1 bucket of oil in the furnace gives 4 tar; 1 tar + 1 stick gives a torch that also burns under water. That is a use before any engine exists.

## Turned down
| | |
|---|---|
| Sinking in and dying | punishes looking |
| Oil flowing out over the land | ruins builds, costs updates; ours stands still [C] |
| Explosions when lit | same; the flame is the reward |
| Animals stuck in tar | sad, not fun |
| Mud that spreads | eats people's gardens |

## Tests
The same seed gives the same seep across chunk borders. No crack bit points at a cell that does not point back, except at the outer edge. A refill never overwrites a block that a player put there. An emptied cell is filled once, not twice, after saving and loading.

**Not checked:** nothing here was run in the game. Speeds, refill time and number of cracks are guesses.

## Sources
R1 [US Geological Survey, examples of seeps](https://cmgds.marine.usgs.gov/data/walrus/seeps/examples.html), search summary only. R2 [Petroleum seep](https://en.wikipedia.org/wiki/Petroleum_seep) and R3 [Pitch Lake](https://en.wikipedia.org/wiki/Pitch_Lake), read through a machine summary.
