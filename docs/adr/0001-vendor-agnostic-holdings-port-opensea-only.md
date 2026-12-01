---
status: accepted
---

# Vendor-agnostic holdings port, with OpenSea as the only adapter

The domain reads holdings through one port, `HoldingsSource`, with `tokens(address, chains, cursor) → Page<Token>` and `nfts(address, chain, cursor) → Page<Nft>`, where `Page` carries an opaque `PageCursor?`. The app ships one adapter, OpenSea. We read the Crossmint API only to find which concepts both vendors share, so the port and the domain models carry only those shared concepts; nothing vendor-shaped (cursor names, chain slugs, error bodies, API versions) crosses the port.

## Consequences

- Tokens are fetched in one call across chains; NFTs are fetched one call per chain. Both vendors work this way, so the port encodes it.
- Pagination is opaque: OpenSea's `next` string and a Crossmint page number both fit in `PageCursor`.
- Fiat value is nullable on the domain `Token`, because Crossmint has no USD value.
- Each adapter owns its chain-slug mapping and drops chains it does not know.
- A port with one adapter looks like over-engineering. It is deliberate: adding a second vendor (for example Crossmint) is a planned pairing exercise and must need one new module and one DI binding.

## Shared-concept check (OpenSea v2 vs Crossmint)

| Domain concept | OpenSea | Crossmint |
|---|---|---|
| Token amount | `quantity_raw` + `decimals` | `rawAmount` + `decimals` |
| Token fiat value | `usd_value` | none |
| Native coin | row with contract `0x000…000` | symbol in `tokens` param |
| NFT id | `contract` + `identifier` | `contractAddress` + `tokenId` |
| NFT media | `display_image_url`, `display_animation_url` | `metadata.image`, `metadata.animation_url` |
| Token pagination | cursor (`cursor` in, `next` out) | none |
| NFT pagination | cursor (`next`) per chain | `page`/`perPage` per chain |

Sources: `docs/research/opensea-api.md`, `docs/research/crossmint-api.md`.
