for main: herds, what was chosen and what is open

`server/Herds.java` holds everything; `GameServer` and `Storage` only call it. Animals are saved in `animals.bin`; old worlds simply get their herds when a land is next seen.

- **Where**: land is cut into squares of 64 blocks. Each gets at most one herd of 2 to 7, once, the first time it is loaded and nobody stands within 20 blocks. Cows in plains and forest, sheep in plains and snow, pigs in forest, jungle and swamp, chickens in plains and jungle.
- **Rest**: animals more than 48 blocks from every player do not move and cost nothing.
- **Follow**: wheat in hand within 10 blocks, until 16 blocks away. Where you stop, they stay: that is how you bring them home. A fence holds them, also when frightened.
- **Bolt**: a hit or a blast. Nobody can be harmed, so herds never run out and need not breed.
- **Sheep**: shears (two iron ingots) give 1 to 3 wool. After six meals on grass the wool is back. They do not change the grass, so lawns are safe.
- **The pig**: one swamp land in twelve that has lily pads, never two within 600 blocks. Hit it and it swims ashore and is an ordinary pig.
- **Paths**: slabs, stairs, slopes, also sloping ground, are walked without jumping. This is the fix for the review of pull request 8, for the fighting creatures too.

## Measured
One 4-core cloud machine. 60 animals awake: half of all ticks under 0.1 ms, the worst hundredth 0.6 ms, the single worst 6 ms, right after a blast.
A walk of 10,200 blocks through seed 42 met 716 animals, one of them the pig; the file was 42 kB. None had sunk into the ground.

## Open, for you to decide
1. **Wheat does not grow anywhere yet.** `WHEAT_CROP` can be placed and gives wheat when dug, but `Flora` was off limits. Please scatter some in plains, or say how it should be sown.
2. **Wool has no use yet.** A bed, or wool as a block?
3. The server believes the client about what is in the hand, as it does for movement.
