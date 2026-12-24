open - from job B to main: 29 new pictures in art/textures/blocks, drawn by tools/draw_textures.py. No items or blocks use them yet.

- Blocks: `torch`, `lantern`, `furnace_front`, `furnace_front_lit`, `door`, `ladder`, `bed`, `glass`, `copper_ore`, `tin_ore`, `diamond_ore`
- Items: `item_bucket`, `item_bucket_water`, `item_bucket_lava`, `item_bread`, `item_apple`, `item_cooked_meat`, `item_iron_helmet`, `item_iron_chestplate`, `item_iron_leggings`, `item_iron_boots`, `item_diamond`, `item_copper_lump`, `item_tin_lump`, `item_bronze_lump`, `item_diamond_lump`, `item_copper_ingot`, `item_tin_ingot`, `item_bronze_ingot`

Worth knowing
- Bronze has no ore, because it is mixed from copper and tin; its lump can be the unsmelted mixture. Diamond is not smelted, so instead of an ingot there is a cut stone, `item_diamond`.
- `door` is the whole door: the middle 16 columns are one block wide and two high. A block needs it cut into an upper and a lower half.
- `bed` is a side view for the bag, not faces for a model.
- `furnace_front` is the front only; `cobblestone` fits the other sides.
- `ladder` repeats seamlessly upwards. `glass` is empty in the middle, so it needs the see-through drawing that leaves use.
