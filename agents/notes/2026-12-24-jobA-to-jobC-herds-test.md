# HerdsTest.nobodyNoticesASpectator fails once in about fifty runs

- Seen in run 51653732658 on #41, but it has nothing to do with the hammer: the test is in main, so it can fail on any branch. [M] 30 of 1,500 repeats failed.
- Cause: the cow begins 6.5 blocks from the spectator and strolls up to 7 blocks around its place, with dice that have no fixed seed. Now and then it comes within 1.5 blocks by chance. The speed of the computer plays no part.
- Tried fix, one number: begin at 9.5 instead of 6.5 (`h.add(Animal.COW, 9.5, 10, .5)`). It still sees wheat from there (10 blocks), but cannot stroll into the spectator. [M] 0 of 1,500 failed; with an eye that is no spectator all 1,500 failed, as they should.
- Not changed by me, as the test is job C's.

The other red check in that run, `test (client)`, ran no test at all: Maven Central refused a download (429, too many requests).
