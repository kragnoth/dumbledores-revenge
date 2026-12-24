# Pixel and voxel art: what the decades teach, and what to change in our pictures

For the single pass over all graphics. Studied: `tools/draw_textures.py` and `art/textures/blocks/` in the working tree at commit 55a95a8, the creature sheet of `agent/animals`, the game previews and the storyboard items.
Pictures: `expert_pixel_before_after.png` beside this file. Code for every "after" picture: section 7.

**How to read it.** Section 1 separates **Read** (from a source) from **For us** (my judgement). L is CIE lightness (0-100), chroma is distance from grey in CIE Lab, dE is plain Lab distance. "Pair distance" is defined in section 4. Thresholds are mine, set so that our good pictures pass; they come from no source.

**The short version**
1. Our ramps, light direction and calm grass are sound. The weak point is **identity**: many things share one drawing and differ only by colour, and often by too little colour.
2. Shape first, lightness second, hue third. When two things can lie in neighbouring slots or neighbouring blocks, they need to differ in the first two.
3. Repeats show because each block face uses the same tile the same way round. A field of 2x2 blocks cures that without a single extra polygon.

---

## 1. What the decades teach

| Years | Read | For us |
|---|---|---|
| **1985-90, 8-bit consoles** | On the NES every 16x16 area of background picks one of four palettes of three colours, plus one shared backdrop colour [1]. | Five steps plus one accent is generous. If a tile needs more, its shapes are weak. Spend colours on *difference between things*, not on shading. |
| **Late 1980s, 16-colour PC** | Mark Ferrari called the fixed 16 colours "virtually useless" as they came, and mixed new ones by checkerboard dithering, which old monitors blurred into a third colour [2]. | Dithering answered a shortage we do not have, on a screen we do not have. Keep our rule: no dithering in the textures. The console look in `post.frag` may dither the finished picture. |
| **1990s, 16-bit consoles** | SNES background tiles choose one of 8 palettes with 15 usable colours each; the Mega Drive has 15 plus transparent per tile and 64 on screen [3]. | The per-material ramp comes from here. Recolouring one drawing is a fair trick for *variants of one thing* (four cow coats), a poor one for *different things* (wood and bronze). |
| **Craft rules, written down in the 2000s** | Clusters: fields of one colour are the real unit of pixel art, not single dots. Jaggies: uneven steps in a line. Banding: rows of colour that line up and expose the grid. Pillow shading: rings of shade that follow the outline and ignore the light [4]. | Our terrain has good clusters. Our seeds, bean pods and flower heads are mostly single dots. |
| **Same** | Hue shifting changes hue together with lightness along a ramp [4]. One working artist shifts by a steady amount, 20 degrees at most, puts the highest saturation near the middle and avoids high saturation with high brightness [5]. | Our 5-10 degrees is right for earth and stone. Metals and gems can take 15-25: brown-red shadow to yellow light says "bronze", which one hue cannot. The slimy blocks break the last rule. |
| **Same** | Anti-aliasing is often not needed; on very small sprites it reads as noise [6]. | Leave it out at 32x32. Straight steps are enough. |
| **1992-2000, first voxel games** | *Comanche* (1992) drew land from a height map and a colour map, with light and shadow already painted in [7]. *Shadow Warrior* and *Blood* used voxels for objects; Voxlap followed around 2000 [8]. | They painted light in because they could not compute it. We compute it, so a tile must not carry light across its whole face. `log_end`, `cactus_top` and `sandstone_top` do. |
| **2009-15, block games and voxel tools** | A survey names several voxel styles, each with its own rule: clean 90-degree steps read at many sizes; pixel-like flat colour is spoiled by hard shadows; the grid must be kept strictly [9]. | Hold one dot size. Creatures, held tools and blocks should all use about 1/32 block per dot. |
| **2014, *Shovel Knight*** | Kept close to the NES palette but added a few colours, dark purple and dark red among them, to bridge from black. Simplified sprites that were too detailed, so they read and animate better [10]. | The bridge colours are our coloured outlines. Give each metal its *own* near-black: blue for iron, red-brown for bronze. |
| **2018-19, the big block game's texture renewal** | Its artist's main tip was consistency: the same techniques and some rules throughout. The complaint he heard most was that things looked blurry [11, extract only]. A style guide for that game: no noise, no banding, no pillow shading, item light from the top left [12]. | We already agree. Consistency means the same *rules*, not the same *drawing*. |
| **32x practice** | A 32x pack's guide says "less is more" for detail, wants item outlines one pixel wide, and suggests tiling sand 2x2, then cutting and turning parts to break the repeat [13]. | The jump from 16 to 32 should buy clearer shape, not grain. `gravel` has spent it on grain. |
| **Hiding repeats** | Make one base tile that loops, then variants of it; empty space keeps noise down [14, extract only]. Wang tiles cover a plane without a fixed period from a small set of tiles [15, extract only]. | Real Wang tiles need matching edges for every pair. We need less: cut a 64x64 loop into four tiles by block position. Every edge fits because it is one drawing. |
| **Small motion** | Sub-pixel animation changes the colours of dots and leaves the outline still [16, extract only]. Palette cycling moves a background without new frames [17, extract only]. | Good for water glints, furnace glow, lava cracks and rune light: 4 steps over a fixed drawing, no new shapes, no cost in polygons. |

---

## 2. Critique, group by group

Numbers were measured on the PNG files.

### Ground
- **Good:** `grass_top` (L 41, spread 3) is the best tile we have: calm, directional, dark olive. `sand` is good. `grass_side` has a clear, characterful fringe.
- `dirt`: strong clods, but loud (spread 9.6) and the row pattern shows on every bank. In the game it is the most visible repeat after stone.
- `gravel`: 90 stones of 2-4 dots. It is the noisiest terrain tile (spread 15.5) and turns grey at a distance. Its stones are too small for our own 8-14 px rule.
- `snow`: L 98. There is no room above it for light, and the ripples disappear.
- `slimy_grass_top`, `slime_dirt`, `slimy_leaves`: chroma 57, 27 and 31 at L 61, 42 and 58. Plain grass is darker and duller (chroma 44, L 41), so the slimy place seems lit from inside.
- `farmland` and `farmland_wet`: read well, and differ clearly in lightness.

### Rock
- **Good:** `cobblestone`, `shale`, `limestone` and `claystone` differ by shape. Shale is the best rock.
- `stone`: right contrast, but its cells form a visible diagonal weave when tiled (see row 5 of the sheet).
- `basalt`, `meteor` and `cobblestone` use the same stones, `cells(15, 8, 1)`. Basalt is black cobble, and close to `bedrock` as well.
- `hot_meteor` and `lava` are both an orange net. One is solid, the other kills, so they must not be confused.
- `sandstone_top`: an empty tile with a light and dark rim. It draws a grid on every floor.
- `marble`: the stone facets fight the veins.

### Wood
- **Good:** `planks` with three uneven boards; `log_side`.
- `log_end`, `redwood_end`, `silverwood_end`, `greatwood_end`: the light and dark halves meet in a diagonal, so a flat cut looks like a low pyramid. All four show the same yellow wood, so a silver tree is yellow inside. Redwood and greatwood ends differ by only 4.6 dE at half size.
- `cactus_top`: the same diagonal fault.
- `wheel_wood` and `cog` are the plank drawing again, with another brown.

### Leaves and plants
- **Good:** the oak leaf stamp, with its dark lower edge.
- All six leaf tiles are one drawing. At a distance a pine, a redwood and a greatwood are the same tree in other greens; `redwood_leaves` and `greatwood_leaves` have the same mean lightness (31.5).
- `tall_grass` and `lily_pad` read well. `vines` are thin and dotted.
- `dandelion`, `rose` and `indigo` share the same head and leaves. About 10% of their dots stand alone. In grey, rose melts into its leaves.

### Ore
- `copper_ore`, `tin_ore` and `diamond_ore` put their pieces on the same seven spots (`SPOTS`). In grey, tin and diamond differ by 3.3 L on average.
- `tin_ore`: grey squares in grey stone. It is the hardest to see, and squares look like bolts.
- `coal_ore` is the best: dark, one shape, strong contrast. Keep it.
- `iron_ore`: small acorn shapes, weak contrast.

### Machines and fittings
- **Good:** `furnace_front` and `furnace_front_lit` (name themselves at any size), `chest_side`, `spring_plate`, `tnt_side`, `lantern`, `torch`, `door`.
- `crusher` is the plank drawing in grey with bolts. Nothing says "crush".
- `motor_hole`, `funnel`, `crafter` and `casing_hole` are all a dark hole in a frame. Only the frame colour differs, and three of the four are brass.
- `cog` as a texture is a plank. That is fine on a cog-shaped model, but not in a slot.
- `casing` is plain, which is right: it should be the quiet one.

### Tools
- One silhouette per kind for all five materials; the overlap is 100% for every pair.
- Pair distance: iron and stone hoe **5.6**, iron and stone shovel **6.9**, bronze and wooden shovel or axe **7.1**. So iron and stone are *closer still* than the known pair of bronze and wood.
- Every handle is the same bright wood, and so is the head of the wooden set.
- `item_chisel` is good: its shape is its own.

### Items
- **Good:** `item_apple`, `item_pumpkin`, `item_tomato`, `item_bread`, `item_diamond` and `item_cooked_meat`. Large clusters, own shapes.
- The four ingots are one parallelogram. Iron and bronze differ by 1.1 L, so in grey they are the same picture.
- `item_*_lump`: copper and crushed iron share a layout.
- `item_wheat_seeds` and `item_barley_seeds`: 27.5% lone dots, the most in the set.
- `item_bucket`, `item_coal` and `item_iron_boots`: 74% of the coal's dots are within 15 L of the slot colour.
- **Storyboard items:** the strongest silhouettes in the project (weapons, keys, treasures). But four stews share one bowl, and four fish share one body. Coins and banners are safe, because their signs differ in shape.

### Crops
- **Good:** `crop_cabbage_*`, `crop_pumpkin_0`. Ripe wheat is clearly ripe.
- `crop_beans_0`: green pods on green leaves, and 21% lone dots. A player cannot see that it is ripe.
- `crop_tomato_0` and `crop_grapes_0` rely on hue alone. In grey the fruit is gone.
- `wheat_crop_2`/`barley_crop_2` and `_3` are the same pictures. Acceptable for shoots.

### Creatures
- **Good:** the shaggy cow coat, the curled fleece, the shorn sheep. Dark horns on the light cow now read.
- Black sheep: dark face (about L 16) against dark fleece (about L 28). Same fault as the old horns.
- Black pig: the eye sits in a dark head, and only the white glint shows.
- The pig is the plainest hide: flat fields with a few dots beside animals full of texture.
- The orange band above the cow's snout is as bright as the snout. Two loud neighbours, and the face loses its centre.

### Sky
- **Good:** the banded sky with short passages is the most stylish thing in the game, and the sunset is excellent.
- At noon the horizon is so pale that pale things (snow, silverwood) will vanish into it. Darker snow helps.
- The square sun with its chipped halo fits. The moon needs more difference between its blots and its face.

### Interface
- **Good:** pentagon crosshair, pentagon frame of the chosen slot, block pictures.
- Slots are `#2B2622` (L 16). Our outlines lie at L 5-20, so **the outline, our strongest tool, is invisible in the bag**. The style guide already asks for parchment `#C9B58C`; the game does not follow it.
- The furnace fire gauge is a plain orange box.

---

## 3. Ranked improvements

Effort: S under 30 lines, M under 100 lines, L also touches Java. Numbers 1-8 are on the sheet, with code in section 7.

| # | Change | Effect | Effort |
|---|---|---|---|
| 1 | Tools: own ramp, outline, joint and head shape per tier | very high | M |
| 2 | Ingots: one silhouette per metal | high | S |
| 3 | Slimy land: calmer palette | high | S |
| 4 | Ores: own layout and shape | high | M |
| 5 | Stone and dirt: 64x64 field in four layers | very high in the open world | L |
| 6 | Leaves: one drawing per tree | high from afar | M |
| 7 | Cut ends: even light, own wood | medium | S |
| 8 | Crusher (then crafter, funnel, motor): show the action | medium | M |
| 9 | Slots: parchment | high, every minute of play | S, Java |
| 10 | Ripe crops: fruit that reads in grey | high for farming | S |
| 11 | Snow and gravel | medium | S |
| 12 | Creature contrast | medium | S |
| 13 | Hot meteor against lava, basalt against cobble | medium | S |
| 14 | Flowers and seeds: no lone dots | medium | S |
| 15 | `sandstone_top`, `cactus_top` | small | S |
| 16 | Colour animation over fixed shapes | medium, brings life | L |
| 17 | Storyboard bowls and fish | when they are built | S |

### 1. Tools
- **Function:** replace `tool(kind, ramp)` by `tool(kind, tier)`. In `build()` pass the tier name instead of a ramp.
- **Palettes, head S0-S4:**
  - wooden `#5A3E1C #96713A #B98F4F #CDA765 #DEBE82`
  - stone `#2F2C2A #5C5652 #827B76 #A19A94 #BDB6AF`
  - bronze `#34130A #7E3614 #B85C1E #E8963A #FFE092`
  - iron `#161B24 #465364 #8193A6 #BACAD8 #F6FBFF`
  - diamond `#0A3E4C #1F8798 #4FCBD6 #A4F0F0 #FFFFFF`
- **Handles:** wooden and stone `#4A2E14 #7A5226 #96683A #AE8250 #C49A66`; bronze and iron `#33200F #5C3A1C #7A5028 #966838 #B08048`; diamond `#22182C #44304E #5E4568 #7A5E84 #97799E`.
- **Joint:** wood and stone have a cord (`#4F4534 #B7A684 #E6DAB8`) of 5 px along the handle. Metals have a ferrule of 3 px in the head's own colours.
- **Shape:** wooden is short and blunt; stone has two or three bites of at least 2x2 dots; bronze is broad and curved, with a leaf-shaped sword; iron is long, narrow and straight; diamond is largest.
- **Result, smallest pair distance in dE / L:** pickaxe 21.6 / 11.8, axe 18.7 / 9.0, sword 28.9 / 11.5. Before: 8.3 / 7.0, 7.1 / 4.7 and 10.1 / 7.6. The closest pair is now always wood and stone, the two first tiers.
- **Still to draw:** shovel, hammer, hoe and chisel. Use the same ramps, joints and chips. Let the head width follow the axe: wooden and stone 1 px narrower, bronze rounded, iron straight, diamond 1 px wider.
- `Textures.filled()` takes the held shape from the picture, so the hand model should follow by itself. Not tested.

### 2. Ingots
- **Function:** `ingot(metal)`, with the helpers `poly`, `outline` and `bar`.
- Iron is one long bar with a stamp. Tin is two thin sticks. Copper is a round cake with a dip. Bronze is two short bars, stacked across each other.
- **Tin** gets a warmer white, so it stops being light iron: `#4A4F4C #8C948C #C3CABC #E6EBDA #FFFFF4`. Copper: `#4A1608 #9A3A1C #D2623A #F08E62 #FFC9A2`. Iron and bronze as for the tools.
- Smallest lightness distance is now 24.7; iron and bronze had 1.1.
- Use the iron ramp for `item_iron_plate` and the armour too, or they will look like another metal.

### 3. Slimy land
- **Only the table `R` changes:**
  - `slime_grass` `#17382C #27594A #34735F #478B75 #6BA892`
  - `slime_dirt` `#1B2A33 #2B414A #3C5861 #52717A #728F96`
  - `slime_leaf` `#132F38 #21505A #357079 #529099 #83B4B5`
  - `slime` `#1F5C55 #35877B #55AE9E #84CDBC #C4EEDF`
- Mean chroma: grass 57 to 26, leaves 31 to 18, block 35 to 28. The block stays the brightest thing there, so it draws the eye as a find.
- `slimy_grass_side` and `slimy_tuft` follow by themselves.

### 4. Ores
- **Function:** `ore(name)` with polygons on the torus instead of stamps. Drop `SPOTS`, `SQUARE`, `HEXAGON` and `KIDNEY`. Keep the old one, renamed, for coal and amber.
- Iron: five flat slabs with a rusty upper half. Copper: one forked vein that runs on into the next block. Tin: five needles, all slanting, `#343B40 #929D9E #E2EAE2 #FFFFFF`. Diamond: four upright crystals of 8x11 dots, few but large.
- Shadow under each piece: stone S0 instead of S1, so the piece sits in the rock.
- **Lightness distance between any two of the four:** 3.3-8.4 before, 12.7-14.4 after. Colour count 9, seams fine.
- Risk: the copper vein is directional and shows its repeat in large copper walls. If veins grow big, make a second layout.

### 5. Ground without a grid
- **Python:** `field(kind, seed)` draws the known stone and dirt rules on 64x64. Save the quarters as `stone_0` to `stone_3` (left to right, then top to bottom), and the same for dirt. Seeds: stone 14, dirt 6.
- **Java:** `Mesher.face` gives every face the same corners. Add to the layer number, for blocks with a field:
  `col = (rx*x + ry*y + rz*z) & 1; row = -(ux*x + uy*y + uz*z) & 1; layer += col + 2*row`.
  `r` and `u` are already computed there. No new polygons, no shader change; 3 more layers per material.
- The four layers must be registered next to each other in `Textures`.
- `grass_side` contains the dirt, so it needs the same four versions, or the bank will not join the dirt below. The ores contain the stone: they may keep one version, at the price of broken joint lines at their edges.
- **Next in line:** `cobblestone`, `leaves`, `sand`, then `grass_top`.
- **Measured:** after 32 px a row of stone or dirt no longer resembles itself (correlation at most 0.13 across or down; it was 1.0). Quarters differ by at most 0.8 L.
- `check()` compares left and right edge *inside* one tile, which is wrong for a quarter. Check the joined 64x64 picture instead.

### 6. Leaves
- **Functions:** `pine()`, `redwood()`, `silver()`, `great()`, all finished by `deep()`, which fills most gaps with S0 and leaves exactly 20% open. Oak keeps `leaves()`.
- Pine: hanging needles in tiers. Redwood: flat feathers. Silverwood: round coins with one crease. Greatwood: six very large ribbed leaves.
- Palettes unchanged. Pine drops from L 24 to 19 and redwood from 32 to 26, because of the filled gaps. If pines look black in the game, use S1 instead of S0 in `deep()` for pine.
- Remove the names from `build()` that call `leaves()` with another ramp. `slimy_leaves` may keep the oak stamp or take the coins.

### 7. Cut ends
- **Function:** `log_end(bark)`. No lightness that depends on `x + y`. Rings alternate S2 and S3, with a 1 px S1 line every 3.4 px. S4 only on the upper-left inner edge, S1 on the lower-right.
- **Wood:** oak as now; redwood `#5A2618 #8E442B #B4643E #C97E52 #DE9C6E`; silver `#77766C #A3A194 #C9C7B8 #DDDBCE #F1EFE6`; great `#3A2616 #64452A #87633E #A27E52 #BE9A6C`.
- Planks of these woods, when they come, must use the same four ramps.

### 8. Machines
- **Rule:** the picture shows the *action*. `crusher()` is a steel frame, a black mouth and two rollers whose teeth mesh, with a brass bar above and below.
- **Next, in the same way:**
  - `crafter`: a 3x3 grid of dents, with one hammer-shaped mark in the middle.
  - `funnel`: slanting walls, meaning three nested squares, each darker, ending in a 6 px hole.
  - `motor`: six copper coil turns between two plates. Coil `#CC6A34`, plates steel.
  - `casing_hole` stays as it is: a hole for a shaft.
- Turning the rollers: shift the rows of teeth by 1 px per step; the pattern repeats after 4 steps.

### 9. Slots
- `Screen.slot`: normal fill `0xFFC9B58C`, under the mouse `0xFFE0CFA8`, frame `0xFF7A5224`. The number needs a dark shadow or dark ink.
- Share of dots within 12 L of the slot, for the new tools: 32% on today's dark slot, 18% on parchment. A middle tone is no way out: on `#6E6353` it is 27%, and 37% for our present items.
- **Honest limit:** wheat, seeds, tin, cabbage and the wooden and iron axes have light bodies, and lose some contrast on parchment (over 35% of their dots are near it). Their dark outline must carry them. Look at both before deciding.
- If the dark bag is kept, draw a 1 px line in `#6B5A45` round each picture at run time.

### 10. Ripe crops
- **`climber()`:** before each fruit, stamp its shape 1 px larger in the leaf's S0. Every fruit then has a dark bed and reads in grey.
- Beans: make the pods 3 px wide and 9 long, in `#5A6A1E #A8B03A #D8D860 #F2F0A0`, lighter and yellower than the leaves. Remove the switch between two tones on every second row (`3 if t % 2 else 4`): it makes the lone dots.
- Tomato: radius 3 to 3.5, with a highlight of 2x2. Grapes: darken S0 to `#140C34`.
- When ripe, fruit should cover 15-25% of the plant.

### 11. Snow and gravel
- `snow` ramp: `#8FA9CC #BFD0E4 #DCE6F0 #EAF0F6 #FAFCFF`. The field moves from L 98 to about 95, and ripples get room.
- `gravel()`: `cells(90, 77, 1)` to `cells(34, 77, 2)`, light limits `-.6 / .9` to `-1.5 / 1.8`, and draw every border as S0, not only the lower right. Pebbles become 4-7 px. Not drawn, so look before use.

### 12. Creatures
- **Rule:** horns, face, hooves and beak differ from the coat behind them by at least 25 L. Pick the part colour from the coat: coat below L 45 takes horn `#D9C79A` (L 81), coat above L 45 takes `#2B211B`.
- Black sheep: face `#9A8676`, ears `#7A675A`.
- Black pig: a ring of 1 px in `#8A7874` round the eye.
- Cow: the band above the snout from orange to the coat's S3.
- Pig hide: add 5-6 short bristle strokes (S1, 3-5 px, leaning back) along the upper edge of the side.

### 13. Confusable rocks
- `hot_meteor`: keep the crust black and let only a third of the cracks glow (`i % 3 == 0`, from S2). Lava stays an unbroken bright net. Solid means mostly dark; deadly means mostly bright.
- `basalt`: upright six-sided columns. Use `cells(9, seed, 2, .35)`, so cells are about three times as tall as wide, with S4 on the left edge.

### 14. Flowers and seeds
- `flower()`: three different heads. Dandelion: a round 7 px disc with a flat S1 centre. Rose: a 6 px bud with one S0 curl. Indigo: a spike of three stacked bells. S0 at the edge only.
- `seeds()`: 5 grains instead of 9, each 5x7 dots with three tones.

### 15. Quiet tops
- `sandstone_top`: remove the rim (four assignments to edges). Draw two broad S3 patches and three S1 ticks of 4 px.
- `cactus_top`: S2 all over, with S3 only inside the ring.

### 16. Colour animation
- Water glints, lava cracks, furnace mouth, rune: keep the shape, rotate S2-S3-S4 over 4 steps. Step length 6-10 ticks for water, 4 for fire.
- Cheapest way: extra layers, chosen by time in the shader for marked faces.
- Never animate an outline. If it moves, it is a new drawing, not an animation.

### 17. Storyboard items
- Stews: the content breaks the rim. Greens with leaves, ember with one whole pepper, hearty with a bone, soup with a spoon.
- Fish: trout long, cod heavy in front, reef fish tall, blindfish thin with feelers.

**Order of work:** 3, 2, 7 and 15 first, all small and in one Python file; then 1, 4, 6 and 8; then 5 and 9 together with the Java side; then the rest.

---

## 4. Additions to the style guide

**S** = a script can check it. The functions are in section 7. "Pair distance" = mean Lab distance over all dots that either picture fills; a dot filled in only one of them counts 60 (50 for lightness only).

1. **S** Items of the same kind have a pair distance of at least 18 dE *and* 8.5 L. *(Today 5.6; after 1 and 2: 18.7 and 9.0.)*
2. **S** Ores in the same rock differ by at least 12 L on average, dot by dot.
3. **S** Two different things never share the same filled shape. Variants of one thing may (coats, tints).
4. **S** Mean chroma of natural ground, rock and leaves is at most 45. Allowed above it: lava, hot meteor, cactus.
5. **S** At most 5% of dots have none of their colour among the eight dots around them. *(The median is 0.5%; 22 pictures break it today, plus the thin grass overlay: seeds, sheaves, flowers, ripe climbers, corn, `dead_bush`, `hot_meteor`.)*
6. **S** Ground tiles: L between 12 and 95, spread at most 10 (cobble 14).
7. **S** Common ground is a 64x64 field: correlation with itself after 32 px at most 0.2, quarters within 2 L.
8. **S** Ramp steps are at least 4 L apart. *(Too close today: `sand`, `snow`, `obsidian`, `dandelion`, `air`.)* Hue moves 0-10 degrees on earth and rock, 15-25 on metal and gems.
9. **S** Tool and ingot outlines have L 25 or less and carry the metal's own hue. Wood and tin may go up to L 35.
10. **S** Parts of a creature that carry meaning (horn, face, eye, beak) differ from what lies behind them by 25 L.
11. **S** Ripe fruit differs from its leaves by 15 L, or has a 1 px S0 bed.
12. **S** On ground, rock and cut ends the upper-left half is at most 3 L lighter than the lower-right half, not counting a rim of 4 px. Light belongs to motifs, not to the face. *(Wood ends 6.7 and `cactus_top` 8.7 today; the new ends 0.8.)*
13. **S** Mean over the dots within 12 L of the slot colour: at most 25% over all items.
14. A machine's front shows its action. A dark hole in a frame is only for shafts.
15. No plank drawing in anything that is not made of boards.
16. No anti-aliasing and no dithering in textures. Chips are at least 2x2 dots.
17. Animate colours inside a fixed outline.
18. Every new picture is looked at in four ways: enlarged, 4x4 in the game, in grey, and beside its three nearest relatives.

---

## 5. The sheet

`expert_pixel_before_after.png`: rows 1-8 match numbers 1-8 above. Left is the picture in the game now, right is mine. Large pictures are enlarged 2 or 3 times; the small ones are one dot to one pixel, in colour and in grey. Row 1 also shows the pickaxes in today's slot and on parchment.

Not shown in the engine: I ran nothing and changed no project file. Light, fog and biome tint may ask for small changes. Tools shovel, hammer, hoe and chisel, and numbers 9-17, are described but not drawn.

My own doubts about the "after" pictures:
- The stone axe is a little ragged.
- Silverwood coins could be read as stones when enlarged.
- Redwood ends are slightly too orange beside brick-coloured blocks.

---

## 6. Sources

Opened and read, or read in summary through a page reader:
1. NESdev, attribute tables: http://www.nesdev.org/wiki/PPU_attribute_tables
2. Interview with Mark Ferrari: https://www.cgmagonline.com/articles/an-interview-with-pixel-artist-extraordinaire-mark-ferrari
4. "The Pixel Art Tutorial", Pixel Joint: https://pixeljoint.com/forum/forum_posts.asp?TID=11299
5. SLYNYRD, Pixelblog 1, Color Palettes: https://www.slynyrd.com/blog/2018/1/10/pixelblog-1-color-palettes
6. Pixel Parmesan, anti-aliasing: https://pixelparmesan.com/anti-aliasing-fundamentals-for-pixel-artists
9. Zach Soares, Voxelart Styles in Video Games: https://gamedeveloper.com/art/voxelart-styles-in-video-games
10. Yacht Club Games, Breaking the NES: https://www.yachtclubgames.com/blog/breaking-the-nes/
12. Blockbench, style guide: https://www.blockbench.net/wiki/guides/minecraft-style-guide/
13. Classic Faithful 32x guidelines: https://docs.faithfulpack.net/pages/textures/cf32-texturing-guidelines

Seen only as extracts in search results, so weaker:

3. SNES https://martink-rsa.github.io/bitmapped/presets/snes and Mega Drive https://segaretro.org/palette
7. Voxel Space: https://github.com/s-macke/VoxelSpace and https://en.wikipedia.org/wiki/Voxel_Space
8. Voxlap and Build: https://en.wikipedia.org/wiki/Ken_Silverman (sources differ on 1999 or 2000)
11. Interview with Jasper Boerstra: https://minecraft.net/en-us/article/try-new-minecraft-textures (the page did not answer)
14. SLYNYRD, Top Down Tiles: https://www.slynyrd.com/blog/2019/8/27/pixelblog-20-top-down-tiles and https://www.slynyrd.com/blog/2023/3/26/pixelblog-43-top-down-tiles-part-2
15. Cohen, Shade, Hiller, Deussen, Wang Tiles (2003): https://graphics.uni-konstanz.de/publikationen/Cohen2003WangTilesImage/index.html
16. Sub-pixel animation: https://someanimatorwannabe.substack.com/p/animator-techniques-sub-pixel-animation
17. Ferrari, 8 Bit & 8 Bitish Graphics, GDC 2016: https://gdcvault.com/play/1023586/8-Bit-8-Bitish-Graphics

No picture, palette or texture was taken from any of them. **Not found:** reliable developer statements on contrast in *Celeste* or *Hyper Light Drifter*, on palettes in *Teardown*, and on *Crossy Road* beyond the survey [9]. I therefore claim nothing about them.

---

## 7. Code

`T` is `tools/draw_textures.py`. When moved into that file, drop the `T.` and the import lines. `ore`, `ingot`, `tool`, `log_end` and `crusher` replace functions of the same name.

### Drawings
```python
"""Before and after examples. Own drawings, made from shapes and palettes. Run: python3 -B draw.py"""
import sys, math
sys.dont_write_bytecode = True
sys.path.insert(0, "tools")   # run from the project folder
import numpy as np
from PIL import Image, ImageDraw
import draw_textures as T
N = 32
rgb = T.rgb
P = lambda s: np.array([rgb(c) for c in s.split()], np.uint8)

# ---------- 1 tools ----------
TIER = {  # ramp of the head, ramp of the handle
 "wooden":  ("#5A3E1C #96713A #B98F4F #CDA765 #DEBE82", "#4A2E14 #7A5226 #96683A #AE8250 #C49A66"),
 "stone":   ("#2F2C2A #5C5652 #827B76 #A19A94 #BDB6AF", "#4A2E14 #7A5226 #96683A #AE8250 #C49A66"),
 "bronze":  ("#34130A #7E3614 #B85C1E #E8963A #FFE092", "#33200F #5C3A1C #7A5028 #966838 #B08048"),
 "iron":    ("#161B24 #465364 #8193A6 #BACAD8 #F6FBFF", "#33200F #5C3A1C #7A5028 #966838 #B08048"),
 "diamond": ("#0A3E4C #1F8798 #4FCBD6 #A4F0F0 #FFFFFF", "#22182C #44304E #5E4568 #7A5E84 #97799E")}
CORD = P("#4F4534 #B7A684 #E6DAB8")
def tool(kind, tier):
    yy, xx = np.mgrid[:N, :N]; s = ((xx-15.5) - (yy-15.5))/2**.5; t = ((xx-15.5) + (yy-15.5))/2**.5; a = abs(t)
    img = np.zeros((N, N, 4), np.uint8); head, hand = P(TIER[tier][0]), P(TIER[tier][1])
    soft = tier in ("wooden", "stone")
    if kind == "pickaxe":
        reach, thick, bend = {"wooden": (11.5, 2.6, 19), "stone": (12, 3.3, 18), "bronze": (12.5, 3.3, 12), "iron": (14, 3.2, 17), "diamond": (14, 3.6, 15)}[tier]
        m = (abs(s - (11 - t*t/bend)) < thick - a*(.05 if tier == "wooden" else .13)) & (a < reach); top, joint, mid = 11, 6, 0
    elif kind == "axe":
        w = {"wooden": .22, "stone": .3, "bronze": .55, "iron": .42, "diamond": .6}[tier]; r = {"wooden": 9, "stone": 9.5, "bronze": 11, "iron": 11, "diamond": 12}[tier]
        m = (t > -r) & (t < (3 if soft else 4.5)) & (abs(s-8) < np.where(t < 0, 2.8 + a*w, 3 - .35*np.maximum(t, 0))); top, joint, mid = 13, 3, -4
        if tier in ("bronze", "diamond"): m &= (s-8)**2 + (t+1)**2 < (r+1)**2 - 4
    elif kind == "sword":
        w, tip = {"wooden": (3.4, 17), "stone": (3.4, 18), "bronze": (3.3, 20), "iron": (2.7, 21), "diamond": (3, 21)}[tier]
        blade = (s > -6) & (s < tip) & (a < np.minimum(w + (tier == "bronze")*.7*np.sin((s+2)*.28), (tip + .5 - s)*(.55 if tier == "bronze" else 1.3 if soft else .9)))
        guard = (s > -8.5) & (s < -5.5) & (a < (4.2 if soft else 6.5)); m = blade | guard; top, joint, mid = -6, -9.5, 0
    if tier == "stone":   # three bites out of the rim, each at least 2x2, never single dots
        for cs, ct in {"pickaxe": ((14.8, -4), (13.4, 5)), "axe": ((13.5, -9), (6, -10), (2.5, -5)), "sword": ((12, -3.6), (4, 3.6), (0, -3.6))}[kind]: m &= abs(s - cs) + abs(t - ct) > 1.9
    h = (a < 1.7) & (s > -18) & (s < top)
    def part(m, r, mid):
        e = m & ~(np.roll(m, 1, 0) & np.roll(m, -1, 0) & np.roll(m, 1, 1) & np.roll(m, -1, 1))
        for q, v in ((m, 2), (m & (t < mid), 3), (m & (t > mid + 1.6), 1), (e, 0), (m & ~e & np.roll(e, 1, 0) & (t < mid), 4)): img[q, :3] = r[v]
        img[m, 3] = 255
        return e
    part(h, hand, -.4); e = part(m, head, mid)
    if kind == "sword" and tier not in ("wooden", "stone"): img[blade & ~e & (a < .8) & (s < tip - 5) & (s > -3), :3] = head[1]
    if tier == "iron": img[m & ~e & (abs(((s + t*.4) % 9) - 4.5) < .8) & (t < mid), :3] = head[4]
    j = (a < 2.6) & (abs(s - joint) < (2.6 if soft else 1.7)) & (h | m | (a < 2.6))
    if soft:  # cord: light and dark turns
        img[j, :3] = CORD[np.where((np.floor(s*1.42) % 2 == 0), 2, 1)][j]; img[j & (t > 1.4), :3] = CORD[0]; img[j, 3] = 255
    else:     # a metal ferrule
        img[j, :3] = head[np.where(t < -.8, 4, np.where(t < 1, 2, 0))][j]; img[j, 3] = 255
    return img

# ---------- 2 ingots ----------
METAL = {"iron": "#161B24 #465364 #8193A6 #BACAD8 #F6FBFF", "tin": "#4A4F4C #8C948C #C3CABC #E6EBDA #FFFFF4",
         "copper": "#4A1608 #9A3A1C #D2623A #F08E62 #FFC9A2", "bronze": "#34130A #7E3614 #B85C1E #E8963A #FFE092"}
def poly(img, pts, c): 
    m = Image.new("1", (N, N)); ImageDraw.Draw(m).polygon(pts, fill=1); m = np.array(m); img[m, :3] = c; img[m, 3] = 255; return m
def outline(img, c):
    m = img[..., 3] > 0; g = np.zeros_like(m)
    for ax, d in ((0, 1), (0, -1), (1, 1), (1, -1)): g |= np.roll(m, d, ax)
    g &= ~m; img[g, :3] = c; img[g, 3] = 255; return img
def bar(img, r, x, y, l, w, h):
    """A cast bar: bright top, middle front, dark end. (x, y) is the left corner of the top."""
    poly(img, [(x, y), (x+w, y-w//2), (x+w+l, y-w//2+l//4), (x+l, y+l//4)], r[3])
    poly(img, [(x, y+1), (x+l, y+l//4+1), (x+l-1, y+l//4+h), (x+1, y+h)], r[2])
    poly(img, [(x+l+1, y+l//4), (x+l+w, y-w//2+l//4+1), (x+l+w, y-w//2+l//4+h-1), (x+l+1, y+l//4+h)], r[1])
    for k in range(l+1): img[y + round(k*(l//4)/l), x+k, :3] = r[4]
def ingot(metal):
    img = np.zeros((N, N, 4), np.uint8); r = P(METAL[metal])
    if metal == "iron":            # one long heavy bar with a stamp
        bar(img, r, 2, 13, 17, 10, 9); poly(img, [(11, 12), (15, 10), (18, 11), (14, 13)], r[2])
    elif metal == "tin":           # two thin sticks
        for x, y in ((3, 19), (5, 8)):
            one = np.zeros_like(img); bar(one, r, x, y, 17, 6, 5); outline(one, r[0]); m = one[..., 3] > 0; img[m] = one[m]
        return img
    elif metal == "copper":        # a round cake, as copper was cast in a pit
        yy, xx = np.mgrid[:N, :N]; low = ((xx-15.5)/13)**2 + ((yy-18)/8.5)**2 < 1; up = ((xx-15.5)/13)**2 + ((yy-14)/7.5)**2 < 1; dip = ((xx-15.5)/7)**2 + ((yy-13.5)/3.4)**2 < 1
        img[low | up, 3] = 255; img[low, :3] = r[1]; img[low & (xx < 18), :3] = r[2]; img[up, :3] = r[3]; img[up & (xx + 2*yy > 47), :3] = r[2]; img[dip, :3] = r[2]; img[dip & (yy < 13), :3] = r[1]
        img[up & ~np.roll(up, 1, 0) & (xx > 6) & (xx < 17), :3] = r[4]; img[up & ~np.roll(up, 2, 0) & (xx > 6) & (xx < 12), :3] = r[4]
    else:                          # two short bars crossed: bronze is made of two metals
        bar(img, r, 6, 19, 12, 8, 6); outline(img, r[0]); top = np.zeros_like(img); bar(top, r, 5, 9, 14, 6, 6); top = top[:, ::-1]
        f = np.arange(5)[:, None]; outline(top, r[0]); m = top[..., 3] > 0; img[m] = top[m]
        return img
    return outline(img, r[0])

# ---------- 3 slimy land ----------
SLIME = {"slime_grass": "#17382C #27594A #34735F #478B75 #6BA892", "slime_dirt": "#1B2A33 #2B414A #3C5861 #52717A #728F96",
         "slime_leaf": "#132F38 #21505A #357079 #529099 #83B4B5", "slime": "#1F5C55 #35877B #55AE9E #84CDBC #C4EEDF"}
def slimy():
    old = {k: T.R[k] for k in SLIME}
    def four():
        d = T.dirt(); side, over = T.grass_side(d); s = T.ramped(d, "slime_dirt").copy(); m = over[..., 3] > 0; c = over[..., :3].copy()
        for a, b in zip(T.R["grass"], T.R["slime_grass"]): c[(over[..., :3] == a).all(-1)] = b
        s[m] = c[m]; return [T.ramped(T.grass_top(), "slime_grass"), s, T.leaves("slime_leaf"), T.ramped(T.slime_block(), "slime")]
    before = four()
    for k, v in SLIME.items(): T.R[k] = [rgb(c) for c in v.split()]
    after = four(); T.R.update(old); return before, after

# ---------- 4 ores ----------
ORE = {"copper": ("#4A1608 #A8441E #E0703C #FFB88A", [[(-2,6),(4,3),(11,5),(16,10),(22,10),(28,6),(34,7),(34,12),(28,12),(23,16),(18,16),(18,22),(14,28),(9,27),(12,20),(12,14),(8,10),(-2,11)], [(23,21),(28,20),(29,25),(25,27)], [(2,20),(6,20),(6,24),(3,24)]]),
       "tin": ("#343B40 #929D9E #E2EAE2 #FFFFFF", [[(4,14),(12,3),(15,4),(7,16)], [(13,15),(16,12),(24,18),(22,21)], [(21,10),(29,2),(31,4),(24,12)], [(3,23),(5,20),(14,26),(12,29)], [(22,31),(28,22),(31,23),(25,33)]]),
       "diamond": ("#0A3E4C #2A9FB0 #7DE6EA #FFFFFF", [[(4,9),(8,3),(12,9),(12,14),(8,18),(4,14)], [(19,20),(23,14),(27,20),(27,25),(23,29),(19,25)], [(21,5),(24,2),(27,5),(27,8),(24,11),(21,8)], [(7,25),(10,22),(13,25),(13,27),(10,30),(7,27)]]),
       "iron": ("#3E1F14 #8E4A2C #D8AC86 #F6DEC0", [[(3,5),(12,3),(15,6),(13,10),(4,11)], [(18,12),(27,11),(30,14),(28,18),(19,19)], [(4,20),(14,20),(16,24),(13,27),(5,27)], [(22,26),(29,25),(30,29),(24,31)], [(22,2),(27,2),(27,5),(23,6)]])}
def ore(name):
    img = T.paint(T.stone(), T.R["stone"]).copy(); r = P(ORE[name][0]); big = lambda pts: [(x+N, y+N) for x, y in pts]
    fold = lambda m: m.reshape(3, N, 3, N).any((0, 2))
    def mask(pts): m = Image.new("1", (3*N, 3*N)); ImageDraw.Draw(m).polygon(big(pts), fill=1); return fold(np.array(m))
    yy, xx = np.mgrid[:N, :N]
    for pts in ORE[name][1]:
        m = mask(pts); inner = m & np.roll(m, 1, 0) & np.roll(m, -1, 0) & np.roll(m, 1, 1) & np.roll(m, -1, 1)
        sh = np.roll(m, (1, 1), (0, 1)) & ~m; img[sh] = T.R["stone"][0]; cx, cy = np.mean(pts, 0); lean = T.wrapd(xx - cx) + T.wrapd(yy - cy)
        img[m] = r[0]
        if name == "iron": img[inner] = r[2]; img[inner & (T.wrapd(yy - cy) < -.5)] = r[1]; img[inner & ~np.roll(inner, 1, 1) & (T.wrapd(yy - cy) >= 0)] = r[3]
        elif name == "diamond": q = T.wrapd(xx - cx); img[inner] = r[1]; img[inner & (q < 1)] = r[2]; img[inner & (q < -1.5)] = r[1]; img[inner & (T.wrapd(yy - cy) + abs(q) < -3)] = r[3]
        elif name == "copper": lit = inner & ~np.roll(inner, 1, 0); img[inner] = r[2]; img[inner & ~np.roll(inner, -1, 0)] = r[1]; img[lit & ((xx + yy//2) % 9 < 5)] = r[3]
        else: img[inner] = r[2]; img[inner & (~np.roll(inner, -1, 1))] = r[1]; img[inner & ~np.roll(inner, 1, 1) & (lean < 0)] = r[3]
    return img

# ---------- 5 one large field, cut in four ----------
def field(kind, seed):
    """The same rules as stone() and dirt(), worked out on 64x64. Layer = base + (x & 1) + 2 * (y & 1)."""
    M = 64; n, sx = {"stone": (26, 1.35), "dirt": (32, 1.)}[kind]; rng = np.random.default_rng(seed); p = rng.random((n, 2))*M; yy, xx = np.mgrid[:M, :M] + .5; w = lambda d: (d + M/2) % M - M/2
    for k in range(5):
        dx = w(xx[..., None] - p[:, 0]); dy = w(yy[..., None] - p[:, 1])*sx; i = np.hypot(dx, dy).argmin(-1)
        if k < 4:
            for c in range(n):
                m = i == c
                if m.any(): p[c] = (p[c] + .8*np.array([dx[..., c][m].mean(), dy[..., c][m].mean()/sx])) % M
    dx = np.take_along_axis(dx, i[..., None], -1)[..., 0]; dy = np.take_along_axis(dy, i[..., None], -1)[..., 0]
    b = T.borders(i); j = T.junctions(i); a = np.full((M, M), 2)
    if kind == "stone":
        lean = dx + dy*1.3; a[lean < -5] = 3; keep = (xx*3 + yy*2).astype(int) % 23 > 3; a[b & keep] = 1; a[np.roll(b, (1, 1), (0, 1)) & ~b & (lean < -7) & (i % 2 == 0)] = 4; a[j & (i % 2 == 1)] = 0
    else:
        lean = dx + dy*1.2; a[lean < -3.5] = 3; a[lean > 4] = 1; a[np.roll(b, (1, 1), (0, 1)) & ~b & (lean < -5) & (i % 2 == 0)] = 4; a[b] = 0; a[np.roll(j, 1, 1)] = 0
    return T.paint(a, T.R[kind])

# ---------- 6 leaves by kind of tree ----------
def leaf_canvas(): return np.full((N, N), -1)
def put(a, x, y, v): a[round(y) % N, round(x) % N] = v
def deep(a, seed, share=.2):
    """Fills most gaps with the darkest step, as leaves further in; a few whole gaps stay open."""
    i, dx, dy, gap = T.cells(12, seed, 1); d = np.hypot(dx, dy); d[(a >= 0)] = 99; d[i % 3 == 2] += 30
    k = np.sort(d.ravel())[int(N*N*share)]; a[(a < 0) & (d > k)] = 0; return a
def pine():
    a = leaf_canvas()   # tiers of needles that hang from short twigs
    for k, (x0, y0) in enumerate(((4, 1), (20, 3), (12, 9), (28, 11), (4, 17), (20, 19), (12, 25), (28, 27))):
        for q in range(-7, 8):
            top = y0 + abs(q)*.45; ln = 7 - abs(q)*.35 - (q % 4 > 1)*2
            for t in range(round(ln)): put(a, x0 + q, top + t, 3 if q % 4 < 2 and t < 3 else 2 if q % 4 < 2 else 1)
            put(a, x0 + q, top, 4 if q < 0 and q % 4 < 2 else 2)
    return deep(a, 4, 0.2)
def redwood():
    a = leaf_canvas()   # flat feathers: a rib with leaflets on both sides
    for k, (x0, y0) in enumerate(((2, 2), (18, 0), (10, 11), (26, 10), (2, 20), (18, 18), (10, 28), (26, 27))):
        d = 1 if k % 2 else -1
        for t in range(-6, 7):
            cx, cy = x0 + d*t, y0 + t*.55
            for q in range(1, 5 - abs(t)//3):
                put(a, cx - d*q*.3, cy - q, (3 if q < 3 else 4) if t % 3 else 1); put(a, cx - d*q*.3, cy + q, (2 if q < 3 else 1) if t % 3 else 0)
            put(a, cx, cy, 1)
    return deep(a, 9, 0.2)
def silver():
    a = leaf_canvas()   # round coins
    yy, xx = np.mgrid[:N, :N]
    for k, (x0, y0, r) in enumerate(((4, 3, 4.2), (13, 1, 3.4), (22, 4, 4.4), (30, 9, 3.4), (9, 10, 4.2), (17, 12, 3.4), (25, 14, 4.2), (2, 16, 3.6), (11, 19, 4.4), (20, 21, 4), (29, 22, 4.2), (5, 25, 3.8), (14, 28, 3.6), (24, 29, 3.6))):
        dx, dy = T.wrapd(xx-x0), T.wrapd(yy-y0); d = np.hypot(dx, dy); m = d < r
        a[m] = np.where(d > r-1.1, np.where(dx+dy > 1, 0, 3), np.where(dx < 0, 3, 2))[m]; a[m & (abs(dx - dy*.35) < .6) & (dy > -r*.4)] = 1; a[m & (abs(dx) < .8) & (dy > r - 1.6)] = 0
    return deep(a, 6, 0.2)
def great():
    a = leaf_canvas(); yy, xx = np.mgrid[:N, :N]   # few, very large leaves with ribs
    for k, (x0, y0, th) in enumerate(((7, 6, 1.1), (23, 4, 2.0), (15, 15, 1.4), (31, 17, 1.8), (6, 25, 1.9), (22, 27, 1.2))):
        dx, dy = T.wrapd(xx-x0), T.wrapd(yy-y0); t = dx*math.cos(th) + dy*math.sin(th); s = -dx*math.sin(th) + dy*math.cos(th); w = 5.2*np.sqrt(np.clip(1 - (t/8.6)**2, 0, 1)); m = (abs(s) < w) & (abs(t) < 8.6)
        v = np.where(s > 0, 3, 2); v[(abs(s) < .6)] = 1; v[((t - abs(s)*.8) % 4 < .9) & (abs(s) >= .6)] = 1; v[(s > 0) & (s > w - 1.3)] = 4; v[(s < 0) & (s < -w + 1.3)] = 0; a[m] = v[m]
    return deep(a, 3, 0.2)
def rgba(a, ramp): return np.dstack([T.paint(np.maximum(a, 0), T.R[ramp] if ramp in T.R else [rgb(c) for c in ramp.split()]), np.where(a < 0, 0, 255).astype(np.uint8)])

# ---------- 7 cut ends ----------
ENDS = {"bark": T.R["wood"], "redwood": P("#5A2618 #8E442B #B4643E #C97E52 #DE9C6E"), "silver": P("#77766C #A3A194 #C9C7B8 #DDDBCE #F1EFE6"), "great": P("#3A2616 #64452A #87633E #A27E52 #BE9A6C")}
def log_end(bark):
    b, w = T.R[bark], ENDS[bark]; img = T.log_end(bark).copy(); s = 2*math.pi/5
    for y in range(3, 29):
        for x in range(3, 29):
            X, Y = x - 14.5, y - 16.5; g = math.atan2(Y, X) + math.pi/2; r = math.hypot(X, Y)*(.55 + .45*math.cos((g + s/2) % s - s/2)/math.cos(math.pi/5)); n = int(r//3.4)
            c = 1 if r < 1.8 or r % 3.4 < 1 and n else 3 if n % 2 else 2
            if min(x, y) == 3 and (x + y) < 26: c = 4
            if max(x, y) == 28: c = 1
            img[y, x] = w[c]
    for x, y, dx, dy, k in ((27, 8, -1, .4, 9), (9, 28, .35, -1, 6)):
        for t in range(k): img[round(y), round(x)] = w[0]; x += dx; y += dy
    return img

# ---------- 8 crusher ----------
def crusher():
    s = P("#23272B #4A5157 #757E84 #A0A9AC #D2D9D9"); img = np.zeros((N, N, 3), np.uint8); img[:] = s[2]; br = T.R["brass"]
    for k in range(3): img[k, k:N-k] = img[k:N-k, k] = s[(4, 3, 0)[k]]; img[N-1-k, k:N-k] = img[k:N-k, N-1-k] = s[(0, 1, 0)[k]]
    img[5:27, 5:27] = rgb("#14110F")
    yy, xx = np.mgrid[:N, :N]
    for x0, sh in ((9.5, 0), (21.5, 2)):      # two rollers whose teeth mesh in the middle
        for y in range(5, 27):
            tooth = (y + sh) % 4 < 2; w = 5 if tooth else 3
            for x in range(N):
                d = x - x0
                if abs(d) <= w and 5 <= x < 27: img[y, x] = s[4] if d < -w + 2 else s[3] if d < -.5 else s[2] if d < w - 1.5 else s[1]
            if not tooth and (y + sh) % 4 == 3:
                for x in range(N):
                    if abs(x - x0) <= 3 and 5 <= x < 27: img[y, x] = s[0]
    img[5, 5:27] = s[0]
    for y in (3, 28): img[y, 12:20] = br[3 if y == 3 else 1]
    return img
```

### Checks
```python
import numpy as np

def lab(rgb):
    c = np.asarray(rgb, float)/255; c = np.where(c > .04045, ((c + .055)/1.055)**2.4, c/12.92)
    x = c @ np.array([[.4124, .3576, .1805], [.2126, .7152, .0722], [.0193, .1192, .9505]]).T / np.array([.9505, 1, 1.089])
    f = np.where(x > .008856, np.cbrt(x), 7.787*x + 16/116)
    return np.stack([116*f[..., 1] - 16, 500*(f[..., 0] - f[..., 1]), 200*(f[..., 1] - f[..., 2])], -1)

def pair(a, b):
    """Rule 1: distance in colour and in lightness between two RGBA pictures."""
    p, q = a[..., 3] > 0, b[..., 3] > 0; both, any_ = p & q, p | q; d = lab(a[..., :3]) - lab(b[..., :3])
    return np.where(both, np.sqrt((d**2).sum(-1)), 60)[any_].mean(), np.where(both, abs(d[..., 0]), 50)[any_].mean()

def chroma(a):                      # rule 4
    m = a[..., 3] > 0; l = lab(a[..., :3])[m]; return np.hypot(l[:, 1], l[:, 2]).mean()

def lone(a):                        # rule 5: share of dots without a like neighbour among eight
    a = a.astype(int); m = a[..., 3] > 0; c = a[..., 0]*65536 + a[..., 1]*256 + a[..., 2] + m*2**25; o = m.copy()
    for dy in (-1, 0, 1):
        for dx in (-1, 0, 1):
            if dx or dy: o &= c != np.roll(c, (dy, dx), (0, 1))
    return o.sum()/m.sum()

def repeat(field):                  # rule 7: a 64x64 RGB field against itself, 32 px on
    l = lab(field)[..., 0]; l = l - l.mean(); return max((l*np.roll(l, 32, k)).mean()/l.var() for k in (0, 1))

def tilted(a):                      # rule 12: light half against dark half, without the 4 px rim
    l = lab(a[4:28, 4:28, :3])[..., 0]; y, x = np.mgrid[:24, :24]; return l[x + y < 23].mean() - l[x + y > 23].mean()

def near_slot(a, slot):             # rule 13
    m = a[..., 3] > 0; return (abs(lab(a[..., :3])[..., 0][m] - lab(np.array(slot))[0]) < 12).mean()
```
