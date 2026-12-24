# Shaped blocks and better trees

Design to code from. East +x, south +z, up +y. One **piece** = 1/8 block. Widths in sixteenths of a block (`/16`).
**[A]** = assumed, not measured or not in the code yet. Written against the code of 24 Dec 2026. Second draft, after review by three critics (builder, engine, art).
Bit tables, the volume formula and the turning of slopes were checked by script; nothing here was tried in the game.

## 1. The shape number
16 bits, 0 = full cube. The block id stays the material; no ids are spent on shapes (82 of 127 are used).

| Bits | Meaning |
|---|---|
| 15 `WET` | still water shares the cell (stage 8) |
| 14 `NATURAL` | made by the world: grown wood, or ground that is worth a whole block |
| 13-12 kind | 0 OCTANTS, 1 SLOPE, 2 POST, 3 MARK (a full cube with a note) |
| 11-0 | by kind |

- `normal(shape)` on every write: octants 0xFF -> 0; empty -> AIR; slope with all heights 2 -> 0, all 1 -> slab; upright POST 16/16 without NATURAL -> 0. Keeps bit 14.
- `legal(after)` for what clients send: known kind and style, normal, bits 14 and 15 clear. Never test `before` with it.
- MARK 1 = leaves put down by a player; they never go with a tree.
- Storage: `Chunk.shapes = new short[8][]`, a 16x16x16 section (8 KB) made on first use. Reading is a null check and an index. `set(block)` clears the shape, `set(block, shape)` keeps it.
- Disk and `ChunkData`: a count, then ints `index << 16 | shape & 0xFFFF` (the mask matters: a Java short with bit 15 set is negative).

### 1.1 OCTANTS
bit = x + 2z + 4y. Halves: W 0x55, E 0xAA, N 0x33, S 0xCC, bottom 0x0F, top 0xF0.

| Name | Mask |
|---|---|
| Slab / upright slab | 0x0F, 0xF0 / 0x55 0xAA 0x33 0xCC |
| Stair, high side d | 0x0F \| half(d): E 0xAF, W 0x5F, N 0x3F, S 0xCF |
| Stair, hanging | 0xF0 \| half(d): E 0xFA, W 0xF5, N 0xF3, S 0xFC |
| Outer corner (d, e) | 0x0F \| (half(d) & half(e)); NE 0x2F |
| Inner corner (d, e) | 0x0F \| half(d) \| half(e); NE 0xBF |
| Upright stair | whole minus one column; without NE 0xDD |
| Strip | upright NE 0x22; along x, bottom north 0x03 |

Volume = bit count. 21 layouts up to turning; the ones without a name are called "cut".
Collision = the mesh's boxes, from a table of 255 lists built at start (merge along x, z, y; at most 4 boxes).

### 1.2 SLOPE
Bits 9-8 base: 0 floor, 1 ceiling (mirrored in y), 2 upright, 3 cap.
**Floor, ceiling.** Bits 7-0: heights of the four corners in half blocks (0, 1, 2; two bits each), corner i = x + 2z, corner 0 lowest.

| Name | h0 h1 h2 h3 | Low byte |
|---|---|---|
| Ramp, high side E / W / N / S | 0202 / 2020 / 2200 / 0022 | 0x88 / 0x22 / 0x0A / 0xA0 |
| Low / high ramp E | 0101 / 1212 | 0x44 / 0x99 |
| Outer corner, high SE | 0002 | 0x80 |
| Inner corner, low NW | 0222 | 0xA8 |

*Surface:* two triangles. The dividing line joins corners 0-3 if |h0-h3| > |h1-h2|, 1-2 if less; on a tie the pair with the greater sum. Hips come out as min(x, z), valleys as max(x, z); turning a shape never changes it.
*Volume in pieces:* round((2(a+d) + b + c) * 2/3), a and d on the line, clamped 1..7: ramp 4, low 2, high 6, outer 3, inner 5.
*Vertices:* bottom quad; top as two triangles, one quad if h0+h3 = h1+h2; each side a quad from 0 to its two corner heights, a triangle if one is 0, nothing if both are. Send a triangle as a quad with the last vertex twice.
*Collision:* feet < greatest height under the footprint clipped to the cell: look at its four corners and where its edges cross the dividing line. Exact.

**Upright.** Bits 1-0 = the corner whose column is solid: a triangular pillar with two full walls and a diagonal one. 4 pieces. Hits if, for the footprint point nearest the solid corner, distance in x + distance in z < 1.

**Cap**, the ridge of a roof of odd width. Bits 3-0 = sides (E, W, S, N) the ridge runs out of. Nine points: centre ½, corners 0, middle of a side ½ if the ridge runs through it, else 0; eight triangles round the centre (merge coplanar ones).
None set = small pyramid. Slope 45 degrees. Pieces round((4 + sides) / 3). Collision: same test, plus centre and centre lines.

### 1.3 POST
Bits 5-0 directions in the order of `Funnels.SIDES` (down, up, +x, -x, +z, -z; opposite i ^ 1). Bits 8-6 size code, width 2(code+1)/16. Bits 11-9 style.

| Style | Use |
|---|---|
| 0 BRANCH | grown wood; tapers and bends |
| 1 LEAFY, 2 LEAFY_B | BRANCH inside a cube of the wood's own leaves (B: LOG with PINE_LEAVES) |
| 3 POST | both directions of one axis: columns, beams, and lying logs (16/16) |
| 4 FENCE / 5 FENCE_FIXED | sideways arms follow the neighbours / set by hand |
| 6 GATE | bit 6 axis, bit 7 open, bit 8 opening side; bits 5-0 zero |

Arms are stored, so one cell is enough to collide with it. On a change the server refreshes **only the arm facing the changed cell**, and not across an unloaded chunk (`World.get` says AIR there). When a chunk loads, border arms are worked out again on both sides.

*Vertices.* POST: 4 quads and a cap where the end is not covered. FENCE: post 4/16, per arm two rails 2/16 wide, y 6-9 and 12-15; its `down` bit = a foot down to the surface below (slab, ramp). BRANCH:
- Where two cells meet, the size is the smaller of the two widths. Every prism tapers between its two end sizes: no steps.
- Two opposite arms: one prism, 4 quads. **Two arms at a right angle: one slanted prism from face centre to face centre, 4 quads.** Cells going out, up, out, up then draw as one straight 45 degree limb.
- Three or more: a prism through one opposite pair, 4 quads from the centre per other arm; a centre cube only if there is no pair.
- One arm: to 3/4 of the cell, thinning to half, with a cap.
- A LEAFY cell draws its wood only if a side or the bottom touches air.

*Collision.* Boxes of width w: centre and arms (fence arms 4/16, full height). BRANCH of 6/16 or thinner stops nobody but can be pointed at. LEAFY as leaves. Closed gate 4/16 thick, open none. POST and BRANCH 16/16: full cube, cover 15, opaque.
*Pieces* = max(1, round(8(w/16)^2)): up to 6 -> 1, 8 -> 2, 10 -> 3, 12 -> 4, 14 -> 6, 16 -> 8. Fence 1, gate 2.

### 1.4 Hidden faces and light
`cover(shape, side)` = 4 bits, which quarters of the face are filled; quarter = first other axis + 2 * second (sides x: z,y; y: x,z; z: x,y), so cells that meet share the numbering.
Full cube 15. Floor slope: down 15, up 0, side quarters only where the edge line stays above them. Upright: 15 on its walls, 1 << corner above and below. BRANCH, FENCE, GATE, LEAFY 0. Table for 16384 shapes x 6 bytes at start.
- Quarters of an octant face on the cell border are drawn unless an opaque material covers them; then merged into at most 2 rectangles (table of 16).
- A full cube's face is drawn whole unless the neighbour covers 15. Slope side: hidden if all quarters it touches are covered, or beside a slope of the same base whose edge is as high at both ends.
- `opaque()` is false for shaped cells other than full cubes.

*Flood.* One value per cell as now. `blocked(A, B)` = `cover(A, toward B) | cover(B, toward A) == 15`. Neither spreading light nor the falling column of daylight passes a blocked face. Rooms under slabs, stairs and ramps are dark. Known small leak: two pockets in one cell (mask 0x99) share light.
*Smooth light in `face()`* must use the same test or slab walls leak: with F the cell in front, side cell S counts only if not `blocked(F, S)`; the diagonal only if reached unblocked through a side that counted. For corner darkening a cell is closed if opaque or blocked.
Border faces: corner values mixed over the rectangle. Inner faces: the same corner rule taken in the cell itself.
*Shade.* Full ramp 0.9 leaning north/south, 0.82 east/west; half ramps 0.95, 0.91; corners per triangle; hanging 0.65, 0.57. Limbs: upper long face 0.95, sides 0.8 and 0.64, lower 0.55, light = the brightest of the six neighbours, no corner darkening. Trunks of 12/16 and more still darken the ground at their foot.

### 1.5 Textures
Coordinates = position in the cell on the cube face's axes, so every texel sits where it would on a whole block. Sloped tops are projected from above, hanging ones from below, upright diagonals along x. The stretch of 1.41 is accepted.
Exceptions: grass and snow side faces count v down from the shape's own upper edge, so the green lip follows the slope and slabs keep it. Roof tile and planks on slopes turn the picture so that v runs uphill, per triangle.
Limbs and posts: bark along the limb, the middle w/16 across; caps show the middle of `log_end`. Lying logs: end picture on the axis.

## 2. Placing
### 2.1 One item, many shapes
The bag holds materials. **A hotbar place holds a material and a building shape** (`hotbars.txt`: `item:shape`), and its picture shows both. With a block in hand, hold **C** (or tap it to stay in the mode; tap again, change slot or Esc ends it):
nine pictures open over the hotbar; wheel or digit chooses. The digits always mean the same:
**1 Block, 2 Slab, 3 Upright slab, 4 Stair, 5 Slope, 6 Gentle slope, 7 Post, 8 Fence, 9 Gate.** Middle click takes material and shape.

| Key, any time | |
|---|---|
| F | turn the ghost a quarter |
| V | tip it: standing, hanging, upright (what the shape allows) |
| X | exact mode on/off: no joining, no corners, middle click copies the exact layout. Sign at the crosshair |
| Ctrl+Z | undo |

F and V are relative to the automatic result and last until slot or shape changes. Shift stays as it is (it also means "down" when flying, so it cannot be the modifier for roofs).

**Paying** (bag on): new item id = block item + 4096, "stone pieces". **Eight pieces become a block whenever they enter a bag, chest or pile.** Paying takes pieces first, then breaks a block. They are not in the big list. `Items.valid` must accept them. No recipes for shapes.
**Books that balance:**
- `worth(cell)` = 8 if NATURAL and not POST, else its volume.
- What is taken away, by digging or carving, pays pieces of `dugUp(block)` (stone -> cobblestone pieces, grass -> dirt). What is added costs pieces of the block itself.
- One action = one transaction over *all* cells it changes, neighbours that turned into corners included. If it cannot be paid, or an added box would overlap a player, that neighbour stays as it was.

Shapeable: stone kinds, cobblestone, sandstone, marble, basalt, obsidian, planks, logs, roof tile, screen wall, dirt, grass, snow, slime dirt, sand (layouts lying on the floor only). Not: ores, leaves, TNT, chest, machines, bedrock, cactus, meteor, rune.

### 2.2 Which cell, which layout
Pure function in `core`: `Placing.at(world, hit, look, item, family, turn, exact, hold) -> changed cells + cost, or refusal`. Client uses it for ghost and prediction, server for the decision, tests directly. `World.Hit` gains the exact point; the ray tests boxes or triangles in the cell and goes on if it misses.

**Cell.** Normally the cell beside the clicked face. Block, Slab and Upright slab of the same material fill the clicked cell if the point is on an inner face, or the neighbour cell if it is partly filled: result `old | new`, cost the added bits. Two halves make a block.
Different material: refused, ghost red. One cell, one material.
**A stair or slope on the tread, riser or slope of its own kind** goes to clicked cell + look direction + 1 up: flights and spirals without scaffolding.

d = look direction, but on a side face d = into that face.
| Shape | Rule |
|---|---|
| Block | logs lie along the axis of the clicked face |
| Slab | top face: bottom; underside: top; side: the half pointed at |
| Upright slab | side: against that face; top or underside: the half (across d) pointed at |
| Stair, Slope | high side d; hanging from an underside or the upper half of a side |
| Gentle slope | low; high if the cell on side -d holds the low one, or if side d is whole and side -d empty |
| Post / Fence, Gate | along the clicked face's axis, 8/16 / joins by itself, gate in line with the fence beside it |

A sloped face counts as a top face.
**Rows.** Clicking the end of a stair or slope of the same material and shape copies its layout. The first piece of a hold fixes direction, half and the plane of cells for the whole hold, and nothing is filled that was placed in the same hold.
**Corners** (d = high side; same half, same material, straight neighbours): neighbour on side d with high side e across it -> outer (d, e), unless the cell on side -e is like this one; neighbour on side -d with high side e -> inner (d, e), unless the cell on side e is like this one.
On placing, the four neighbours are tested once more and may turn from straight to corner. Digging a piece within 5 s of placing it turns them back; otherwise shapes never change by themselves.
**Caps:** Slope between two opposite slopes one level lower that rise towards it gives a cap; its open sides are the neighbouring caps and slopes' ridges, neighbours updated like corners.
**Fences** join fences, gates, posts, and sides whose lower half is covered (not leaves). Gates open away from you with the right button, touching gates together.

### 2.3 Walking
`Body.step` = 0.55 for players, 0 for everything else. Order in each substep: y; x with stepping; z with stepping; one snap down.
- Stepping: blocked sideways while on the ground: take the least rise up to `step` that frees the body, with head room. Never onto fences and gates.
- After a sideways move from the ground without a jump: snap down up to `step`, so ramps are not hops. Ramps need nothing special: the greatest height under the footprint runs on into the next block.
- Contact: y up to the greatest surface under the footprint, never above the y before the move. Boxes: rest against the side. Slopes and wedges hit sideways: halve the move 8 times, keep the last free point. Diagonal wall: try the same distance along the other axis, away from the corner.
- Eye: rises onto boxes ease out at 14/s; rises on slopes do not, or the view lags behind.

## 3. Changing shapes with a tool
**Changed by the user on 2026-12-24:** one separate tool, the chisel, does all of this for every material, without holding C for the two buttons. Pickaxe, axe and shovel only dig. The rest of this section still holds.

Tools are not items yet **[A]**. `Block.tool()`: pickaxe for stone kinds, roof tile, obsidian; axe for planks, logs, screen wall; shovel for earth, snow, sand. Hold or tap **C** with the tool in hand; in this mode the left button never digs.

| Input | Whole block, OCTANTS | SLOPE | POST |
|---|---|---|---|
| C + left | takes the marked corner | nothing; hint "C + 1-9 to change it" | removes an arm; on the post: thinner |
| C + right | puts a corner back | nothing, same hint | thicker |
| C + wheel or 1..9 | makes it that shape, as `Placing.at` would lay it | same | same |
| F / V | turns / tips it | same | same |

Taken: the octant just inside the point you look at. Put back: the one just outside it, if in this cell or a shaped neighbour of the same material.
**Preview:** outline of the result, corner red or green, hover text "stair -> slab, 2 pieces back". Undo: 32 actions, tool changes and placing alike, whatever is in hand.
**Where the corner goes:** straight into the bag as a piece, with a few crumbs; when building for free, nothing.
**Guards.** One change per click. Holding repeats the *same* change `before -> after`, only on new cells with that `before`: a cornice of 40 stairs is one click and one sweep, and one undo. The last corner cannot be taken. Wrong tool: "needs an axe". Living trees, ores, machines, chests: refused.
**Messages.** `Carve(n, x, y, z, before, after, tool, bag)` and `Undo(n, bag)`, n a running number. Server checks reach, tool, payment and that the cell still equals `before`, else `correct`. It acknowledges n; while a cell has unanswered edits the client holds back `BlockSet`s for it and applies the last one at the final answer. Otherwise the echo of click 1 undoes click 2.
An undo entry stores cells before and after and the exact items moved; undo reverses those in whatever mode, and is refused if a cell has changed or the bag lacks them.

## 4. Trees
**Source of the idea.** `treemendous` is a Minecraft mod by Kragnoth (the user), without a licence file **[A: the user is its only author]**. As its README tells it: outer logs turn into thin branches, crown branches carry leaves, limbs join only as they grew, losing the trunk drops the limbs.
Only the README was read. Bent prisms, storage, sizes and art here are our own.

### 4.1 Wood as a graph
Grown wood = BRANCH/LEAFY + NATURAL, whole trunks included (16/16). Two cells are joined only if both have an arm to the other. Touching trees stay separate; a player's log (shape 0) is never part of a tree.

**Same land whichever chunk is made first:** never read the canvas while planning.
1. A plan per tree in world coordinates, cached by source chunk. Reach at most 9 sideways.
2. A cell is barred if y <= `column(x, z).height` or it lies in a landmark's radius.
3. Trees are ordered by (chunk z, chunk x, number). The first that wants a cell owns it, even if step 4 takes it away again.
4. Flood each tree from its foot through cells it owns, drop the rest, clear arms without a partner. Then stamp what lies in this chunk.
Rivals are up to 18 blocks off, so gather trees from 5x5 chunks (3x3 now).

**Limb:** steps out and up in turn for 45 degrees. **Root:** cell beside the trunk with arms to trunk and down: a slanted buttress; higher ones stack 1-2 cells. Never thinner at the ground.
**Leaves** at most 4 steps through leaves from their own tree's wood. No leaf without a neighbour at its side.
**Widths:** bare limbs 8 -> 6, never under 6 (4/16 is one pixel at 40 blocks on 240 lines); 4 only inside LEAFY. Trunk steps differ by 4/16 or not at all.
At least 2 cells of every big limb show below the crown. The lowest crown layer keeps only leaves within 1 cell of a limb tip or the trunk (aim 40-60% open, in clumps); the layers above stay closed.

| Tree | Trunk | Limbs | Crown | Roots |
|---|---|---|---|---|
| Oak | 5-7 high; 16 lowest, then 12, last two 8 | 3-4 from max(3, tall-3), length 2-3 | from tall-1: lump 5x5x2 and a second 3x3x2, 2 aside and 1 up, on the longest limb | 2-3, 8 |
| Swamp oak | 16 -> 12, shifts 1 cell sideways half way | 4-5, length 3-4, first level, then up | flat, 1-2 thick, reach 4; vines 2-5 long | 4 arching, two cells out, 8 |
| Pine | 12 -> 8, lowest 3 cells bare | 4 LEAFY tips on the lowest tier only | tiers of 3 layers, r, r-1, r-2, next tier from r-1; two single leaves on top | none |
| Redwood | 3x3 or 2x2 full to 60%, then 1 wide 16 -> 8 | rings of 4 in the gaps, 2-3; 4-6 bare stubs below | upper half only, at most 4 from the middle, one empty layer in 6 | 12 |
| Jungle | 16 -> 12, bare | 5-6 ribs, 4-5 long | one disc, radius 5, 2 thick | 4, 12 wide, 3 high |
| Greatwood | 2x2 full | 6-8, 5-6 long, forking once, 12 -> 8 -> 6 | 3-4 domes of radius 3 on limb ends, sky between | today's stubs, each topped by a slanted 12 |
| Silverwood | 16, sides 12 | 6, 3-4 long, sweeping up | upright egg, height at least 1.6 x width | 4, 12 |
| Bush | none seen | one LEAFY cell | at most 2 high | none |
The island's giant tree stays shape 0: it never falls.

**Budget** (estimates **[A]**). Wood cells: oak 18, swamp 40, pine 20, jungle 50, silverwood 60, greatwood 110, redwood 120 + trunk; 4-8 quads each. Paid for by: **a leaf or LEAFY cell whose six neighbours are all leaves, opaque or grown wood of any width draws nothing.** The shell still draws its inward faces, so no sky shows through.
One modelled oak: 326 leaf quads today, about 365 with wood under this rule. Target: 25 forest, 25 jungle and 25 magic forest chunks at most 1.15 x today's quads on average.

### 4.2 Felling
Removing a grown cell clears the arms towards it, then floods each cut-off part (limit 4096 cells; beyond that nothing falls). A part with a down arm onto solid ground stays. If no part has one (the earth was dug away earlier), the largest stays. The rest falls: **only what this cut separated.** Digging the earth under a tree fells nothing.
Leaves: spread from fallen and standing wood together through unmarked leaves, 4 steps; nearest wins, ties stay. Vines go too.
- Cut through the trunk: the part **topples** away from the cutter round the far edge of the cut. T = clamp(1.2 sqrt(tall/6), 1, 2.2) s; first 0.15 s it leans 2 degrees and hangs; then angle 90 (t/T)^2.5 until the trunk line meets ground (server steps by 5 degrees). Leaves burst as they touch ground (at most 60 crumbs a tree). It lies for 0.4 s, then turns into drops from foot to tip.
- A limb: drops straight down, at most 1 s.

**Builders' guard:** if the falling part touches 3 or more solid blocks placed by a player **[A: solid blocks that are neither grown nor natural ground]**, the first dig is refused: "This holds up your building. Dig again to fell it"; within 3 s it goes through. A toppling tree never moves or breaks blocks.
Messages: `Fell(id, hinge, yaw, stop, T, cells[])` (client makes one mesh, shaded by its turned faces with `uModel`) and `BlocksSet` per chunk. Drops: at most 24 piles. Saving meanwhile writes the drops. Explosions gather removed wood and run this once.
Gives: every cell its pieces, an oak about 4-5 logs. Leaves nothing, as now. A stump stays and digs like any block.

## 5. Meeting the rest
24 lines ask `solid()`, `opaque()` or `replaceable()`; each must become a question to the cell: `World.boxes`, `cover`, `top`, `full`.
**Same block, other shape:** `World.set`, `GameServer.set` and `ClientWorld.set` stop when the block is equal; they must compare block *and* shape, or a stair turned slab is neither sent, saved nor drawn. `ClientWorld.around` must copy the shape sections. `occupied()` tests boxes.

| Part | Rule |
|---|---|
| Sand (gravel when it exists) | falls as a moving body 2 ticks after losing support, one per column and tick. Held by any cell below with `cover(up) != 0`. Landing on natural ground turns that whole; on anything else without support: becomes its item. Bodies wait at unloaded chunks and are saved. Overhanging sand made by the world sleeps until touched. Ghost says "will fall" |
| Everything else | never falls, snow and earth included. No strength, no props, no cave-ins |
| Natural ground, any shape | a Block, Slab, Stair or machine put on it makes it whole for free; same earth fills it; digging gives a whole block. Fences, posts and plants do not change it. Shovel + C + 1 sweeps an area whole for free |
| Plants | stand on `cover(up) == 15` or a floor slope of earth, drawn lower by 1 - height(½, ½) |
| Torches (none yet) | side: upper or lower two quarters covered; top: `cover(up) != 0`, or a post reaching up |
| Water, lava | shaped cells stop them. Stage 8: WET when set into still water; counts as a spring; removed -> water comes back |
| Smelting | what holds the item is the cell at y - 0.05: needs `cover(down) == 15` and lava under it. Slabs work |
| Belts, crushing gap, press | unchanged; a shaped cell in the gap blocks. A press reaches an item on a slab |
| Funnels, crafters pushing out | blocked only if the cell in front covers 15 towards them |
| Items on slopes | slide down the fall line: stone chutes (stage 8) |
| Shafts, cogs | never share a cell with a shape |
| Minimap | skips posts without leaves |
| Hover | "stone stair", "oak fence", "marble, cut, 5/8"; "living: cut the trunk" |
| Recipe screen | list unchanged; a material's page shows its nine shapes with cost, click sets the hotbar place |
| Saving | chunk VERSION 2 = blocks, biomes, shapes; version 1 reads as no shapes. New land raises `Terrain.VERSION`, which starts a new world as now: do stages 6 and 7 in one raise |

## 6. World generation
**Soft ground** is decided per *corner* of the grid, so neighbours agree. For the four columns that meet at a corner: m lowest, M highest top.
- M - m = 1: level A = m. M - m = 2 and a column of height m + 1 among them: A = m + 1. Otherwise no slope here.
- A cell of height h gets corner 0 if A = h - 1, else 2. All four 0: the cell becomes AIR and the one below takes the top material. No natural slabs.
- All conditions are asked of all four columns: no landmark, no cave at the top, h > SEA, top is grass, dirt, sand or snow, soft biome. `generate` needs the four diagonal columns of `wide` that it leaves out.
- (The simpler "0 if the lowest neighbour is one lower" makes a washboard on diagonal hillsides.)

**By land, not by noise:** plains, desert, beaches and snow are soft at every single step; forest, redwood, jungle, magic forest and swamp stay blocky, also drops of 2 and more. Easy to change: one flag per `Biome`.
**Trees** put full dirt under the trunk; that clears the slope.
**Structures.** Pagoda: tile slopes with hips and caps, first row the high half ramp (1212) so eaves are 8/16 thick, 1 cell overhang; upright slabs for screens; posts. Shrine, altar: stairs, 2-3 chosen broken corners each. Volcano: basalt slopes.
**Ruins** (new): floor 5-9 wide, walls 1-3 high broken in steps, one post, half a roof; about one per 30 chunks.
**Avoid:** changes of single cells (runs of 3 or more, or none); slopes in caves, under water, on ore; more than 200 shaped ground cells per chunk (60 in blocky biomes); nicks in cliff edges.

## 7. Build order
Tests are JUnit on `core` and `server`; mesher tests count quads.
1. **Slabs, upright slabs, stairs.** Storage, messages, saving, cover, both light rules, mesh, exact ray, stepping, families 1-4, pieces, C / F / V / X.
   Tests: save and load, v1 file loads, index survives bit 15; all 255 masks: box volume = bit count, no overlap; slab room dark, no light strip along an upright slab; two halves = one block, cost 8; stair -> slab reaches client and disk; three stairs up without a jump, not up a full block; ray passes over a slab.
2. **Carving and undo.** Tests: 10 000 random edits with switching of free/bag keep the total of pieces; stale `before` refused; two quick edits survive the echo; sweep changes only equal cells.
3. **Slopes, corners, caps.** Tests: heights of all 81 agree after turning; walking over ramp, hip, block never drops; corners 4 x 4; a corner's price is paid; roofs 9x7 and 8x6 close.
4. **Falling sand.** Tests: onto block, slab, fence, ramp, chunk edge; nothing lost.
5. **Posts, lying logs, fences, gates.** Tests: arms over chunk borders after unloading; no step onto a fence; foot on a ramp.
6. **Trees and felling**, 6 seeds a kind. Tests: all wood joined to the foot, arms match, leaves within 4; chunk bytes equal in any order; cutting the lowest trunk leaves stump and roots only; log cabin and treehouse stand; twig cut on an undermined tree fells only the twig; quad budget.
7. **Soft ground, structures, ruins.** Tests: equal corners at all shared edges; diagonal hillside gives (2,2,2,0) everywhere; quads per plains chunk.
8. WET, item chutes, more ruins.

## 8. Rejected
- A block id per shape: ids run out, list floods. Finer grid (4x4x4): unreadable at our resolution, 64 bits a cell.
- Two materials in one cell: doubles storage, drops, light and tools; perhaps later as a thin cover plate.
- Strength for buildings: punishes bridges and roofs.
- Fences 1.5 high: an invisible wall. Diagonal arms for limbs: the bent prism gives 45 degrees free.
- Alt or Super: window managers take them. Shift as "exact": sinks a flying builder.
- Strip as its own shape, moving single slope corners by hand, twigs of 2/16, pine limbs, bush stems, nicks in cliffs: work without pay-off.
- Wedge by pointing at the edge of a face: half of all eave clicks would hit it by accident.
- Shapes that keep following their neighbours (other than fences): they undo hand-made edges.
- Falling trees as real bodies: cost and jitter for one second of show.
- Smooth patches by noise: borders between soft and blocky in every view look like a fault.
