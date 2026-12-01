# Crossmint Wallet APIs — Research Brief

**Purpose:** Primary-source facts on Crossmint wallet REST APIs as input for a vendor-agnostic wallet domain model (Kotlin Multiplatform). Use case: given an arbitrary **external** EVM address (not created by Crossmint), display its fungible tokens and NFTs across Ethereum, Polygon, Base, Arbitrum, Optimism.

**Sources:** docs.crossmint.com only (API-reference Markdown exports render the full OpenAPI spec; concept/guide pages give narrative facts). Every fact carries its source URL. Facts not found are marked **not documented**.

**Research date basis:** Pages report `dateModified` between 2026-01 and 2026-10 (Mintlify metadata). Docs are current as of fetch time.

---

## Summary (direct answer)

- **Two endpoint families are relevant, and they are on different API versions.** Wallet lookup and token balances use **`/api/2025-06-09/wallets/...`**; the **NFTs** endpoint uses **`/api/2022-06-09/wallets/{locator}/nfts`**. The recommended/current version per the V1 migration guide is **`2025-06-09`** (server signers require it); there is **no `v1-alpha2` path version** — `WalletV1Alpha2ErrorDTO` is only an error-schema *name* reused by the 2025-06-09 endpoints.
- **Balances and NFTs are address-keyed** ("balance of a specific wallet address", "NFTs owned by a specific wallet address") and their locators accept a **raw address** (`<walletAddress>` for balances, `<chain>:<address>` for NFTs). This strongly indicates they work for arbitrary external EVM addresses. **`GET /wallets/{locator}` (wallet record)** returns Crossmint wallet metadata (owner, config, createdAt) and 404s "if not found" — whether an arbitrary, never-seen EOA returns a record is **not explicitly documented**; treat the wallet-record endpoint as returning a Crossmint-managed wallet, and drive the app from the balances + NFTs endpoints instead. (Confidence: medium — see "External addresses" finding.)
- **Mainnet vs testnet is chosen by HOST, not a query param:** `staging.crossmint.com/api/...` = testnets, `www.crossmint.com/api/...` = mainnets. The chain label itself also encodes the network (e.g. `base` vs `base-sepolia`).
- **Balances response has NO USD field** in the official 2025-06-09 OpenAPI schema (the quickstart's `balanceUSD` sample is an inconsistent, non-schema illustration). Amounts come as decimal `amount` string + `rawAmount` string + `decimals`; per-chain breakdown under `chains`.
- Auth is the **`X-API-KEY` header** (server key `sk_*`, client key `ck_*`); client-side `me:` locators additionally need a JWT. Rate limits: **GET 360 req/min/project**, other verbs 120 req/min/project, 429 on exceed. Error body differs by endpoint (flagged below).

---

## Findings

### 1. Get Wallet By Locator

**Claim:** `GET /api/2025-06-09/wallets/{walletLocator}` — "Retrieves a wallet by its locator (address or user identifier and wallet type)." API scope required: `wallets.read`. Returns `200` = `WalletV2025ResponseDTOClass`; `404` = `WalletV1Alpha2ErrorDTO` "if a wallet with the specified locator not found". Security: `apiKey` (X-API-KEY header).
**Locator formats** (path param): `<walletAddress>`; `email:<email>:<chainType>[:<walletType>][:alias:<alias>]`; `userId:...`; `phoneNumber:...`; `twitter:...`/`x:...`; `me:<chainType>[:<walletType>][:alias:<alias>]` (client-side, with client API key); `chainType[:<walletType>]:alias:<alias>`. `walletType` defaults to `smart`.
**Response fields (required):** `address`, `chainType`, `type`; optional `alias`, `config`, `createdAt`, `owner`. EVM `config` is a rich signer structure (`adminSigner`/`recoveryMethods`, `delegatedSigners`, signer types `server`/`email`/`phone`/`external-wallet`/`passkey`/`api-key`/`quorum`). For the domain model, only `address`, `chainType` (`evm`), `type`, `owner`, `alias`, `createdAt` are practically relevant.
**Works for external addresses?** The locator accepts a raw `<walletAddress>`, but the returned object is a Crossmint wallet record and it 404s when "not found". **Not explicitly documented** whether a never-created external EOA returns a record. → Treat this endpoint as the Crossmint-wallet lookup; do not rely on it for arbitrary external addresses. **Confidence:** high on the contract, low/undocumented on arbitrary-EOA behavior.

**Real example response (200 OK), EVM** (from the REST API quickstart, same shape as the reference schema):
```json
{
    "chainType": "evm",
    "type": "smart",
    "address": "0xABC1234567890DEF1234567890ABCDEF12345678",
    "owner": "email:user@example.com",
    "config": {
        "recoveryMethods": [
            {
                "type": "server",
                "address": "YOUR_SERVER_SIGNER_ADDRESS",
                "locator": "server:YOUR_SERVER_SIGNER_ADDRESS"
            }
        ]
    },
    "createdAt": "2025-12-15T10:30:00.000Z"
}
```

**Sources:**
- [Get Wallet By Locator — Crossmint Docs](https://docs.crossmint.com/api-reference/wallets/get-wallet-by-locator)
- [REST API quickstart (sample response)](https://docs.crossmint.com/wallets/quickstarts/restapi)
- [Wallet Locators concept](https://docs.crossmint.com/wallets/concepts/wallet-locators)

**Support:** direct evidence (OpenAPI + narrative).

---

### 2. Get Wallet Balance (fungible tokens)

**Claim:** `GET /api/2025-06-09/wallets/{walletLocator}/balances` — "Get the balance of a wallet for a given chain and currency." API scope required: `wallets:balance.read`. Security: `apiKey` (X-API-KEY).
**Query params:**
- `tokens` — **required**, comma-separated list of token symbols or token-locator strings (e.g. `usdc,eth,pol`).
- `chains` — optional, comma-separated list of chains to query (e.g. `base-sepolia,polygon-amoy`).
**Path param `walletLocator`** — same locator set as §1, including a raw `<walletAddress>`.
**Responses:** `200` = `WalletBalanceV20250609ResponseDTO`; `400` = `WalletV1Alpha2ErrorDTO` "if the wallet locator is invalid or if the address type is not supported".
**Pagination:** none — returns a complete array of per-token balance objects for the requested tokens/chains. No `page`/`perPage`/cursor.
**Native token:** the native coin is queried via its symbol in `tokens` (e.g. `eth`, `sol`, `pol`). The locator for native appears as `base:eth` / `solana:sol` style; `contractAddress`/"mintHash"/`contractId` are absent for native.
**USD value:** **not present** in the official 2025-06-09 response schema. (The quickstart shows a different object-shaped sample with `balanceUSD`, but it does not match the OpenAPI schema — treat `balanceUSD` as not part of the documented 2025-06-09 response.)
**Alpha caveat:** the balances page body includes an `<Snippet file="alpha-api-note.mdx" />` marker (exact wording not captured), which suggests this endpoint may be flagged alpha/beta. → **verify before depending on stability. Confidence:** high on schema, medium that it's the recommended shape for production.

**Response shape (per token object):**
- `symbol` (string), `name` (string, optional), `decimals` (number), `amount` (string, decimal-placed), `rawAmount` (string, integer). Required at token level: `amount`, `chains`, `decimals`, `rawAmount`.
- `chains` (object keyed by chain label). Each per-chain entry has required `amount`, `locator`, `rawAmount`; optional `contractAddress` (EVM), `mintHash` (Solana, absent for native SOL), `contractId` (Stellar, absent for native XLM), and richer `available`/`locked`/`inTransit`/`accounts` objects (amount + rawAmount each; `accounts` model card vs wallet types).

**Real example response (array) from the API reference:**
```json
[
    {
        "symbol": "ETH",
        "name": "Ethereum",
        "decimals": 18,
        "amount": "1.5",
        "rawAmount": "1500000000000000000",
        "chains": {
            "base-sepolia": {
                "locator": "base-sepolia:eth",
                "amount": "1.0",
                "rawAmount": "1000000000000000000"
            },
            "polygon-amoy": {
                "locator": "polygon-amoy:eth",
                "amount": "0.5",
                "rawAmount": "500000000000000000"
            }
        }
    },
    {
        "symbol": "USDC",
        "name": "USD Coin",
        "decimals": 6,
        "amount": "100.0",
        "rawAmount": "100000000",
        "chains": {
            "base-sepolia": {
                "locator": "base-sepolia:0x036CbD53842c5426634e7929541eC2318f3dCF7e",
                "amount": "50.0",
                "rawAmount": "50000000",
                "contractAddress": "0x036Cb5426..."
            }
        }
    }
]
```

**Sources:**
- [Get Wallet Balance — Crossmint Docs](https://docs.crossmint.com/api-reference/wallets/get-wallet-balance)
- [Check Balances guide](https://docs.crossmint.com/wallets/guides/check-balances)
- [REST API quickstart (note the schema-divergent `balanceUSD` sample)](https://docs.crossmint.com/wallets/quickstarts/restapi)

**Support:** direct evidence (OpenAPI schema + example).

---

### 3. Get NFTs From Wallet

**Claim:** `GET /api/2022-06-09/wallets/{locator}/nfts` — "Retrieves NFTs from a wallet." API scope required: `wallets:nfts.read`. "This API enables fetching the NFTs for a **provided wallet address and chain**."
**Path param `locator`** — `The wallet, as <chain>:<address>, email:<email>:<chain> or userId:<userId>:<chain>`. Example: `polygon:0x1234567890123456789012345678901234567890`. → This is the natural fit for an **external EVM address** (e.g. `ethereum:0x...`, `base:0x...`).
**Query params (pagination + filters):**
- `page` — optional, "Page number, starting at 1" (string, pattern `^[1-9]\d*$`).
- `perPage` — optional, "Number of items per page" (string, pattern `^[1-9]\d*$`). **Max/limit for perPage: not documented.**
- `contractAddress` — optional, array of contract addresses to filter.
- `tokenId` — optional, filter by token id.
**Responses:** `200` = `WalletNFTsResponseDto` (array). Security: `apiKey` (X-API-KEY) OR `apiKey` + `userJwt` (Authorization: Bearer <JWT>). The doc's `400` example shows body `{ "error": "<string>" }` (a string) — note this **differs** from the wallet/balances error DTO where `error` is boolean `true`; see §6.
**Pagination model:** offset-based (`page` + `perPage`), not cursor. SDK examples use `{ page: 1, perPage: 10 }` / `{ page: 1, perPage: 20 }`.
**Works for external addresses?** Yes (strong evidence): scope `wallets:nfts.read` = "Fetch the NFTs owned by a specific wallet address"; endpoint takes `<chain>:<address>` and is documented "for a provided wallet address". No requirement that the wallet be Crossmint-managed is stated. **Confidence:** medium-high.

**NFT object fields (EVM):** required `chain`, `locator`; plus `contractAddress` (EVM only), `tokenId` (EVM only), `tokenStandard`, `metadata`, and optional `isSpam`, `subscription`.
- `chain` is an enum including `ethereum`, `polygon`, `base`, `arbitrum`, `optimism` and testnets `ethereum-sepolia`, `polygon-amoy`, `base-sepolia`, `arbitrum-sepolia`, `optimism-sepolia` (full list below in §5).
- `metadata` object: `name`, `description`, `image`, `animation_url`, `external_url`, `attributes` (each `{ trait_type, value }`, value can be bool/number/string), `collection` (example shows `{}`).
- `tokenStandard` enum: `erc-1155`, `erc-5643`, `erc-721`, `metaplex-core`, `metaplex-core-compressed`, `metaplex-token-metadata`.
- `locator` example: `ethereum:0x1234567890123456789012345678901234567890:123`.

**Real example response — EVM shape (from API reference):**
```json
[
  {
    "chain": "<string>",
    "contractAddress": "<string>",
    "tokenId": "<string>",
    "metadata": {
      "attributes": [],
      "collection": {},
      "description": "<string>",
      "image": "<string>",
      "animation_url": "<string>",
      "name": "<string>"
    },
    "locator": "<string>",
    "tokenStandard": "<string>"
  }
]
```

**Real schema example (with metadata) from the OpenAPI `examples`:**
```json
[
  {
    "chain": "ethereum",
    "isSpam": false,
    "locator": "ethereum:0x1234567890123456789012345678901234567890:123",
    "metadata": {
      "attributes": [
        { "trait_type": "Rarity", "value": "Legendary" },
        { "trait_type": "Level", "value": 10 }
      ],
      "description": "An example NFT",
      "image": "https://example.com/image.png",
      "name": "Example NFT"
    }
  }
]
```

**Sources:**
- [Get NFTs from Wallet — Crossmint Docs](https://docs.crossmint.com/api-reference/wallets/get-nfts-from-wallet)
- [Check Balances guide (NFT tab, REST examples on 2022-06-09)](https://docs.crossmint.com/wallets/guides/check-balances)
- [Scopes](https://docs.crossmint.com/introduction/platform/api-keys/scopes)

**Support:** direct evidence (OpenAPI + examples).

---

### 4. Chain identifiers + mainnet/testnet selection

**Claim (env selection):** The environment determines mainnet vs testnet, chosen by **host**, not a parameter. OpenAPI servers: `https://staging.crossmint.com/api` = "Staging environment (testnets)"; `https://www.crossmint.com/api` = "Production environment (mainnets)". "Staging operates on testnets, and production operates on mainnets." "Switch chains from testnets to their mainnet equivalents (for example, `base-sepolia` to `base`)." Staging and production are fully isolated; a staging wallet address is NOT the same as a production one.
**Claim (chain label for the 5 target EVM chains)** — Mainnet label / Testnet label, from Supported Chains:
- Ethereum → `ethereum` / `ethereum-sepolia`
- Polygon → `polygon` / `polygon-amoy`
- Base → `base` / `base-sepolia`
- Arbitrum One → `arbitrum` / `arbitrum-sepolia`
- Optimism → `optimism` / `optimism-sepolia`
**Chain enum in the NFT response** additionally contains `ethereum-goerli`, `optimism-goerli`, `base-goerli`, `polygon-mumbai` (legacy testnets) — so an app must whitelist current labels and ignore goerli/mumbai.
**ChainType vs chain label distinction:** Wallet locators use a **chainType** family (`evm`, `solana`, `stellar`, `aptos`, `sui`) with `evm` covering "Ethereum, Base, Polygon, Arbitrum, and other EVM-compatible chains". Balances/`chains`/NFT `chain`/NFT locator use a **specific chain label** (`base`, `polygon-amoy`, `ethereum:0x...`). The wallet address itself (e.g. `0x...`) has no chain prefix in the wallet/balance locator, but the **NFT locator requires `<chain>:<address>`**.
**Confidence:** high.

**Sources:**
- [Get NFTs from Wallet — chain enum](https://docs.crossmint.com/api-reference/wallets/get-nfts-from-wallet)
- [Supported Chains](https://docs.crossmint.com/introduction/supported-chains)
- [Staging vs Production](https://docs.crossmint.com/introduction/platform/staging-vs-production)
- [Wallet Locators (chainType table)](https://docs.crossmint.com/wallets/concepts/wallet-locators)

**Support:** direct evidence.

---

### 5. Auth, keys, scopes, rate limits

**Auth header:** `X-API-KEY: <api-key>` (securityScheme `apiKey`, in header). Client-side `me:` locators and the NFT endpoint may additionally use `Authorization: Bearer <userJwt>` (scheme `userJwt`).
**Key prefixes (env + side):**
- Staging: client `ck_staging_`, server `sk_staging_`.
- Production: client `ck_production_`, server `sk_production_`.
**Server vs client keys:** Server keys = server-to-server, broader permissions, not exposed to users. Client keys = run in browser/mobile, restricted, require configured **authorized origins**; `me:` is client-side only. **Wallets SDK requires a client-side API key**; most REST APIs require a server-side key. The `getWallet()` REST/SDK semantics differ: client derives identity from JWT; server must pass full locator.
**Relevant scopes (all available on both server and client keys):**
- `wallets.read` — "Retrieve all wallets for a user."
- `wallets:balance.read` — "Get the balance of a specific wallet address."
- `wallets:nfts.read` — "Fetch the NFTs owned by a specific wallet address."
- (for completeness, related: `wallets.create`, `wallets:transactions.create/read/sign`.)
**Rate limits (self-serve base):** `GET` = **360 requests/min/project**; `POST`/`PUT`/`PATCH`/`DELETE` = **120 requests/min/project**. Exceeding returns **HTTP 429** with a required waiting period. None of the three wallet endpoints appear in the "Exceptions" table, so they use the base limits. Higher limits → contact sales.
**Confidence:** high.

**Sources:**
- [API keys overview](https://docs.crossmint.com/introduction/platform/api-keys)
- [Scopes](https://docs.crossmint.com/introduction/platform/api-keys/scopes)
- [Rate Limits](https://docs.crossmint.com/introduction/platform/api-keys/rate-limits)
- [Staging vs Production](https://docs.crossmint.com/introduction/platform/staging-vs-production)
- OpenAPI `securitySchemes` on the three endpoint pages.

**Support:** direct evidence.

---

### 6. Error body shape and status codes

**Claim (wallet + balances):** Both `GET /wallets/{locator}` and `GET /wallets/{locator}/balances` use the schema **`WalletV1Alpha2ErrorDTO`**:
```json
{ "error": true, "message": "<error message>", "code": "DEVICE_SIGNER_NOT_SUPPORTED" }
```
- `error` is a **boolean `true`** (const), `message` is a string (both required); `code` is an optional stable string code.
- Documented status codes for these endpoints: **404** (wallet-by-locator "not found"); **400** (balances "wallet locator is invalid or ... address type is not supported").
**Claim (NFTs):** The API-reference page shows a `400` example body `{ "error": "<string>" }` — here `error` is a **string**, not boolean. This is a **contradiction/inconsistency** between the NFT example block and the `WalletV1Alpha2ErrorDTO` used elsewhere.
**Claim (rate limit):** Exceeding limits returns **HTTP 429**. Generic API-reference intro does not enumerate a full status-code matrix for these three endpoints beyond what each page lists (400/404). **Other status codes (401/403/500): not documented on these pages.**
**Confidence:** high on the DTO definitions as written; the inconsistency is real and worth handling defensively in the model (accept both `error: boolean` and `error: string`).

**Sources:**
- [Get Wallet Balance (WalletV1Alpha2ErrorDTO schema)](https://docs.crossmint.com/api-reference/wallets/get-wallet-balance)
- [Get Wallet By Locator (404 schema)](https://docs.crossmint.com/api-reference/wallets/get-wallet-by-locator)
- [Get NFTs from Wallet (400 example)](https://docs.crossmint.com/api-reference/wallets/get-nfts-from-wallet)
- [Rate Limits (429)](https://docs.crossmint.com/introduction/platform/api-keys/rate-limits)

**Support:** direct evidence + explicit contradiction noted.

---

### 7. API versions in use, and which is current

**Claim:** Path-version segments in active use across the docs:
- **`2025-06-09`** — Wallets: create, **get-by-locator**, **balances**, transactions/signers. The SDK client's stable prefix is `api/2025-06-09/wallets`; it also keeps `api/unstable/wallets` for experimental paths. The **V1 migration guide instructs clients to "Switch to the `2025-06-09` API version"** (server signers require it) → this is the current/recommended version for wallet + balances.
- **`2022-06-09`** — Used by **`.../wallets/{locator}/nfts`** (operationId `wallets.v20220609.nfts.list`) and by legacy minting/ordering endpoints. The NFT-wallet endpoint is still on `2022-06-09` in the reference; there is **no 2025-06-09 NFTs endpoint documented**.
- **`v1-alpha2`** — **not a path version**. It appears only as the error schema name `WalletV1Alpha2ErrorDTO`, reused by the 2025-06-09 endpoints. `api/unstable/...` is the SDK's unstable prefix.
**Implication for the model:** a single app will mix `2025-06-09` (wallet/balances) and `2022-06-09` (NFTs) in one integration. Keep the version per-capability, not global.
**Confidence:** high.

**Sources:**
- [Migrate to V1 ("Switch to the 2025-06-09 API version"; "REST API changes in V1 are additive — no breaking changes to existing endpoints")](https://docs.crossmint.com/wallets/guides/migrate-to-v1)
- OpenAPI `paths` keys on the three endpoint pages (GET /2025-06-09/wallets/{walletLocator}, .../balances; GET /2022-06-09/wallets/{locator}/nfts).
- SDK client.ts: `apiPrefix = "api/2025-06-09/wallets"; unstableApiPrefix = "api/unstable/wallets"` — [crossmint-sdk packages/wallets/src/api/client.ts](https://github.com/Crossmint/crossmint-sdk/blob/main/packages/wallets/src/api/client.ts)

**Support:** direct evidence.

---

## Contradictions / caveats

1. **Balances response shape: array vs object.** The official `get-wallet-balance` OpenAPI returns an **array** of per-token objects with `chains` breakdown. The REST-quickstart "Sample Response" returns a different **object** `{ nativeToken, tokens }` with a `balanceUSD` field and `balance` (not `amount`/`rawAmount`). → The OpenAPI schema is authoritative; the quickstart sample is illustrative/legacy. **Do not code to `balanceUSD`** unless confirmed against a live response.
2. **Error `error` field type.** `WalletV1Alpha2ErrorDTO` has `error: true` (boolean); the NFT page's 400 example has `error: "<string>"`. Handle both.
3. **USD value for balances.** Not in the 2025-06-09 schema; the only USD figure in the docs is the quickstart's non-schema `balanceUSD`. If the app needs USD, it is **not documented as available** from the balances endpoint → likely must be priced client-side or via another API.
4. **External-address support for `GET /wallets/{locator}`.** Not documented whether arbitrary EOAs resolve; balances/NFTs are address-keyed and appear to support any address, but this is partly inference (see below).

## Researcher inference (labeled)

- **Inference:** Because `wallets:balance.read` = "Get the balance of a specific wallet **address**" and `wallets:nfts.read` = "Fetch the NFTs owned by a specific wallet **address**", and the NFT locator explicitly takes `<chain>:<address>` "for a provided wallet address", I infer the **balances and NFTs endpoints work for any external EVM address** without the wallet being Crossmint-created. This is grounded in doc wording but **not stated as an explicit guarantee**; validate with a live call to a known external address.
- **Inference:** For a vendor-agnostic model, skip `GET /wallets/{locator}` for external EOAs (it's the Crossmint wallet-record read) and build the token view from `/balances` and the NFT view from `/{chain}:{address}/nfts`.

## Missing evidence / not documented

- Max `perPage` / total-result cap for the NFTs endpoint — **not documented**.
- Whether `GET /wallets/{rawAddress}` returns a 200 record for a never-seen external EOA (vs 404) — **not documented**.
- Whether `/balances` returns data for an address that Crossmint has never indexed — **not documented** (schema allows `<walletAddress>` locator; behavior for unknown addresses unverified).
- Full HTTP status-code matrix (401/403/500 and body shapes) for these endpoints — **not documented** on the endpoint pages.
- Exact wording of the balances page `alpha-api-note` snippet (possible alpha/beta status marker) — **not captured**; verify.
- Per-request body limit and whether `chains` has a max count on balances — **not documented**.
- Whether an aggregate "all my tokens across chains" endpoint exists (vs. one `tokens` query per address) — the balances call is a single request with `tokens` + `chains` (multi-chain in one call); no separate cross-wallet aggregation endpoint found.

## Sources

**Kept (primary, docs.crossmint.com):**
- Get Wallet By Locator — https://docs.crossmint.com/api-reference/wallets/get-wallet-by-locator
- Get Wallet Balance — https://docs.crossmint.com/api-reference/wallets/get-wallet-balance
- Get NFTs from Wallet — https://docs.crossmint.com/api-reference/wallets/get-nfts-from-wallet
- Wallet Locators — https://docs.crossmint.com/wallets/concepts/wallet-locators
- REST API quickstart — https://docs.crossmint.com/wallets/quickstarts/restapi
- Check Balances guide — https://docs.crossmint.com/wallets/guides/check-balances
- Migrate to V1 — https://docs.crossmint.com/wallets/guides/migrate-to-v1
- Staging vs Production — https://docs.crossmint.com/introduction/platform/staging-vs-production
- API keys overview — https://docs.crossmint.com/introduction/platform/api-keys
- Scopes — https://docs.crossmint.com/introduction/platform/api-keys/scopes
- Rate Limits — https://docs.crossmint.com/introduction/platform/api-keys/rate-limits
- Supported Chains — https://docs.crossmint.com/introduction/supported-chains
- API Reference Introduction — https://docs.crossmint.com/api-reference/introduction

**Corroborating (secondary, GitHub):**
- Crossmint SDK wallets client.ts (confirms `api/2025-06-09/wallets` prefix, `unstable` prefix, balances query params) — https://github.com/Crossmint/crossmint-sdk/blob/main/packages/wallets/src/api/client.ts

**Rejected/deprioritized:**
- `crossmint.mintlify.app/*` mirrors — same content as docs.crossmint.com; used canonical domain.
- SDK type-reference `.d.ts` CDN files — no extra facts beyond primary docs for this scope.

## Next steps

1. **Live-verify external-address behavior**: call `/api/2025-06-09/wallets/<0xAddress>/balances?tokens=eth,usdc&chains=ethereum,base` and `/api/2022-06-09/wallets/ethereum:<0xAddress>/nfts?page=1&perPage=50` with a server key against a known active EOA; capture real JSON (esp. whether `GET /wallets/{address}` 404s for untracked EOAs, and whether a USD field actually appears).
2. **Pin the `alpha-api-note`** on the balances page and confirm production-stability of the 2025-06-09 balances schema.
3. **Discover the token list**: there is no documented "list all tokens held" call — `/balances` requires explicit `tokens`. Decide how the app enumerates ERC-20s for an external wallet (may need a separate Crossmint contract/token API or per-chain enumeration); confirm via a follow-up search on Crossmint token-listing endpoints if required by the model.

---

```acceptance-report
{
  "criteriaSatisfied": [
    {
      "id": "criterion-1",
      "status": "satisfied",
      "evidence": "Delivered a concise sourced brief covering all 6 requested fact areas (endpoints+paths+params+pagination+limits, external-address scope, chain IDs/env selection, full JSON response shapes with real example per endpoint, auth/keys/scopes/rate-limits/error body+status codes, and API versions) with per-fact source URLs; contradictions, inferences, and not-documented items explicitly marked. Residual risks listed."
    }
  ],
  "changedFiles": [
    "/Users/franfernandez/.pi/agent/sessions/--Users-franfernandez-Development-Personal-opensea-pontus--/subagent-artifacts/outputs/b375454e-8aed-4a6f-8624-e95f286b0397/docs/research/crossmint-api.md"
  ],
  "testsAddedOrUpdated": [],
  "commandsRun": [
    {
      "command": "web_search + fetch_content + get_search_content + source_check on docs.crossmint.com",
      "result": "passed",
      "summary": "Fetched OpenAPI-backed Markdown pages for wallet/balance/NFT endpoints plus auth, scopes, rate-limit, chains, and V1-migration docs; one real example JSON captured per endpoint."
    }
  ],
  "validationOutput": [
    "Wallet+balances = /api/2025-06-09/... ; NFTs = /api/2022-06-09/wallets/{locator}/nfts (from OpenAPI paths).",
    "balances schema: array of {symbol,name,decimals,amount,rawAmount,chains{...}}; NO USD field.",
    "NFT schema: array of {chain,locator,contractAddress?,tokenId?,tokenStandard,metadata{name,description,image,animation_url,attributes},isSpam?,subscription?}; page/perPage pagination.",
    "error DTO WalletV1Alpha2ErrorDTO = {error:true,message,code?}; NFT 400 example shows error as string (contradiction noted).",
    "rate limits GET 360/min, others 120/min, 429 on exceed; X-API-KEY header; ck_/sk_ staging/production."
  ],
  "residualRisks": [
    "External (non-Crossmint-created) EOA support for GET /wallets/{address} is NOT explicitly documented; balances/NFTs address-keying is strong evidence but partly inference — live verification needed.",
    "Max perPage / result cap on NFTs endpoint is not documented.",
    "Balances page carries an alpha-api-note snippet whose wording was not captured; endpoint stability unconfirmed.",
    "No documented 'list all tokens for a wallet' endpoint — /balances requires an explicit tokens list, so app-side token enumeration may need another API (open question).",
    "Quickstart shows a schema-divergent balance object with balanceUSD; contradicts the authoritative OpenAPI array — do not implement to the quickstart shape.",
    "source_check returned 'unclear' (automated semantic assessment unavailable); external-address claim rests on manual reading of scope descriptions + OpenAPI locator formats."
  ],
  "noStagedFiles": true,
  "diffSummary": "New research markdown file written to the authoritative output path; no other files touched.",
  "reviewFindings": [
    "no blockers"
  ],
  "manualNotes": "All facts sourced to docs.crossmint.com primary pages (OpenAPI Markdown exports). Contradictions (balances array-vs-object sample; error boolean-vs-string) are flagged, not silently resolved. Primary open item for the vendor-agnostic model: confirm the 2022-06-09 vs 2025-06-09 split is acceptable, and verify live behavior for arbitrary external EVM addresses and USD availability, since neither is explicitly guaranteed by the docs."
}
```
