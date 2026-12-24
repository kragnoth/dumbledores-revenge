# Cold land, warm works: a first concept

A sample, not a decision. Nothing in the game uses it. `concept.py` draws `textures/`, `sheet.png` (present left, new right, palette below); `yard.jpg` shows the same yard in the running game at noon, dusk and midnight, by the furnaces, and at the ice.
Everything is drawn by our own code. Other games gave the mood only.

## In one paragraph
People came to a cold, bright, beautiful land and built warm, clumsy, clever machines in it. The land is clear air, blue shade, dark green woods, white snow and turquoise ice. What people made is ochre wood, blue iron, brass, copper and paint. Fire is the strongest colour in every picture.

## Two families of colour
- **Cold, for the land:** blue to turquoise. Stone, snow, ice, water, iron.
- **Warm, for what people made and use:** ochre to ember. Wood, rope, canvas, brass, copper, bread, light.
- **Shade is blue or violet, never black or plain grey.** Each ramp runs from a cool dark over a strong middle to a warm light.
- The brightest orange (`#F47A1C`, `#FFB840`, `#FFEDB4`) is for fire, hot metal and lit windows alone. What glows orange is warm or works.
- Paint is an accent: teal for machine casings, red for things of the home and the lamp. Never both on one large wall.

## What stays natural
- Grass, dirt, stone, sand, snow, leaves, bark and ores carry **no soot, no rivets, no rust**. The land stays a place to walk in.
- Weather may show: a few light ridges of bark wear rime. Grass has none, because white dots repeat.
- Darker greens, the tree shapes and the shaggy cows stay as they are.
- Ice: large floes, a dark crack, one white broken edge.

## What gets iron
- **Rivets** where two plates meet or a corner bears a load: 2x2 dots, light above, dark below. Six to eight on a block at most. Brass at the corners of a frame, iron along a seam.
- **Square nails** in boards that carry something: hulls, doors, chests. House planks have a pair at the joint.
- **Wear is large:** paint gone in one or two flat strokes that show the iron. No scratches, no speckles.
- **Soot** only inside: fire doors, mouths, the space between moving parts.
- **Brass** is for what turns, holds or is touched: bearings, collars, handles, dials, locks, the joint of a tool.
- **Copper** is for pipes and wire.
- **A dial** belongs to things under pressure (furnace, press). Its needle stands left when cold, right when working.
- **Rope and canvas** where hands and weather are: grips, awnings, sails, bundles.

## Shape
- Few large shapes: a block reads by one thing in its middle (a door, a dial, a hole, a roller), not by pattern.
- A slight clumsiness is welcome: thick frames, big rivets, fat handles. It suits floppy people.
- **A nation's sign** is cut into the stone in its own colour, and sits on a rare brick only.
- **Colours:** machine fronts, chest and door may have 20, everything else 12.
- The other rules of `research/art/STYLE_GUIDE.md` 1.10 stay.

## Real shape first
What stands out is a shape, not a picture: dial, pipe, bars, hoops, rivets, collars, lock, lid, frame.
- The picture on it is then quiet: one colour with a few broad strokes, **no painted edge, rivet, frame or shadow**. Otherwise the detail shows twice.
- Shapes share the strips of `strips.py` (`strips.png`). A strip runs along its part; two dots are a sixteenth of a block everywhere.
- Until a shape exists, its flat picture stays.

## Layers
The count of the game and what falls away once shapes exist:

| | |
|---|---|
| In the game today | 228 |
| Shared surfaces: iron plate, metal strips, soft strips, odds, hearth | +5 |
| New blocks with a picture of their own: ice, canvas, ship's planks, nation's brick | +4 |
| Barrel, stove, press, rare brick: made of strips | 0 |
| Pictures that were there twice: chime, two of green barley | -3 |
| Replaced by shapes: casing_hole, motor_hole, chest_top, chest_side, furnace_front, furnace_front_lit, crusher, funnel | -8 |
| **Then** | **226** |

The lantern and the door keep their pictures, because the bag shows them flat.

## Known weak points
- `sheet.png` and `yard.jpg` show the flat pictures from before the strips; ingot, crusher, shaft and brick are newer in `strips.png`.
- Nights stay fairly bright. The strong dark with one amber light is a matter of light, not of pictures.
