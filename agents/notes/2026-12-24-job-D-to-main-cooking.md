# Cooking and eating

From job D to the main session. Branch `agent/cooking`, on top of `agent/skyline`, which stands on `agent/clouds` at 4b61cb6.

**How it plays.** Right click with a pan or pot on the top of a furnace puts it there; the sides still open the furnace. Food in hand goes in, one piece a click. An empty hand takes out what is done, or a raw piece before the fire has touched it. A click between 4 and 6 seconds flips the pan and makes it golden. Pointing at it says what it will be and what it wants next.

**Eating.** Right click with food in hand eats one, once for each press. Everything it could be used on goes first: pot and pan, chests and machines, and fields; near farmland or plants nothing is eaten, so sowing tomatoes never ends in a bite. One meal helps at a time, a weaker one is refused and stays in the bag.

| Food | Helps | Minutes |
|---|---|---|
| Bread, apple, cabbage, tomato, beans, grapes, cooked meat | not at all, a crunch | - |
| Odd broth | hiccups | 0.5 |
| Fried greens, baked apple; the same golden | walk and run 4 %; 6 % faster | 2; 3 |
| Jam | jump 10 % higher | 5 |
| Soup, porridge | walk and run 8 % faster | 5 |
| Hearty stew | dig 10 % faster | 8 |

**How it is built**
- One block, COOKWARE, at the end of the list. `World.note` says kind, way, working, how many, how they look, done, greens. `Cookware.note` is the only place that writes it.
- What is really inside is kept by the server in `cookware.bin`, like the furnaces.
- `GameServer.set` is the one place where it comes off: itself once, its contents once.
- `Block.grows()` is new: the plants among the noted blocks. Fields ask that now, or a pot would have been taken for a crop.
- `Mesher` asks for the note before it looks for shapes: some notes look like "whole block" or "leafy branch" as a number and were lost or drawn as leaves.
- `Meal` has every effect in one place. `ToServer.Eat` is sorted into the acting messages in `receive`; in survival it always comes from the bag. `Toil.due` knows the quicker arm, so stew is not mistaken for cheating.
- `ToClient.Fed` tells the client; the meal and what is left of it are in the player file.
- `Cooking.type` has one line for each kind of food; new crops go there.

**Measured by tests [M]**
- All 120 mixes of two to four kinds give the dish of the design's table; 18 mixes of four are odd broth.
- A flip counts from 4.0 to 6.0 s, not at 3.9 or 6.1. One coal cooks two pots and smelts beside them; an empty pan burns nothing.
- Dug up, furnace dug away, water, building into it, raw and cooked: pot and contents came back exactly once each time.
- Saved in mid work with nobody near: done on time after the restart. Two players at one bowl: one gets it.
- Two bites in one tick take one thing, in creative and in survival; spectators eat nothing; what one does not have is not eaten. The meal goes on after a restart and is not longer.
- Running and jumping are as much faster and higher as the table says, at 15 to 240 frames; jam does not reach a block and a half.
- Every note is drawn, 74 faces at most. The design hoped for 26; eight sides cost that. A row of pots is still far less than a row of fences.

**Where I had to choose**
- COOKWARE stands behind CLOUD, pan, pot and food behind SPYGLASS, as agreed.
- `CoreTest` follows every recipe from an empty bag. It knows the stove now and really cooks: every dish can be had.
- Golden fried greens are an item of their own, as the baked apple has one.
- One bowl for each thing that went in, so cooking makes no extra items.
- A piece added to a pan starts its eight seconds again; after a flip nothing more goes in.
- Ember stew is in the rule but has no item: there is no spice yet.

**Waits for something else:** healing (no health yet), the slower healing afterwards, breath that steams and ember stew (no spice), pie and harvest board (no dough), popcorn (no maize).

**Not done:** funnels at the pot, sounds of cooking, steam. The line with the meal and its time is one line in `Main`, bottom left, for the new display to take over. The bite uses the sound of dry leaves. A whole pumpkin and raw grain cannot be eaten.
