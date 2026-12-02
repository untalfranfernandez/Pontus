This is a Kotlin Multiplatform project targeting Android and iOS.

### iOS screen recording

[Watch the iOS screen recording](docs/media/ios-screen-recording.mp4)

### OpenSea API key

Place the key in `local.properties` using this format:
```
opensea.apiKey=<your key goes here>
```

### Dimensions I focused on

As I didn't have much time to implement this application, I focused on `Architecture & Extensibility` and `Engineering Rigor & Verification`.

I chose these two because I consider them foundational, and they're even more important now, with much of the code being written by coding agents. Clear boundaries and responsibilities are more important than ever, and it's essential to ensure that what's being built is correct from both a technical and product definition perspective.

### AI Workflow and tools

I use Pi as a coding agent, using the Claude bridge to access Anthropic models and other models. Pi runs within Herdr, which gives me better control of the agents and allows me to orchestrate sessions like the one used for this.

I rely on Matt Pocock's skills and some custom skills and Pi extensions that allow me to instruct the agent to pick an issue and deliver it end to end. Sadly, they are not optimized for the nuances of mobile development (and the huge compilation times).

#### Development timeline

- 23:00: Initial prompt is sent.
- 23:30: Product and technical definitions are finished, tickets are created. Orchestrated implementation is triggered.
- 23:47 - 01:30: 11 PRs are integrated, with sessions running in parallel.
- 01:50: Design system is finished.
- 02:20: First screen is integrated.
- 03:10: Demo recording status.

### With more time I would have done:

- Finished the defined tickets, including the NFT list and the NFT viewer.
- Analyze and evaluate divergences recorded in PRs to iterate on the correct ones.
- Refine the architecture.
- Include additional testing strategies, like mutation, to gather more context automatically and enhance code reliability.

### Token consumption

Tokens spent on this project across all Pi sessions (orchestrator, worktrees and subagents), measured on 2026-12-02 from the Pi session logs. `claude-bridge` serves Anthropic models; `nan` is nan.builders.

| Provider | Model | Calls | Input | Output | Cache read | Cache write | Total |
|---|---|---:|---:|---:|---:|---:|---:|
| claude-bridge | claude-opus-5-5 | 833 | 1,774 | 560,084 | 57,759,720 | 1,866,998 | 60,188,576 |
| claude-bridge | claude-sonnet-5-5 | 747 | 1,494 | 584,718 | 46,290,080 | 1,303,531 | 48,179,823 |
| claude-bridge | claude-fable-5-2 | 661 | 1,332 | 1,465,962 | 30,490,662 | 4,494,698 | 36,452,654 |
| nan | deepseek-v4-flash | 998 | 1,223,831 | 534,211 | 30,566,656 | 0 | 32,324,698 |
| nan | qwen3.8-flash | 16 | 140,307 | 28,402 | 504,320 | 0 | 673,029 |
| nan | glm5.3 | 79 | 104,749 | 42,654 | 486,080 | 0 | 633,483 |
| nan | glm5.3-flash | 20 | 148,943 | 10,454 | 92,160 | 0 | 251,557 |
| **Total** | | **3,354** | **1,622,430** | **3,226,485** | **166,189,678** | **7,665,227** | **178,703,820** |

By provider: claude-bridge 144.8M tokens (81%), nan.builders 33.9M tokens (19%). Cache reads are 93% of the total. Failed or retried requests are not logged, so these figures are a lower bound.


