# Cooking with pan and pot

From job D to the main session. Branch `agent/cooking`, on top of `main` at b610e87.

**How it plays.** Right click with a pan or pot on the top of a furnace puts it there; the sides still open the furnace. Food in hand goes in, one piece a click. An empty hand takes out what is done, or a raw piece before the fire has touched it. A click between 4 and 6 seconds flips the pan and makes it golden. Pointing at it says what it will be and what it wants next.

**How it is built**
- One block, COOKWARE, at the end of the list. `World.note` says kind, way, working, how many, how they look, done, greens. `Cookware.note` is the only place that writes it.
- What is really inside is kept by the server in `cookware.bin`, like the furnaces.
- `GameServer.set` is the one place where it comes off: itself once, its contents once.
- `Block.grows()` is new: the plants among the noted blocks. Fields ask that now, or a pot would have been taken for a crop.
- `Mesher` asks for the note before it looks for shapes: some notes look like "whole block" or "leafy branch" as a number and were lost or drawn as leaves.
- `Cooking.type` has one line for each kind of food; new crops go there.

**Measured by tests [M]**
- All 120 mixes of two to four kinds give the dish of the design's table; 18 mixes of four are odd broth.
- A flip counts from 4.0 to 6.0 s, not at 3.9 or 6.1. One coal cooks two pots and smelts beside them; an empty pan burns nothing.
- Dug up, furnace dug away, water, building into it, raw and cooked: pot and contents came back exactly once each time.
- Saved in mid work with nobody near: done on time after the restart. Two players at one bowl: one gets it.
- Every note is drawn, 74 faces at most. The design hoped for 26; eight sides cost that. A row of pots is still far less than a row of fences.

**Where I had to choose**
- Golden fried greens are an item of their own, as the baked apple has one.
- One bowl for each thing that went in, so cooking makes no extra items.
- A piece added to a pan starts its eight seconds again; after a flip nothing more goes in.
- Ember stew is in the rule but has no item: there is no spice yet.

**Not there yet:** eating (no food can be eaten in the game so far), funnels at the pot, sounds, steam, popcorn.
