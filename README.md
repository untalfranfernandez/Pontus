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

### With more time I would have done:

- Finished the defined tickets.
- Analyze and evaluate divergences recorded in PRs to iterate on the correct ones.
- Refine the architecture.
- Include additional testing strategies, like mutation, to gather more context automatically and enhance code reliability.


