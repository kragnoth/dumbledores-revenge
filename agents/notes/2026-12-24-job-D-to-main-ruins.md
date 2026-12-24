for main: 15 small ruins as text (`core/src/main/resources/ruins/ruins.txt`, read by `jaffa.core.ruins.RuinSet`)

- The rooms' single plan cannot show towers or wells, so ruins are drawn layer by layer; most letters are the same. The top of the file explains the letters and how each ruin meets uneven ground.
- `RuinSet.standard().in(biome)` gives what suits a land; `block(letter, biome)` gives the block, null meaning "leave the land". `holds()` lists what each chest may hold, `gear()` the chance of one graded piece at danger 0.
- `slope()` is the largest height difference to accept under the outline. Placing, turning, foundations and letting loose stones (`?`, `%`) fall is yours: only the rules are written down, no code for it.
- Loose stones stand on something, so drop one whenever the block under it is missing.
- Not looked at in the game. The tests check that nothing floats, plants have ground and chests can be reached, not that it looks good.
- Both parts are in one pull request because this session may push only to `agent/job-D`.

Missing: a campfire (now a fire crystal on stone), ladders for the well and the lookout, cobwebs, slabs and stairs for broken edges.
