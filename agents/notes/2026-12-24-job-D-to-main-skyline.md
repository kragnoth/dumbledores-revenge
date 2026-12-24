for main: skyline, spyglass and travel book (idea 2, first step)

- `Skyline` (core) finds the tall places around with `Terrain.at` and holds their outlines. The numbers repeat those in `Structures`, as they are private there; `SkylineTest` makes the real chunks and fails if a landmark changes its size and the outline does not.
- The server sends `ToClient.Horizon` on joining and after every 48 blocks or 24 up or down: places up to 660 blocks away, seven numbers each. The client draws up to 600. A list takes 2.5 ms in the middle and 9 at worst (60 spots, 5 worlds) [M].
- Hills beyond the loaded land hide what they should: the server names the one that hides most, the client works out from the eye what looks over it. Checked against the straight line of sight to within 9 blocks. Only 5 of 296 places are hidden wholly. Trees out there do not count, and a landmark that was blown up keeps its shape.
- `Horizon` (client) is a file of its own with one line in `Renderer.draw`, after the land and before machines and water. Its shader shares `sky.glsl` with the land, so the hour and the rain are right by themselves; before that the shapes glowed at night.
- Cost: 0.02 to 0.03 ms of our own work a frame for 8 places [M]. The software driver here adds about 1 ms; on a real card it has not been measured.
- Seen from the start that number 32 gives (seeds 42, 7 and 1234): the direction is right, but trees further than 40 blocks hide the geyser in all three [M]. `seen` in `GameServer` looks at trees in the first 40 only.
- The spyglass works while the right button is down (6 times nearer). A place must be held in sight for one second; the server checks place, distance and direction, and believes the client only that no hill is in the way.
- The book (key J) has one frame for each of the ten kinds. Seen from afar: a line. Been there: a stamp. Small places have no far shape and get their stamp by visiting. It is kept with the player.
- Stamps are text in `client/src/main/resources/stamps.txt`, so a new kind of landmark needs one there; a test says so.
- Not done: sounds for the tube and the stamp, dungeon rubbings in the book, a book item. How the zoom feels has not been tried by hand.
- Spectators see the shapes but get no lines and no stamps.
