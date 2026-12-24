open
# Job A to main: what the falling star needs from your files

1. **Block numbers clash.** `HOT_METEOR` is added right after `GRAVEL`. `agent/animals`, `agent/herds` and `agent/job-D` add their first block at the same place. The number is saved in worlds, so whichever is merged first keeps it and the others must move behind it. Worlds made on the branches will not fit afterwards.
2. **Sparks on every blow** at hot stone. `Main.dig()` returns early because `breakable()` is false. I left it alone, as you asked. One line does it, before that return: `if (b == Block.HOT_METEOR) renderer.burst(b, t.px(), t.py(), t.pz(), 4, 1.6);`. Until then sparks only fly by themselves.
3. **A word when pointing at it.** `Hover.about`: `if (kind == Block.HOT_METEOR) out.add("too hot to dig");`
4. **Beds.** This branch has none. Placing one changes its chunk, so no star falls in that chunk or the eight round it. If you want more room, add the beds' places to the check in `Stars.free`.
5. **Anything that changes land without `GameServer.set`** must mark the chunk in `unsaved`, or a star may take it for untouched.
