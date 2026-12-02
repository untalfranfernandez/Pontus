# Recorded OpenSea fixtures

Real OpenSea API v2 responses for the three sample wallets, plus hand-made edge cases.
They feed fixture mode (ADR-0003): the real OpenSea adapter runs on a fake HTTP engine
that serves these files instead of the network.

**Recorded:** 2026-12-01, with `scripts/record-fixtures.sh` (it finds the repo root itself
and reads `opensea.apiKey` from `local.properties`). Re-record with:

```sh
scripts/record-fixtures.sh
```

The script rewrites the three wallet folders from scratch (so re-running it is safe) and
never touches `edge/`, which is hand-made. Recorded bodies are pretty-printed JSON; the API
key and every response header are stripped.

Re-recording keeps the naming scheme but not the bytes (the number of `tokens-page*.json`
files follows the live row count): `/tokens` is sorted by USD value, so
live price moves also reshuffle which rows land on which `tokens-page*.json`. Tests must use
the committed files, never re-record to make a test pass.

After re-recording, update the recording date and the counts in this README (token and NFT
pages per wallet), since neither is derived from the files at test time. The vitalik token page count is also
hard-coded in `FixtureEngine.kt` (`VITALIK_TOKEN_PAGES`); update it too.

## Request → file mapping

The fixture engine picks the file by request path. Addresses are lowercased.

| Request | File |
|---|---|
| `GET /api/v2/account/<small>/tokens?limit=100&chains=...` | `small/tokens.json` |
| `GET /api/v2/account/<vitalik>/tokens?...` | `vitalik/tokens.json`, then `vitalik/tokens-page2.json` … `tokens-page8.json` (follow `next` as `?cursor=`) |
| `GET /api/v2/account/<empty>/tokens?...` | `empty/tokens.json` |
| `GET /api/v2/chain/<chain>/account/<wallet>/nfts?limit=50` | `<wallet>/nfts-<chain>.json` |
| `GET /api/v2/chain/ethereum/account/<vitalik>/nfts?limit=50&next=<cursor>` | `vitalik/nfts-ethereum-page2.json` |
| `GET /api/v2/chain/polygon/account/<chain-failure>/nfts?limit=50` | `edge/nfts-polygon-500.json` (see `FixtureWallets.ChainFailure` below) |
| anything else | logged 404, no file |

Token requests were recorded with `limit=100` (the documented max) and the five supported
chains repeated as `chains=ethereum&chains=polygon&chains=base&chains=arbitrum&chains=optimism`.
NFT requests use `limit=50`. Pagination: tokens page N>1 is fetched with `cursor=<previous next>`;
NFTs page N>1 with `next=<previous next>`.

## Cursors that are not recorded

The last recorded page of `vitalik/nfts-polygon.json`, `vitalik/nfts-base.json`,
`vitalik/nfts-optimism.json`, `vitalik/nfts-ethereum-page2.json` and
`edge/tokens-with-next.json` still carries a non-null `next`, and no file serves that cursor.
That is deliberate: NFTs are recorded one page per chain (two on ethereum), not to
exhaustion. Per issue #13 (T12), a request no fixture covers returns a 404-style failure and
is logged; it never falls through to a live call. `edge/tokens-with-next.json` exists only to
assert that the adapter exposes a non-null cursor — tests must not treat it as having a
follow-up page.

## Wallets

| Folder | Address | Content |
|---|---|---|
| `small` | `0x14c8959f87ae2daef4161dbb667e4000244d9ccc` | 1 token row (`ETH`), 3 NFTs on polygon, empty on the other chains |
| `vitalik` | `0xd8da6bf26964af9d7eed9e03e53415d37aa96045` | 734 tokens over 8 pages; NFTs on all five chains (ethereum has 2 pages: 50 + 50, polygon 50, base 49, arbitrum 14, optimism 49) |
| `empty` | `0x869f114c48cc2d7aa5c35d0566dcf90690cc3488` | `token_balances: []`, no NFTs on any chain |

## Edge cases (`edge/`)

Error envelopes have the shape `{"status": <int>, "headers": {...}, "body": <json>}`; the
fixture engine reads `status`/`headers` from the envelope and returns `body` as the response
body. Plain-200 files are the raw body, copied from a real recorded object and edited so the
shape stays real.

The names carry the rule: files ending in `-<status>.json` (`400`, `429`, `500`) are
`{status, headers, body}` envelopes, `*malformed*` is invalid JSON on purpose, and every
other file is a raw 200 body. Fixture mode reaches edge files only through `FixtureWallets.ChainFailure`
(`0xfa11fa11fa11fa11fa11fa11fa11fa11fa11fa11`): it serves vitalik's files except polygon NFTs, which
come from `edge/nfts-polygon-500.json`. Every other edge file is loaded by name in adapter tests (T7).
A request no fixture covers returns a logged 404.

| File | Covers |
|---|---|
| `tokens-invalid-address-400.json` | HTTP 400 for a malformed address, `{"errors":["Unrecognized address 0x123"]}` |
| `tokens-429.json` | HTTP 429 with `Retry-After: 30` and the rate-limit headers |
| `nfts-polygon-500.json` | HTTP 500 on one chain only (served for `FixtureWallets.ChainFailure` polygon NFTs; that wallet gets vitalik's files on every other chain) |
| `tokens-malformed.json` | truncated JSON body that cannot parse (name contains `malformed`) |
| `tokens-unknown-chain.json` | token row with a chain slug the app does not support (`zora`) |
| `tokens-huge-quantity.json` | balance far beyond 2^64, kept as the strings OpenSea really returns |
| `tokens-with-next.json` | one-row token page whose `next` is non-null, so the client must request page 2 |
| `nfts-no-image.json` | NFT with no image and no animation URL |
| `nfts-animation-only.json` | NFT with only animation URLs, no image |
| `nfts-erc1155-quantity.json` | ERC-1155 with `quantity: 500001` / `quantity_string: "500001"` |
| `nfts-nsfw.json` | NFT with `is_nsfw: true` |
| `nfts-svg-image.json` | NFT whose image and display image are SVG (`raw2.seadn.io/....svg`) |

## Size

Roughly 1.0 MB on disk, dominated by vitalik's 8 token pages and 6 NFT pages (~730 token
rows); `edge/` is ~13 KB. This is above the "few hundred KB" ADR-0003 estimate because
"all token pages" for vitalik.eth is 8 pages. Drop the later `tokens-page*.json` and their
rows from this README to shrink it if that trade is ever worth it.
