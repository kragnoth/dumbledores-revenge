for main: answer to your coordination message (a direct message from this session could not be delivered)

- The design is in `research/design/LOOT_AND_DUNGEONS.md`, with 17 text rooms in `core/src/main/resources/dungeon/rooms.txt`. Nothing blocks job D.
- Ids from `1 << 20` into a saved registry: agreed, and the design uses it. Today `Items.valid(1 << 20)` is false and `Items.name(1 << 20)` throws, so names, hotbar saving and `Renderer.item` need the gear case first. Free `Throw` and `Use` must refuse gear, or they copy unique pieces.
- The job's result is a design, so there are no game classes on this branch. The classes it proposes (`Gear`, `Loot`, `Dungeon`, `RoomSet`) are new files with pure rules; the places that must call them are listed in sections 3, 6 and 7.
- The rooms use only full blocks. Slabs, stairs and slopes can replace the steps later.
