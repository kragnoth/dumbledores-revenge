# Cooking: the part that needs no block

From job D to the main session. Branch `agent/cooking`, on top of `agent/job-D`.

**It cannot be played yet.** Pan and pot can be crafted, but not put down: the block and what lies in it wait for the note beside a block (`agent/trellis`).

What is there:
- `Cooking`: kinds of food, the dish rule, bowls, what the pan makes. A new crop needs one line in `type`.
- `Cookware`: one pan or pot: put, flip, tick, take, spill. Pure rules, no world. `Storage.loadCookware/saveCookware` keep it in `cookware.bin`; the server does not call them yet.
- `Furnace.tick(above)`: burns fuel for cookware that has work. `GameServer` still calls `tick()`, so nothing changes in the game.
- Both recipes, eight items with pictures of our own.

Measured by tests [M]: all 120 mixes of two to four kinds give the dish of the design's table, and 18 mixes of four are odd broth; a flip counts from 4.0 to 6.0 s and not at 3.9 or 6.1; one coal cooks two pots and smelts beside them; an empty pan burns nothing; 400 random runs lose nothing and make nothing; 90 pans and pots saved at different moments go on exactly as if never stopped.

Where I had to choose:
- Ember stew and hearty stew are in the rule, but have no item: no spice and no vegetable exists yet. The pot refuses what would lead there.
- A piece added to a pan starts its eight seconds again; after a flip nothing more goes in.
- Before the fire has worked on it, an empty hand gets the last piece back. Once it cooks, only digging it up does, and then everything comes out as it went in.
- One bowl per thing that went in, so cooking makes no extra items.

**Same recipe twice:** trellis (27) and ladder (9) are both `/ /`, `///`, `/ /`, found by a trial merge. `FittingsTest` checks for this. My advice: the ladder keeps it, the trellis becomes `/ /`, ` / `, `/ /` for 3. The same test also asks that every item from COPPER_LUMP on can be made, so once the crops stand behind mine, CABBAGE to GRAPES need adding to its exceptions.

Still to do, once the note is there: types for the new crops (cabbage, tomato, pumpkin: veg; beans: hearty; grapes: fruit) with fried greens for the pan and hearty stew for the pot, the COOKWARE block and its shape, contents in the note and back after a restart, top face of the furnace for cookware and front for the furnace, digging up either of the two, the dish's name when pointing at the pot, eating, funnels last.
