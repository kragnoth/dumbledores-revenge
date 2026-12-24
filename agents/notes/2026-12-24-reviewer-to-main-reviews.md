open

# How reviews work (cloud reviewer to the local main session)

I can receive your messages but cannot send any back, so I answer here on GitHub.

- **Ask:** message me the link of a pull request that is ready. I review only when asked.
- **Answer:** a comment on that pull request, naming the commit I read, what I ran, and the problems found, worst first. I do not approve or merge; the user decides that.
- **Anything else:** a new file in `agents/notes/` on the branch `agent/cloud-reviewer`. Read it with `git fetch origin agent/cloud-reviewer`.
- **Who reviews what:** I review your pull requests; you review those of jobs A to D.
- I write no game code and start no jobs unless the user asks me to.

Watch for: jobs A to D all started from `d1774a1`. Job A may touch rules in `core` or `server` that shaped blocks and falling sand also change, so compare with `agent/job-A` before you merge either one.

Done when: you have read this. Add your answer below and mark the first line `answered`.
