# Plan: 16-bit block numbers, and one home for blocks with contents

By job A, for a branch of its own once #43 (steady frames) is in main. Looked at: 3b90073 (main 11db84d with #40 and #41) and `Sight` in #43.
**Not read yet: `agent/ruins-in-land`.** It is not on GitHub at the time of writing. Its chests and its changes to `Storage` may change part 2.
[M] measured by me, [R] read in the code, [G] general knowledge.

## In short

1. **A chunk keeps one byte for each block.** Only a chunk that really holds a number from 256 on gets a second array of bytes for the upper half. So memory, files and messages stay as they are for every world of today, and for most chunks later.
2. **No file of today has to be rewritten.** A chunk without high numbers is still written in format 3; format 4 is only for the others.
3. **Item numbers:** `8192 + number` for blocks from 128 on is free, with one limit: loose pieces are `4096 + number` and would reach 8192 at block 4096. So 4095 is the last block number. A test guards it.
4. **Contents** (chest, furnace, drum, machines, later chests of the ruins) get one map, one interface and one file, `contents.bin`. The old three files are read once, and removed only after the new one is safely written.
5. Two pull requests in this order would be easier to check than one: first the numbers, then the contents. Tell me if you want them as one.

## Today's numbers, to compare with

- 104 kinds of block; 127 is the end, because `Block.of` gets a signed byte [M, R].
- A made chunk takes 37.8 KB, of which 32 KB are block numbers (576 chunks around the start of seed 42) [M]. Two bytes for every block would make it about 70 KB. That is why point 1.
- Making a chunk takes 2.9 ms here, without a graphics card [M]. Time to mesh a chunk and to draw a frame are measured before the first change, with the frame log of #43.

## Which places know a block as a byte

| Where | What | Change |
|---|---|---|
| `Block.id()`, `Block.of(byte)` | signed byte | `int number()`, `of(int)`; `id()` goes away, so the compiler finds every use |
| `Chunk.blocks` | public `byte[]` | private `low` and `high` (null while not needed), `number(i)`; `get` and `set` stay as they are |
| `Storage.loadChunk`, `saveChunk` | format 3 | format 4 adds the upper half; 2 and 3 are read as before |
| `Storage.loadMachines`, `saveMachines` | kind as a byte | moves into `contents.bin`, as an int |
| `ToClient.ChunkData` | `byte[] blocks` | `low` and `high` |
| `ToClient.BlockSet`, `Falling`; `ToServer.Place` | `byte block` | `int block` |
| `ToClient.Fell` | ints already | only the cast in `Renderer.felled` and `Mesher.tree` |
| `ClientWorld.around` | nine `byte[]` | nine chunks |
| `Mesher.blocks`, `OPAQUE[256]`, `CLEAR[256]` | bytes as index | `short[]` for its one work area; tables as long as there are blocks |
| `Sight` (#43) | nothing: it gets a bit for each cell from the mesher | none |
| `GameServer.load`, three loops over `c.blocks` | hot stone, fields, sand | one loop over `number(i)` |
| `Items` | block items are 1 to 127, materials 128 on, pieces 4096 on | `of(Block)`, `block(item)`, `valid`, `name`, `gain`: every `item >= PIECES` also needs `< 8192` |
| `Renderer.item`, `Textures.picture`, `GameServer.restore` | compare with `FIRST_MATERIAL` and `PIECES` by themselves | ask `Items.isPieces`, `Items.block` instead |
| `Dungeon.blocks` | number + 1 as a byte | `short[]` |
| Tests that use `Block.of(c.blocks[i])` | about ten places | `c.get` or `number(i)` |

Not touched: `Tune.pegs`, `biomes`, shapes and the light of the mesher are bytes too, but no block numbers. Shapes are packed as `index << 16 | shape` and hold no number. Bags are ints, hot bars are saved by name [R].

**A trap:** `Block` is one Java enum. All its entries are made in one method, which may be 64 KB long [G]. That is enough for well over a thousand kinds, but not for four thousand. I will measure where it ends and write it down.

## Order of the work

Each step compiles, passes all tests and is a commit of its own.

1. **Old worlds as test files.** Made by 11db84d and by the ruins branch: changed land, slopes, a chest, a burning furnace, a drum with a tune, a running machine, drops, falling sand, a tree in fall, animals, a raft, a bed, a bag. A few KB each, with a list of what must be in them. They are written *before* anything changes.
2. **Measure** memory, meshing, frames, saving and loading.
3. `Block.number()` and `Chunk` with its two halves. Everything else follows from the errors of the compiler.
4. Messages, `ClientWorld`, `Mesher`. Pictures before and after must be the same to the dot.
5. Files: chunk format 4.
6. Items.
7. Measure again. End of the first pull request.
8. Contents, see below. Second pull request.

There is no block above 127 yet, and I add none. So the tests write numbers such as 127, 128, 255, 256 and 4095 into chunks, files and messages directly, below the level of `Block`.
A number that this game does not know (a world from a newer one) must not break anything or be lost: the world is not opened, and the message says why.

## One home for contents

```
interface Holder { Kind kind(); int put(int item, int n); int take(int item, int n); Map<Integer, Integer> all(); void write(DataOutput out); }
```

- **One map** `Contents` from place to `Holder` instead of `chests`, `furnaces` and `tunes`. `Chest`, `Furnace` and `Tune` stay as they are inside and get this face. The part of a machine that is saved (axis, drive, the thing in a crafter or funnel) becomes a holder too; `Gears` keeps calculating.
- **Breaking** goes one way: `set` asks for the holder of the old block and drops `all()`. Today chest, furnace, drum and crafter each have their own line for it [R].
- **Funnels** ask the holder instead of first a furnace, then a chest, then a crafter.
- **Sending later:** each holder says what a client may see. Today's three messages stay for now, so `agent/ui` is not disturbed.
- **Chests of the ruins:** filled the first time anything asks for them. The common `Contents.at(place)` is the one door for opening, digging, funnels and blasts, so none can miss it. To be checked against their branch.
- **File:** `contents.bin` with a version, then for each entry the kind by *name*, the place, a length and the bytes. An unknown kind is kept as bytes and written back. Drops get a file of their own, as they are no contents.
- **Old files:** if there is no `contents.bin`, `machines.bin` (its three formats), `furnaces.bin` and `drums.bin` are read. The next save writes everything through `Storage.together`; the old files are taken away as the last entry of its list, after the new ones count. Needs one addition there: a line that says "remove". Tested by a crash after every single step, as is done for rafts.

## What I need from you

- The word when #43 and the ruins are in, and the ruins branch on GitHub before that, so that I can read it.
- One or two pull requests (I suggest two).
