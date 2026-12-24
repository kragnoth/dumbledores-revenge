for main: skyline, spyglass and travel book (idea 2, first step)

- `Skyline` (core) finds the tall places around with `Terrain.at` and holds their outlines. The numbers repeat those in `Structures`, as they are private there; `SkylineTest` makes the real chunks and fails if a landmark changes its size and the outline does not.
- The server sends `ToClient.Horizon` on joining and after every 48 blocks: places up to 560 blocks away, five numbers each. The client draws up to 500.
- `Horizon` (client) is a file of its own with two lines in `Renderer.draw`, after the land and before machines and water. It takes the haze colour that is given to it. With agent/sky, hand it the haze after dusk has darkened it, or the shapes glow at night.
- The spyglass works while the right button is down (6 times nearer). A place must be held in sight for one second; the server checks place, distance and direction, and believes the client only that no hill is in the way.
- The book (key J) has one frame for each of the ten kinds. Seen from afar: a line. Been there: a stamp. Small places have no far shape and get their stamp by visiting. It is kept with the player.
- Stamps are text in `client/src/main/resources/stamps.txt`, so a new kind of landmark needs one there; a test says so.
- Not done: sounds for the tube and the stamp, dungeon rubbings in the book, a book item. How the zoom feels has not been tried by hand.
- It is on agent/job-D as its own commit, because this session may push only there.
