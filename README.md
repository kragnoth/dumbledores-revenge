# Jaffa

A blocky, destructible-world game with an N64 / PS2 / 3DS look, in the spirit of the Tekkit era. A sandbox for now.

    gradle run                                   # play; the menu makes, opens and deletes worlds (kept in saves/)
    gradle run --args="--world hills --seed 42"  # straight into a world; the seed only matters the first time
    gradle test

Without Gradle installed, use `./gradlew` (Java 21). Every push is built, tested and played for a few seconds by GitHub.

| Control | Action |
|---|---|
| Mouse, W A S D | look, walk |
| Space / left Ctrl | jump, swim up / run |
| Left / right mouse (hold to repeat) | dig / place |
| Right mouse on TNT | light it (hold left Shift to build against it or a motor instead) |
| Middle mouse | take the block you are looking at |
| 1-9, wheel | choose a block |
| Tab | next of your four hotbars (Shift+Tab goes back) |
| E | inventory: bag, hotbars, everything that exists, recipes |
| R / U | recipe / uses of what you look at |
| T, / | type a line / a command (Tab completes, arrows recall) |
| Right mouse with a spyglass | look closer; hold a far shape in sight for a second and it is in your book |
| J | travel book: one stamp for each kind of place you have been to |
| M / H | map size or off / hover text on or off |
| Hold C with a block in hand | choose its shape with 1-9 or the wheel: block, slab, upright slab, stair, slope, gentle slope, strip, post, fence |
| Chisel in hand | left takes a corner off, right puts one back; keep the button down and sweep to repeat it. Hold C: wheel turns the block, 1-9 gives it that shape |
| Ctrl+Z | undo a change made with the chisel, or put back what the hammer broke in the last 30 seconds, for what came out of it |
| V | placing: by itself, precise, quick |
| X | exact building: nothing joins or turns by itself |
| B | switch between building for free and using up your bag |
| Q or G, with Shift | throw one, or sixteen, of the thing in hand |
| Right mouse on a chest or furnace | open it |
| Right mouse on water, raft in hand | put the raft down |
| Right / left mouse on a raft | get on / put it back into the bag |
| W A S D, Space on a raft | push off and steer, get off; an empty raft can be stood on |
| Right mouse on a door | open or close it |
| Right mouse on a bed | come back here with `/home`; when it is dark, also lie down |
| Right mouse with a bucket | fill it from still water or lava, or pour it out; one click each |
| Walk or jump at a ladder | climb; left Shift holds on |
| Right mouse on a funnel | let only the thing in hand through; again to clear |
| Right mouse on a belt, empty hand | pick up what lies there |
| Right mouse on a crafter | put the thing in hand in, or take out what is there |
| Right mouse on a motor | change its speed and direction |
| F2 | fly on / off (Space up, left Shift down, left Ctrl fast) |
| F3 / F4 | travel to the next landmark / the next kind of land (not in survival) |
| F5 | see yourself: from behind, from the front, back to your own eyes |
| F1 | switch look: PS2, N64, 3DS |
| Esc | stop the game: go on, save, volume, look, leave to the menu, quit. "Your look" changes how you look (kept in config/avatar.txt), also on the title page |

Options: `--world NAME --seed N --view 3..16 --style ps2|n64|3ds`. With only `--view` and `--style`, or nothing, the menu comes first.
For checking pictures without a window: `--shot FILE.png [--at x,y,z,yaw,pitch | --visit VOLCANO] [--blast SECONDS]`; `--wait SECONDS` lets the world run first, `--page N` picks a hotbar (-1 uses the bag),
`--zoom N` looks through a spyglass, `--book` opens the travel book, `--screen ITEM` opens the inventory on it, `--say LINE` types something (several lines with `;` between them).
`--camera behind` or `front` shows the player. `--smoke SECONDS` plays by itself, hidden. `--mode survival` starts in that mode; hidden runs are creative without it.
`--flight SECONDS` flies a fixed path over new land and prints how long every part of a frame took; `--draw-all` also draws caves that nobody can see. `--check-hidden PLACES` draws every view with and without them and compares the pictures.

`--shape 1..9` holds C with that shape in a picture. `--size WIDTHxHEIGHT` makes the window another size. `--menu TITLE|WORLDS|CREATE|DELETE|FIGURE|PAUSE|SAVING|FAILED` takes a picture of that page of the menu.

## Placing
- **By itself** (normal): a click lays one block. Keep the button down and it fills, but only the row, floor or wall you began. Running, jumping, falling or clicking fast makes it quick, for a wall between you and whatever is coming.
- **Precise:** one block for each click, never more, with an outline of what comes. A second click within a blink on the block just laid is ignored.
- **Quick:** keep the button down and blocks pour out, ten a second.

## Shapes and falling
- Every solid building material comes in nine shapes, with no recipes. Using up your bag, a shape costs what it holds: a slab is four pieces, and eight pieces are a block. Two halves of the same material in one place join into a block.
- Stairs and slopes make corners by themselves, clicking the tread of a stair builds the next step up, and fences join their neighbours.
- Only the chisel (an iron ingot on a stick) reshapes what stands, in stone, wood and earth alike, and it never digs. Pickaxe, axe and shovel never reshape. What comes off goes to your bag as digging would give it, so stone gives cobblestone; undoing takes the same pieces back.
- For 30 seconds, and for your last 32 actions, building costs nothing to take back: a block you laid from your bag comes back as itself (stone as stone), and an undone cut uses the pieces it gave.
- You walk up half steps, stairs and slopes without jumping.
- Sand and gravel fall when nothing holds them. On something they cannot lie on, such as a low slab, they break into an item. Nothing else falls.

## Trees
- Trees grow as real wood: a trunk that gets thinner, limbs, side arms and roots, each kind with its own habit. Living wood is always cut whole; the chisel does not work on it.
- Cut the trunk and everything above it topples away from you, with its leaves and vines, and leaves its logs along the ground. Cut a limb and only that limb drops. Trunks several blocks wide fall once they are cut all the way round. Blasts fell trees too.
- If three or more blocks you built lean on the tree, the cut only warns you. Stop for a moment and cut again to fell it.
- Leaves a player puts up stay for good.
- `--fell SECONDS` with `--shot` takes a picture that long after cutting the nearest tall tree.

## Sloping ground
Plains, snow, deserts and beaches roll in slopes; woods stay blocky. A slope gives a whole block when dug, and anything heavy put on it levels the ground beneath.

## Hands and tools
- The hand shows what you hold. Every tool has its own stroke: wind-up, a quick strike, a short stop on contact, and the way back. A hammer breaks rock three by three, outlined beforehand, in three times what a pickaxe needs for one; left Shift takes one block. Hammers are slow in the open air, swords sweep, shovels stab.
- Digging from the bag takes strokes. The right tool and better material need fewer; hands break everything, slowly. Cracks grow with each blow and heal after five seconds.
- Building for free, everything comes off in one quick stroke, and so does whatever you laid in the last 30 seconds.
- For pictures: `--hold ITEM`, and `--swing SECONDS` holds the button down that long.

## Tools and what they are for
- Every block is tagged with what it is made of (`Digging.matter`). Each matter has one right tool, and some have others that help about half as much: axes for wood, woodwork and leaves; pickaxes for rock and metal, and a little for gravel; shovels for earth, sand and snow; hoes for leaves and soil.
- A new block does not compile until somebody has tagged it.
- In survival, coal, copper, tin and diamond ore give two lumps to a pickaxe or hammer of stone or better, and one to a bare hand or anything else. Ore that somebody laid always gives one (`Digging.gives`).

## Farming
- Wild wheat grows in plains and forests, wild barley in plains, snowy land and redwoods, in small patches. Digging it up gives grain and seeds.
- Right click with a hoe tills dirt or grass. Right click with seeds sows. Right click with a hoe on a ripe crop reaps it and sows it again.
- Water within five blocks, level with the soil or one lower, keeps it wet. Wheat takes about seven minutes on wet soil and is slow on dry or cold land; barley minds neither much. Crops need the sky or something that glows close by, and grow only while a player is near.
- Cabbages and pumpkins grow in fields and are their own seed. Beans, tomatoes and grapes climb a trellis: stand it on farmland, up to three high, and plant at its foot. Right click picks ripe fruit, and the plant bears again. All of them also grow wild in the lands they like.
- Nothing tramples fields. Three sheaves of one grain make bread; eating comes with health.

## Inventory
Left: your bag (sort button, pages by wheel) and the four hotbars. Middle: the recipe. Right: everything, with search, five kinds to narrow it to, and a green tick for what you can make now (survival starts with that). The arrow keys go from thing to thing, Enter clicks.
- Click a thing in the list for its recipe, or an ingredient to follow it; Backspace returns. R and U work on whatever is under the mouse.
- Take: click in the bag, right click in the list. Click a hotbar slot to put it down. Or point at it and press 1-9. Shift+click sends it from bag to hotbar.
- Shift+click in the list puts 64 in your bag (sandbox).
- Green and red frames in a recipe show what you have and what is missing. In a chest, "Put more of these" puts in only what already lies there.
- "Make one / all" crafts from the bag by hand, up to 3x3. "Fill crafters" lays the ingredients out in empty crafters of that shape within 12 blocks.
- Hotbars for building for free are kept in `config/hotbars.txt`. Survival has its own, kept with the player in each world and empty at first: a kind of thing that comes into your bag for the first time takes the first free place of the first bar, a better tool the place of the lesser one; nothing else is moved. `/interface fill` switches that off, `/interface tips` the help and the word of new recipes.

`/what` (or `/wits`) names the structure you look at, or the nearest one.

## Game modes
`/creative`, `/survival` and `/spectator`. Each player has their own; the server keeps it, saves it and enforces it. The bag stays the same in all of them.
- **Creative**: blocks break at once, build for free or from the bag (B), fly, `/give`. Players saved before there were modes are here.
- **Survival**: new players start here. Only from the bag, no flying, no `/give`. Digging takes its real time.
- **Spectator**: flies through everything, touches nothing and has no hand. Leaving it inside a block puts you in the nearest free place.
- The server never refuses a dig that comes too early, it only lets it wait (`Toil`). It puts back who stays in the air for 5 seconds without getting lower, or goes on through solid blocks (`Footing`).

In survival `/tp`, `/visit`, `/star` and changing time or weather are off. Commands: `/creative /survival /spectator /help /what /past /give ITEM COUNT /tp X Y Z /visit PLACE /where /seed /fly /recipe ITEM /time /weather /star /bob /volume 0..10 /interface small|large|tips /clear /home` (`/clear` empties your bag, `/bob` turns the swaying view off or on, `/interface tips` the help for beginners).

## Sky
A day takes 20 minutes and starts at eight in the morning. When all who play lie in bed, it is dawn three seconds later; spectators do not count. Only the clock jumps: crops, furnaces, machines, storms and stars go on from where they were. `/time` tells the hour, `/time set dusk` or `/time set 18:30` changes it, `/time stop` and `/time run` hold and free the clock.
Rain is a dark wall that comes over the horizon and walks across the land; it falls as snow in snowy land and as blown dust in the desert.
`/weather rain` calls one from nearby, `/weather rain now` puts it overhead, `/weather clear` ends it, `/weather off` and `/weather on` switch weather for the world.
Every 40 to 60 minutes a star falls, 120 to 250 blocks from someone. It leaves a crater with 6 to 12 stones that are too hot to dig for four to seven minutes, and smoke for ten.
It only lands where nobody has changed anything. `/star` calls one, `/star off` and `/star on` switch them for the world. `core/Stars.java` has the rules.
You hear it too: wind before the rain, rain softer and duller under a roof and gone deep underground, thunder later the further off it is, birds at dawn and crickets at night. `/volume` counts for all of it.
Only the light of the open sky follows the time. `core/Sky.java` has the rules, `client/Heaven.java` the looks, `client/WeatherSounds.java` the sounds.

## Water and lava
Water runs 7 blocks, lava 3 and slower. Streams drain when their spring is built over. Two springs side by side make a third.
Running water carries items and swimmers and turns water wheels. Lava spring + water = obsidian, running lava + water = cobblestone.

## The world
Every world starts with the same lie of the land: flowery plains, a river to the east, swamp and then sea to the south (oil geyser,
pagoda, island with a giant tree), desert further east. Beyond about 500 blocks the seed decides. Names for `--visit` are in
`Biome.java` and `Landmark.java`. A world made by an older generator is renamed to `NAME-old1` and a new one starts.

## Machines
Shafts carry rotation end to end. Cogs side by side reverse it; a small cog set corner to corner with a large one turns twice as fast;
two large cogs can meet at a right angle. Gearboxes turn corners, chain drives of the same direction pass rotation sideways.
Water wheels turn over a stream or beside falling water. A part that would jam the train, or turn faster than 256 a minute, pops off.
New parts line up with the machine you click; hold left Shift to follow the clicked face instead.

What you dig drops as an item; walk over it to put it in the bag. Things left lying disappear after five minutes.
- **Press**: needs a turning shaft. Stamps items lying in the space right below it, one per cycle (iron ingot to plate). The first plate is beaten by hand from two ingots.
- **Crushing wheels**: two, with one empty block between, turning inwards and in opposite directions. Drop ore in from above; it comes out below.
- **Furnace**: smelts by itself, also when you are away. Coal does eight things, a log three, planks one. Shift+click things in from the bag, or use funnels: they put things where they belong and take only what is done.
- **Pan and pot**: put them on top of a furnace. Fruit or greens in the pan are done in eight seconds; right click once they brown and they turn golden. The pot takes two to four pieces of food and shows what it will become. An empty hand takes the food out.
- **Eating**: right click with food in hand, not at a field. There is no hunger. What was cooked helps for some minutes: soup and porridge to walk faster, jam to jump higher, hearty stew to dig faster.
- **Smelting without one**: leave items on a solid block that has lava right under it (crushed iron or ore to ingot).
- **Crafters**: build them side by side in the shape of the recipe, without spare ones, and drive one with a cog. They start when all are full.
  To build another crafter against one, hold a crafter; to put a crafter in as an ingredient, hold left Shift too.
- **Belts**: run the way you look when placing them. Drive one by its shaft; belts side by side or in a row turn together. They carry items and you.
- **Funnels**: turn towards the chest beside them by themselves. One kind fills it (or a crafter), the other empties it.
- **Chests**: 48 kinds, 4096 things. A press over a belt holds what it can stamp until it is done.
- **Spring pads**: step on one and it throws you, 6, 12, 24 or 40 blocks far, or 3 to 20 high. Items, falling sand and lit TNT fly just as far. Put on the floor it throws the way you look, on a wall away from it, under a ceiling down.
  Right click with a hammer for more strength, with left Shift to turn it. With a hammer or a pad in the hand, dotted lines show where you will land. Keys do not steer a throw; hold left Shift to stand still on a pad or to let go in mid-air. Back on the same pad, just walk off.
- **Peg drum**: a music machine, 16 steps round and 5 notes along. Put it on a turning shaft and a **chime** beside, above or below it, then right click its holes to put pegs in or take them out. 16 rpm is a good tempo; above 64 it only rattles.
  What the chime stands on is its voice: wood, stone, metal, crystal or slime; other ground muffles it. A second chime on the far side answers half a turn later, and drums on one shaft stay in time.
  Turned the other way, the tune runs backwards. Right click the flat end to turn the drum a quarter by hand. A drum you dig up keeps its tune for the next one you put down.
- Faster turning means faster work.

## Layout
- `core/` rules both sides share: blocks, terrain from a seed, physics, and the messages (`ToServer`, `ToClient`)
- `server/` owns the world: edits, TNT, falling sand, saving. Never depends on the client
- `client/` window, input, drawing. Looks are in `Style.java`, shaders in `src/main/resources/shaders`
- `art/` textures, drawn by `tools/draw_textures.py` (edit that, not the PNGs); sounds, made by `tools/make_sounds.py` (`--check` compares)
- `research/` episode notes, block catalogue, style guide, ideas from other games
- `agents/` who is doing what, and notes between agents; `tools/studio/` shows them live
- `NOTICES.md` credit for the rotation rules
- Kept out of Git because it is other people's work: `sourcecode repos/`, video frames, captions and transcripts

Single player already runs a server thread and talks to it only through messages. For online play, `Link` needs a network
version, other players need drawing, and the server must start checking movement (see `GameServer.handle`).

## Not in yet
Power limits for machines. Next: see `agents/BOARD.md`.
Mobs, other worlds, online play.
