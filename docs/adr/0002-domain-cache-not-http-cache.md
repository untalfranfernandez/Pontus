---
status: accepted
---

# One in-memory domain cache, no HTTP cache

Holdings are cached once, in memory, in `core:data`, keyed by (wallet address, chain set, asset kind), with single-flight request coalescing and stale-while-revalidate. An NFT key holds one chain; the token key holds the chain set the request asked for. We do not install Ktor `HttpCache`, although OpenSea sends `cache-control: public, max-age=60` on `/tokens` and `max-age=300` on `/nfts`.

## Considered Options

- **Ktor `HttpCache` only**: honours `max-age`, but caches raw vendor responses, does not coalesce concurrent identical requests, ignores `stale-while-revalidate`, and depends on each vendor sending sane headers.
- **Both caches**: two time-to-live values to reason about, double memory, and pull-to-refresh must bust both.

## Consequences

- Time-to-live values copy OpenSea's headers: 60 s for tokens, 300 s for NFTs.
- Pull-to-refresh bypasses the domain cache. Nothing else can serve a stale copy, except the Cloudflare edge on the server side.
- The cache is behind an interface, so a disk cache can replace it without touching the screens. There is no disk persistence today.
