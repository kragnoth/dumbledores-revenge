# Style guide: 32x32 original art in a comic, PureBDcraft-like manner

Decision (user): every block and item texture is **32x32**, drawn from scratch, evoking the look the crew played with.
Nothing here was copied or extracted from a texture pack. Observations come from video stills; the drawing rules
(grid sizes, step counts, albedo hex values) are **our spec**, translated from those observations to a 32x32 grid.

Frame paths are relative to `research/frames/art/`.

---

## 1. Drawing rules at 32x32

### 1.1 The look in one paragraph
Hand-inked cartoon. Few, large, clearly shaped motifs. Each motif is a flat colour cell with one lighter plane, one darker
plane and a darker same-hue contour. No per-pixel noise, no dithering, no photo grain. Corners are chipped and angular
(pentagons and hexagons rather than circles). Materials are told apart by *motif shape* first, hue second.

### 1.2 Shade ramp
Use a **5-step ramp** per material, plus one optional accent.

| Step | Role | Lightness against base (HSL) | Share of tile |
|---|---|---|---|
| S0 | outline / deep crack | -22 to -28 | 10-18% |
| S1 | shadow plane | -9 to -12 | 20-25% |
| S2 | base | 0 | 35-45% |
| S3 | light plane | +7 to +9 | 15-20% |
| S4 | highlight edge | +15 to +18 | 3-6% |

- Shift hue as you go: shadows 5-10 degrees towards blue/purple (greys, greens) or red (browns); highlights towards yellow.
- S0 is **never pure black on natural blocks**. Use the darkened hue. Near-black (#14110F) is for coal, machines, tools and item outlines.
- Never put S4 directly beside S0 for more than 3 px in a row, except on metal and gems.

### 1.3 Outlines
- **Terrain:** internal contours only, 1 px, S0. Let a contour thicken to 2 px at junctions where three cells meet. No frame round the tile edge.
- **Manufactured blocks** (planks, machines, bricks): 1 px S0 contour plus a 1 px bevel (S4 on top/left, S1 on bottom/right).
- **Items and tools:** closed 1 px near-black outline round the silhouette, S0 of the local hue for internal lines.
- Contours are broken strokes, not a full net: drop roughly one segment in five so the surface breathes. Cobblestone is the exception; its net is closed.

### 1.4 Light, highlights, gradients
- Light comes from the **top-left** on every texture. Upper-left edges of a motif get S3/S4, lower-right edges get S1.
- Highlight on stone, dirt, wood: a 1 px S4 run, 3-6 px long, on the upper-left edge of about half the motifs.
- Highlight on metal, gems, glass: a hard-edged diagonal band 2-3 px wide, S4, plus a single 1-2 px glint.
- Gradients are **stepped**: 2-3 flat bands inside a motif, band edges following the motif shape. No smooth ramps, no dithering.
- Do not bake in ambient occlusion or a vignette; the engine shades faces and corners.

### 1.5 Motif size and tiling
- Terrain motif: **8-14 px** across, so 5-9 motifs per tile. Machine features: 6-12 px. Smallest readable detail: 2x2 px (1 px only for highlights and cracks).
- Draw on a torus: a motif cut by the right edge continues at the left, and top to bottom. Draw with the canvas offset by (16,16), then check a 4x4 tiling.
- No single motif may be noticeably brighter or darker than its neighbours; keep whole-tile lightness within +/-4 between quadrants, or the tiling shows.
- Common ground (stone, dirt, grass, sand): 2-4 variants or random 90/180 degree rotation of the *top* face is recommended. Do not rotate faces with a direction (log side, planks, sand ripples only by 180).

### 1.6 Ores
- Start from the exact stone tile, then **draw nodules over it**: 5-7 nodules, 4-7 px each, scattered with none touching; 1-2 may cross an edge and wrap.
- Nodule = chipped polygon: 1 px S0 contour, body in two flat planes, 1-2 px glint upper-left. Under it, a 1 px S1 stone shadow on the lower-right so it looks set in.
- Tell ores apart by **shape as well as colour** (players say this about the pack in Jaffa 3 [06:00] and 9 [09:00]): coal = black pentagons; diamond = pale cyan hexagons; nikolite = round teal beads; redstone = red round beads (glow when touched); iron = tan chunky pentagons; gold = yellow blobs with a stronger glint; lapis = blue slivers; gems (ruby, sapphire, green emerald) = upright lozenges; copper = orange kidney shapes; tin = pale squares; silver = pale blue-white shards; tungsten = near-black rectangles with a blue glint; uranium = green lozenges with a faint halo. Coal seen; diamond and nikolite shapes from the dialogue; the rest are our design choices.
- The same nodule stamp goes on netherrack, moon rock and Mars rock for those variants.

### 1.7 Machines, pipes, plants, liquids, glass
- **Machines:** 2 px frame, S0 contour, bevel; 4 corner studs (2x2 px, S4 top-left pixel); one recessed 14-20 px centre feature that names the machine (grille, gauge, drill, flame slot). Put the feature on the front only; sides carry the plain casing, top a hatch or vent. Active state: swap the feature to its lit palette and add a 1 px bloom ring; animate 2-4 frames.
- **Pipes:** drawn as an open cage. 4 px corner rails, a cross-brace per 16 px, transparent inside so items show. Tint by material (wood brown, cobble grey rough, stone grey smooth, iron pale, gold yellow, diamond cyan, obsidian violet-black).
- **Wires:** 2-4 px strand, S4 centre line, S0 edges. Powered = shift to the lit ramp (red alloy #5A1210 off, #FF2A12 on).
- **Plants:** crossed quads. 3-6 pointed blades, 2-4 px wide at the base, two tones each (light left, dark right), dark contour at the base only. Flowers grow in **clumps of 3-5 heads**, each head 4-6 px, never one large bloom, unless the plant is a giant flower.
- **Leaves:** cut-out alpha (0 or 255 only). Overlapping pointed leaves 6-9 px long; 15-25% of pixels empty.
- **Liquids:** 3-4 broad wavy bands, 2 tones plus thin S4 crest lines. Water alpha about 65-70%, 16-32 frames, slow. Lava is a net of dark crust plates (8-12 px polygons) with bright cracks between, 16-20 frames, slower. Oil: near-black with two violet-grey sheen streaks.
- **Glass:** 1-2 px pale frame, two short diagonal glints, otherwise empty.
- **Lamps:** pale metal frame with corner studs, saturated flat glass, a lighter centre; lit state adds a halo quad.

### 1.8 Items and GUI icons
- 32x32, diagonal bottom-left to top-right for tools, 2 px margin. Chunky, oversize heads; 1 px near-black outline; 3 flat planes on the metal, one highlight band.
- Ingots: three-quarter bar with a bright top. Dusts: a low heap with 3-4 grains. Gems: faceted hexagon.

### 1.9 Check list before a texture is accepted
1. Exactly 32x32, at most about 12 colours. 2. Tiles 4x4 with no seam or obvious repeat. 3. Reads correctly at 16x16 and at 8x8 (distance).
4. Still identifiable in greyscale. 5. Light from the top-left. 6. Not traced or pasted from any pack.

---

### 1.10 Rules that keep things apart
**S** = `tools/draw_textures.py` checks it on every run. Lightness (L) and distance (dE) are CIE Lab. The distance of two pictures is the mean over all dots that either fills; a dot filled in only one counts 60 (50 in lightness).

1. **S** Tools of one kind, and ingots, differ by at least 18 dE *and* 8.5 L. Each tier has its own ramp, outline, joint (cord or ferrule) and head.
2. **S** Ores in the same rock differ by at least 12 L: each metal has a form of its own.
3. Two different things never share the same filled shape. Variants of one thing may.
4. **S** Mean chroma of natural ground, rock and leaves is at most 45. Lava, hot meteor and cactus may be louder.
5. **S** At most 5% of the dots have none of their colour around them; 10% in thin plants and things.
6. **S** Ground lies between L 10 and 95.
7. **S** Stone and dirt are one picture of 64x64, cut in four. Shifted by one block it must not look like itself (correlation at most 0.2). `Textures.field` picks the quarter by the place of the block.
8. **S** Steps of a ramp are at least 4 L apart.
9. **S** Outlines of tools and ingots are dark (L 36 or less) and keep the hue of the material.
10. Parts of a creature that carry meaning (horn, face, eye, beak) differ from what lies behind them by 25 L.
11. Ripe fruit lies in a bed of the darkest leaf colour, one dot wide.
12. **S** On ground, rock and cut ends no half is more than 3 L lighter than the other, not counting a rim of 4 dots. Light belongs to stones and rings, not to the face.
13. Things are judged on the colour of the slots, `#8E98B8`. What has the same lightness needs its dark outline there.
14. The front of a machine shows what it does. A dark hole in a frame is only for shafts.
15. No boards in anything that is not made of boards.
16. No anti-aliasing and no dithering. Chips are at least 2x2 dots.
17. What moves keeps its shape; only the colours take turns, in four steps (`NAME_f1` to `NAME_f3`, swapped in place by `Textures.animate`).
18. Every new picture is looked at enlarged, 4x4 in the game, in grey, and beside its three nearest relatives.

The game may use 230 layers of the 256 that OpenGL 3.3 promises; `MesherTest` counts them.

## 2. Test set

"Observed" hex values were sampled from compressed video, so they include the game's light level and tone. "Paint" values are the brighter
albedo to draw with, S0 to S4; they are our estimate for a full-daylight look, not measurements.

### Grass block, top
- **Observed:** #415A1C, #2B3E10, #4B6028, #1C2D05 (`jaffa-001/rtMim1O_2SQ-60.png`, daylight); #3F4D29 in a duller biome (`jaffa-039/OeWfVVxcCaU-1200.png`).
- **Paint (temperate):** S0 #26390F, S1 #3A5518, S2 #4A6A20, S3 #5B7D2E, S4 #739443 (user's choice after seeing the first test set). If grass is biome-tinted, paint the same ramp in neutral grey (#6A6A6A, #969696, #BABABA, #D6D6D6, #F2F2F2) and multiply.
- **Pattern:** the calmest tile in the set. Flat S2 field; 10-14 short curved brush strokes, 4-7 px long and 1-2 px wide, half S1 and half S3, all leaning within 30 degrees of one direction; 4-6 single S4 tips. No S0 lines except two or three 2 px ticks.
- **Biomes:** see section 4.

### Grass block, side
- **Observed:** dark green lip over brown dirt (`jaffa-030/yRVAsvIGn5g-200.png`, right-hand bank; `jaffa-009/PZphotgSrNU-200.png`, terraces).
- **Paint:** grass ramp above, dirt ramp below.
- **Pattern:** top 7-9 px grass, ending in 6-8 pointed blades hanging 2-6 px further, uneven in length. Each blade: S2 body, S3 left pixel, S0 tip outline. A 1 px dirt-S0 shadow under the fringe. The rest is the dirt tile unchanged, so it lines up with dirt blocks below. For tinting, keep the fringe as a separate overlay.

### Dirt
- **Observed:** lit #543B26, #442F1C, #3D2A18; shaded #342417, #24170D (`jaffa-001/rtMim1O_2SQ-300.png`, close wall, the best reference).
- **Paint:** S0 #3E2614, S1 #5A3A20, S2 #74492A, S3 #8C5C36, S4 #A87446.
- **Pattern:** 6-8 large irregular angular clods, 8-14 px, like broken clay. Each clod: S2 body, S3 plane along the upper-left third, S1 along the lower-right. Clods separated by S0 cracks 1 px wide, 2 px at junctions. Leave two 3-4 px S1 chips in the gaps. No pebbles, no speckle.

### Stone
- **Observed:** #847C77, #77706B, #66605B, #605B58, #534E4B (`jaffa-001/rtMim1O_2SQ-300.png` floor; `moon-001/-R6l_UERq_Q-200.png` tunnel, #65615E and #5B5754).
- **Paint:** S0 #5F5956, S1 #7A736F, S2 #8E8783, S3 #9F9893, S4 #B5AEA8. Slightly warm grey.
- **Pattern:** smooth, softly faceted slab. 5-7 broad cells, 9-15 px, separated by **thin, low-contrast S1 lines**, with S0 only at 3-4 junctions. One S3 plane per cell on its upper-left; short S4 ticks on three cells. Lines curve and stop short; the net is open. It must be visibly quieter than cobblestone.

### Cobblestone
- **Observed:** shaded wall #8E8580, #746A68, #615756, joints #504746; sunlit floor #A49896, #958887, #867A78 (`moon-021/8Wa5ha_MwlM-400.png`, the best reference).
- **Paint:** S0 #4F4644, S1 #736866, S2 #8F8482, S3 #A59A97, S4 #BFB5B2. Slightly pinker and more contrasty than stone.
- **Pattern:** 12-15 tightly packed **angular** polygons (4-6 straight sides, only the tips softened), mixed sizes from 4 to 10 px. **Closed** joints, S0, 1 px, 2 px at junctions. Faces are nearly flat: S2 fill, a thin S3 edge upper-left, S1 edge lower-right; make 3 stones S3 all over and 3 stones S1 all over for variety. No domes, no dots.

### Sand
- **Observed:** #F3E4B4, #EFDFA7, #ECDB9B (`jaffa-039/OeWfVVxcCaU-1200.png`, single block in sun).
- **Paint:** S0 #C9B074, S1 #DECB90, S2 #ECDCA4, S3 #F4E8BC, S4 #FBF3D6.
- **Pattern:** 4-5 roughly horizontal wind ripples across the tile, each a wavy S1 line 1 px thick with a parallel S3 line directly above; amplitude 2-3 px, spacing 6-8 px, wavelength 16 or 32 so it wraps. S0 only as 3-4 short ticks in troughs. Lowest contrast in the set. Same tile on all faces.

### Log, side (oak)
- **Observed:** #665334, #4E3E24, #3A2C18, #281D0E (`jaffa-030/yRVAsvIGn5g-200.png`, trunks); same look in `jaffa-039/OeWfVVxcCaU-1200.png`.
- **Paint:** S0 #33230F, S1 #54401F, S2 #745A30, S3 #927442, S4 #B08F58.
- **Pattern:** 5-6 vertical bark plates, 4-7 px wide, edges wandering 1-2 px. Between plates, S0 grooves 1-2 px wide that taper out and restart. Each plate: S3 strip down its left side, S1 down its right. Two or three plates split by a short diagonal S0 crack. Must tile vertically without a break; no horizontal lines.

### Log, end (oak)
- **Observed:** **not clearly seen** in any still checked. Design from the side and plank colours; confidence "background".
- **Paint:** bark ring from the log-side ramp; wood S0 #6E4E25, S1 #96713A, S2 #B98F4F, S3 #CDA765, S4 #DEBE82.
- **Pattern:** 3 px bark border, broken outline, S0 inner contour. Inside, 3 concentric **rounded-pentagon** rings, 1 px S1, 4 px apart, slightly off centre; S3 fill on the upper-left of each ring; a 3 px S1 heart. Two 1 px S0 radial splits, 5-7 px long, from the edge inward.

### Leaves (oak)
- **Observed:** very dark green, #35361F, #1F2512, #141A0A in shade, serrated edge, sky showing through gaps (`jaffa-030/yRVAsvIGn5g-200.png`, `jaffa-039/OeWfVVxcCaU-1200.png`); individual overlapping pointed leaves are clearest on the blue tree in `jaffa-094/eiTo4sFwcTo-600.png`. Jungle leaves: #2C3E11, #202D0A, #3F4E23 (`jaffa-101/UsPQHDxlPJo-300.png`).
- **Paint:** S0 #182609, S1 #273B11, S2 #38521B, S3 #4B6A28, S4 #67863C (user's choice after seeing the first test set). Neutral-grey version as for grass if tinted.
- **Pattern:** 12-16 pointed oval leaves, 6-9 px long and 4-5 px wide, overlapping like scales, pointing mostly down with +/-40 degrees of turn. Each: S2 body, S3 upper-left half, S1 lower-right half, a 1 px S0 contour on the lower edge. 15-25% fully transparent gaps, 2-4 px each. Opaque "fast" version: fill the gaps with S0.

### Planks (oak)
- **Observed:** #6E5733, #644E2B, #564326 (`jaffa-030/yRVAsvIGn5g-200.png`); #593F1C in lamplight (`jaffa-059/1AXlz2ekj2k-800.png`); structure clearest in `jaffa-030/yRVAsvIGn5g-200.png`: broad boards with a raised cross-bar edge, close to a crate lid.
- **Paint:** S0 #59401C, S1 #83622F, S2 #A57F41, S3 #BB9552, S4 #D2AF6C.
- **Pattern:** 4 horizontal boards, 8 px each: S4 top row, 5 px S2, S1 row, S0 gap row. One vertical S0 butt joint per board, staggered by 16 px. Grain: two S1 strokes per board, 6-10 px, slightly wavy; one 3 px knot on two of the boards. Two 1 px S0 nail dots at each joint. Other woods keep the drawing and change the ramp.

### Coal ore
- **Observed:** stone #7A746F, #67625E, #5D5854 with nodules #212020 (`jaffa-001/rtMim1O_2SQ-300.png`, two blocks beside the pickaxe).
- **Paint:** stone ramp, plus coal #14110F contour, #262324 body, #3A3638 light plane, #6B6668 glint.
- **Pattern:** stone tile, then 6-7 **pentagon** nodules, 4-7 px, clustered loosely round the centre. Upper-left half in the light plane, one 1-2 px glint each, 1 px stone-S1 shadow on the lower-right.

### Iron ore
- **Observed:** cream-tan pentagons with a rusty brown upper side, in dark torchlit stone (`jaffa-001/rtMim1O_2SQ-900.png`, top left; #4E4432, #433724 as lit). **Probably iron; gold cannot be fully excluded** because of the torchlight.
- **Paint:** stone ramp, plus #5E3F2A contour, #9A6A48 rusty plane, #CFAE8C light plane, #EAD2B6 glint.
- **Pattern:** as coal, but 4-5 squat **pentagon** nodules, 5-8 px wide, plus 3-4 loose chips of 2x2 px. Unlike coal, the rusty plane is the *upper* half and the light plane the lower half, so it looks like a broken face. Keep it pinkish-tan so gold (#F2C530) stays distinct.

---

## 3. Lighting, fog, sky

| Item | Observed | Suggested value | Frame |
|---|---|---|---|
| Day sky, high | #74A8F1 | #74A8F1 | `jaffa-001/rtMim1O_2SQ-60.png` |
| Day sky, horizon | #7BABEE | fade to #B4CFF6 at the fog line | same |
| MoonQuest day sky | #A8C7FB, #92B4FD | #9BBDFD | `moon-018/ptZzWw6OvIQ-800.png`, `moon-002/V5QduTmOx5k-1300.png` |
| Overcast/green-tinted horizon | #93ACB2 | #97AFAB | `jaffa-030/yRVAsvIGn5g-200.png` |
| Dusk, high to low | #232230 to #B98B6A | #232230, #817276, #9C7869, #B98B6A | `jaffa-094/eiTo4sFwcTo-120.png`, `jaffa-009/PZphotgSrNU-200.png` |
| Night sky | #010101 | #05060A with small white stars | `jaffa-001/rtMim1O_2SQ-700.png` |
| Torch core / edge | #EED93D / #B8750D | light 14, warm tint #FFD9A0 | `jaffa-009/PZphotgSrNU-750.png` |
| Fire | #F4CF37, #DE870E, #AC5208 | light 15 | same |

- Face shading (standard for the era, background knowledge): top 1.0, north/south 0.8, east/west 0.6, bottom 0.5, multiplied by light level.
- Smooth corner shading is visible in the stills (soft dark corners in the tunnels), so keep per-vertex ambient occlusion.
- Fog: linear, from about 25% of view distance outside to full at the edge, colour matched to the horizon. Under water: dense blue-green. In lava: orange, about 2 blocks.
- MoonQuest ep 5 [00:30-01:30] discusses shaders. Treat shader looks as optional, not the base look.

## 4. Biome and sky colours
Values marked BoP and GC are the numbers in the mods' own source code (facts, not art). Unlisted fields use the vanilla default.

**Foliage level (user's choice):** all greens are drawn dark and olive. For green grass or leaf tints in the table, multiply HSL lightness by about 0.81 and saturation by about 0.92, and nudge the hue slightly towards yellow. The table itself keeps the source values.

| Biome / place | Sky | Grass | Leaves | Water | Source |
|---|---|---|---|---|---|
| Temperate default | #74A8F1 | #4A6A20 | #38521B | #40606A-#608196 observed | frames |
| Moon | #000000, stars always, no clouds (seen: `moon-049/OTdYoXOxLyU-200.png`) | n/a | n/a | n/a | GC, frames |
| Mars | #000000 in code; dark grey #434343 to #3C3C3C with stars on screen (`moon-093/vly80JT9N9o-400.png`, probably Mars) | n/a | n/a | n/a | GC, frames |
| Ominous Woods | #4D5970 | #3F4151 | #3F4151 | #1E1B26 | BoP |
| Mystic Grove | #FF9BC6 | #69CFDB | #6FE2C9 | #EA389A | BoP |
| Sludgepit | #6B6B48 | #746429 | #919134 | #AF9200 | BoP |
| Deadlands | #442121 | ash | n/a | #FF0000 | BoP |
| Badlands | #95C2C7 | hardened clay | n/a | default | BoP |
| Mesa | #F29776 | red rock | n/a | default | BoP |
| Fungi Forest | #59DBD4 | #51C683 | #51C683 | #00FF2E | BoP |
| Tropics | #32DDFF | default | default | default | BoP |
| Volcano | #7A7A7A | ash stone | n/a | default | BoP |
| Wasteland | #9FB296 | #9DA078 | n/a | #E5FF00 | BoP |
| Silkglades | #CECDC8 | #CCC9AD | #D7DBB6 | #FFFF77 | BoP |
| Origin Valley | #80CCFE | #A2FF5F | #3AFF00 | default | BoP |
| Quagmire | #BDC4BE | #9E8B69 | #9E8B69 | #CC5100 | BoP |
| Bayou | #ACC4BC | #8BAF6B | #B0E088 | #FFD932 | BoP |
| Crag | #4B7272 | crag rock | n/a | #0E6A35 | BoP |
| Dead Swamp | #627268 | #66704C | #66704C | #A2AD51 | BoP |
| Dead Forest | #96A8B7 | #BCA165 | #BCA165 | default | BoP |
| Frost Forest | #CEE0EA | #ABD6BC | #ABD6BC | default | BoP |
| Moor | #A0C5D3 | #619365 | #619365 | #588276 | BoP |
| Jade Cliffs | #B7CCAD | #7CA568 | #8ACC6A | default | BoP |
| Sacred Springs | #1E70FF | #00995B | #00995B | default | BoP |
| Jungle (BoP version) | #8CC48F | #62A03B | #6BBC3C | #A3F5C9 | BoP |
| Swamp (BoP version) | #3F5054 | default | default | #E0FF70 | BoP |
| Desert (BoP version) | #D3C28F | sand | n/a | default | BoP |
| Icy Hills | #FFFFFF | snow | n/a | default | BoP |
| Cherry Blossom Grove | default | #A3FFAA | #A3FFAA | default | BoP |
| Lavender Fields | default | #A1C36D | #A1C36D | default | BoP |
| Rainforest | default | #1AD86C | #14E26F | default | BoP |

BoP: github.com/Glitchfiend/BiomesOPlenty, tag BOP-1.1.2-1.6.4. GC: github.com/micdoodle8/Galacticraft, branch MC1.6.
The exact versions in the crew's MoonQuest pack are not known.

## 5. GUI and HUD (observed in both series)
- **Crosshair:** white 1 px **pentagon outline**, about 5% of screen height, no cross.
- **Hotbar:** 9 separate near-black tiles, each tilted a few degrees at random. Selected slot = thick red pentagon outline (#E02A1E).
- **Bars:** health = red pentagons (left), hunger = small drumsticks (right), armour = grey pentagons above health. Thin green XP bar with a dark track; level number in bright green, centred.
- **Containers:** golden-brown plank panel (#A87432, lines #7A5224) with a darker 2 px frame and X-shaped rope or nail marks at the corners. Slots sit on a parchment-beige inset (#C9B58C) as faint darker pentagons, not squares. A large lozenge/arrow of paler parchment frames the 3x3 crafting grid and points at the result.
- **Unskinned mod screens** keep a flat pale-grey panel with square slots. Our game should skin every screen the same way.
- **Buttons:** cracked grey stone bars, dark outline, white text. **Tooltips:** near-black with a violet border.
- **Font:** wide, angular, pixel-techno capitals and lower case with a dark drop shadow. MoonQuest's later stills use a rounder comic font. Draw or license our own.
- **Minimap:** Jaffa to ep 92 square, top right, coordinates beneath; Jaffa from ep 93 round with compass letters; MoonQuest square, top left.
- Frames: `jaffa-001/rtMim1O_2SQ-500.png`, `jaffa-010/d6yAdYeA8oU-700.png`, `jaffa-093/`, `moon-001/`, `moon-002/`.

## 6. What pack was it?
- **Sphax PureBDcraft: confirmed** for the start of the series. Jaffa ep 1 [01:00] names it, and [01:30] mentions community-made Tekkit textures.
- **Same family in both series:** the pentagon HUD, plank GUI and block drawing match in Jaffa 1, 93 and 117 and MoonQuest 1, 18 and 96. MoonQuest ep 1 [07:30] says they lack full Sphax textures for everything.
- **Resolution: not settled.** Jaffa ep 46 [06:30] refers to "64-bit" Sphax, which suggests 64x. A fan-made Sphax-style pack for YogCraft came in 64x and 128x (https://forum.feed-the-beast.com/threads/helpful-ftb-yogcraft-modpack-full-texture-pack-single-download.19846/). My measurement on held tools was inconclusive. No evidence found for 32x. This does not matter now that 32x32 is chosen.
- **The crew did not all match.** Ep 46 (a bench is white for one player) and ep 76 [03:30] (the mass fabricator looks different for two players).

Visible or spoken pack changes:

| Episode | Change |
|---|---|
| Jaffa 7 [16:00] | Cookies about to be retextured by the crew as Jaffa Cakes |
| Jaffa 10 [02:30] | A "new texture pack"; Nether Ores untextured in it |
| Jaffa 86 [15:30] | A new texture pack version; Jaffa Cakes look differs between players |
| Jaffa 93 | Whole mod pack changes; round minimap, same Sphax look |
| Jaffa 95 [07:00] | Textures broken for one player, blamed on missing mods |
| MoonQuest 3 [08:00], [22:30] | Untextured red cobble ("baked beans"); plan to edit the pack |
| MoonQuest 10 [06:30] | "New texture pack": baked beans now redder |
| MoonQuest 18 [06:00] | They consider going back to the old texture |
| MoonQuest 94 [07:00] | Grass retextured as gold block by one player as a joke |

### Licence
- BDcraft EULA (https://bdcraft.net/eula/): a revocable, non-transferable licence "solely for your personal, non-commercial purposes"; no distribution to third parties; no commercial use; the content remains BDcraft's property. Modification and reuse in other games are not addressed there, so treat them as not permitted.
- The site's general terms (https://bdcraft.net/terms-and-conditions/) say nothing on texture reuse. Trademarks need written consent, so do not use the names "Sphax", "PureBDcraft" or the BDcraft logo in the game.
- Minecraft and mod textures carry their own licences; none may be shipped. BoP's licence is of the CC BY-NC-ND kind. Tinkers' Construct code is MIT. Galacticraft's code header is LGPLv3, with asset terms unclear.
- A general comic style is usually not protected, while specific drawings are. This is not legal advice: avoid side-by-side tracing, and keep working files that show original drawing.

## 7. Caveats
- Stills are 720p compressed video. Hex values are approximate and include in-game light.
- Paint ramps are my estimates and should be tuned after viewing the test set in the engine.
- Log end was not seen. Iron ore is a probable identification.

## 8. Mod lists

**Which pack when**

| Series | Pack | Evidence |
|---|---|---|
| Jaffa Factory 1-92 (from June 2012) | Tekkit, the pack now called Tekkit Classic, Minecraft 1.2.5 | Ep 1 [01:00]: a new Tekkit 3 had just come out |
| Jaffa Factory 93 onward (15 March 2013) | YogCraft, Minecraft 1.4.7 | Ep 93's description says the factory was updated to a new version with mods missing; the minimap and HUD change in the same episode |
| MoonQuest (from 8 October 2013) | The crew's own custom pack | Mod list in the video descriptions. It is **not** the later public Yogscast Complete Pack |

- **Tekkit Classic:** RedPower 2, IndustrialCraft 2, BuildCraft, Additional Pipes, Equivalent Exchange 2, Railcraft, ComputerCraft, CCSensors, Iron Chests, Compact Solars, EnderStorage, WR-CBE, Advanced Machines, Charging Bench, Cropnalyzer, Nuclear Control, MFFS, Nether Ores, Power Converters, TubeStuff, Balkon's WeaponMod, NEI, Inventory Tweaks, Rei's Minimap. **Not an official list:** it is rebuilt from https://github.com/MyNameIsTrez/Tekkit-Classic-Item-Icons (folder names) and https://www.curseforge.com/minecraft/modpacks/takemebacktotekkit. The official page, https://technicpack.net/modpack/tekkit.552560/mods, refused automated reading.
- **YogCraft** (https://ftbwiki.org/YogCraft_Pack): BuildCraft, Thermal Expansion, ComputerCraft, Misc Peripherals, EnderStorage, Equivalent Exchange 3, Forestry, Extra Bees, Gravity Gun, IndustrialCraft 2, Advanced Machines, Nuclear Control, MFFS, Iron Chests, Modular Powersuits, Portal Gun, Power Converters, Railcraft, RedPower 2, Soul Shards, Steve's Carts 2, Thaumcraft 3, Twilight Forest, Xeno's Reliquary, plus interface and library mods. The series also used Flan's Mod and Useful Foods, which the public pack left out.
- **MoonQuest** (descriptions of eps 1, 30 and 96): Not Enough Items, Damage Indicators, Biomes O' Plenty, Artifice, BiblioCraft, Soul Shards, Universal Electricity, Galacticraft, ICBM Sentry and gadgets, Resonant Induction, Atomic Science, Rei's Minimap, Dynamic Lights, TreeCapitator, Mystcraft, BuildCraft, Hats, Chicken Shed, Custom Recipes, Tinkers' Construct, Shaders Mod, Archimedes Ships, Tux Weapons, MrCrayfish Furniture, TubeStuff, Dimensional Anchor and small tweaks. Later episodes also show Thaumcraft-like and Witchery-like content that this list does not name.
- **Yogscast Complete Pack** (https://atlauncher.com/pack/YogscastCompletePack): Minecraft 1.6.4, 193 entries including libraries. Most of its mods are not in this catalogue.

## 9. How to read blocks.tsv and worldgen.tsv
- **pack** is the first pack in which the block appears. Tekkit Classic mods mostly continue into YogCraft.
- **confidence** covers the block, not our drawing. `seen` = visible in a cited still (identification doubts are written in the reference). `sourced` = the name comes from a cited list or code. `background` = from memory.
- Except for the frame-based rows, **palettes and patterns are our own designs** in this style, chosen from what the block is known to be.
- Five-value palettes run S0 to S4. Longer lists add accents after the ramp; ores list nodule colours, then host rock.
- Families with one drawing are grouped where listing each member adds nothing: RedPower microblocks, tinted panes and Galacticraft sealable cables.

**Incomplete mods**
- Tekkit Classic: Railcraft (carts and some later tracks), IC2 cables, MFFS, Power Converters, TubeStuff and EE2 are from memory, so check their exact block sets.
- YogCraft: Forestry (saplings, leaves, fences, stairs and slabs), Extra Bees, Thermal Expansion, Steve's Carts 2, Equivalent Exchange 3, Xeno's Reliquary, Misc Peripherals, Modular Powersuits, Railcraft's added stone families, Twilight Forest decorative variants. Flan's Mod and Useful Foods are absent.
- MoonQuest: Atomic Science, Resonant Induction, ICBM, Universal Electricity, BiblioCraft, MrCrayfish Furniture, Mystcraft and Archimedes Ships are from memory. Tux Weapons and the Thaumcraft-like and Witchery-like content are absent.
- Yogscast Complete Pack: about 150 further mods are not catalogued.
