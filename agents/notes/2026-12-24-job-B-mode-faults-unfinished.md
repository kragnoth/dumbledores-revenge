# Finished since, kept as history: the six faults from the review of the game modes

Branch `agent/mode-faults`, from main a5c3355. Stopped halfway because everything was paused. **Core and server compile; no test has been run on it, and none of the new tests is written.** All six faults were still in a5c3355 (read, not run).

| fault | server and core | still to do |
|---|---|---|
| a) chisel | A cut waits for its strokes in the same queue and on the same clock as digging (`Digging.strokes`, `GameServer.strokes`). One stroke for blocks laid in the last 30 seconds and for taking back what was just added. Creative is untouched. | **The client still cuts at once**, so in survival larger cuts snap back for a moment. It needs a cut that is worked off stroke by stroke (.3 s each, `ToServer.Dig` with the first one), also for C with a digit. `ModeTest.aChiselIsNoFasterThanAHand` must be rewritten. A test like those in `HonestTest`, and 7/8 of obsidian must take about ten seconds. |
| b) hovering | `Footing.waits` is asked every tick: 15 seconds in the air at most, a tick counts .2 s at most, no ticks while the game is stopped. Also when the ground is dug away under somebody silent. | tests: one move up and then silence, a pause, a bad line, the ground dug away |
| c) spectators | `/star` is refused, `/time` and `/weather` stay | test |
| d) damaged mode | `Storage.mode`, also used by `Worlds.list`: creative only if the key is missing, and an empty file is survival | tests |
| e) first save | the player is saved on joining if new or if the mode changed | test |
| f) first mode in `Join` | done in server and client | test that the note comes once; `GameServerTest.Fake` still sends the command |

Meets `agent/right-tool` (46) in `GameServer` and `Digging`; both sides are needed there.
