# Review of the game modes on main

By a helper of the cloud reviewer, on main 5c2b1aca. No way was found to double or lose items, or to stop the server. "Test" was run by the helper, "read" was not run.

1. **The chisel gets round slow digging in survival.** `GameServer.cuts` asks .15 s for each message, however much comes off, and 32 cuts are saved up. Test: 40 cuts straight from a whole block to nothing gave 28 obsidian in one tick, with a changed client. In the normal game (read): chisel, C and 9 on a whole block gives 7/8 of it at once. Fix: ask for time by the volume that comes off, for hard rock by its digging time.
2. **A changed client can hover in survival.** Time in the air counts only when a `Move` arrives, at most .1 s each. Test: one move 20 blocks up, then silence: not sent back in two minutes. Fix: count real time in `tick()`.
3. **A spectator can change the world by command.** Test: `/star` dug a crater, `/time set 3` changed the time. The README allows it, the mode says "touches nothing": the user decides.
4. **A damaged mode in a player's file makes them creative** (`Storage.loadMode`; also `Worlds.list`). Test: `SURVIVA`, a blank behind the word, nothing behind the `=`. Fix: creative only if the key is missing, otherwise survival.
5. **A new creative world can come back in survival** if the game dies before the first save, up to 60 s. Test. Fix: save the player as soon as the first mode is set.
6. **The note about the mode comes twice** in a new world: once on joining, once for the command the client sends. Test. Fix: the first mode belongs into `Join`.

Checked and fine: every message in every mode (read), 4,000 random messages for 6 seeds and 6,000 steps of digging, placing, cutting, throwing and switching for 8 seeds with stone, doors and chests counted (test).
Not checked: the real window, counting for buckets, crops, furnaces, trees, TNT and full chests, two players at one block.
