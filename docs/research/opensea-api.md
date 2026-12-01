# OpenSea API v2 — Research Brief for a Wallet Domain Model

> **Live verification (2026-12-01, real API key, the three sample wallets).** These results override the doc-only findings below.
> - Native ETH **is** returned by `/api/v2/account/{address}/tokens` as a row with `address: 0x0000000000000000000000000000000000000000`, `symbol: ETH`. The small wallet returns exactly that one row.
> - vitalik.eth `/tokens?limit=100` returns 100 rows and a non-null `next`, so token balances paginate.
> - The empty wallet returns `{"token_balances": [], "next": null}` with HTTP 200.
> - `token_standard` is lowercase in real payloads (`erc721`), not `ERC-721`.
> - NFT and token images can be SVG (`raw2.seadn.io/...svg`).
> - Invalid address `0x123` → HTTP 400 `{"errors":["Unrecognized address 0x123"]}`. ENS `vitalik.eth` → the same 400. The NFT and token endpoints do not resolve ENS.
> - Rate limit headers on this key: `x-ratelimit-limit: 120` per window.
> - Caching headers: `/tokens` → `cache-control: public, max-age=60, stale-while-revalidate=30`; `/nfts` → `public, max-age=300, stale-while-revalidate=60`; 400 errors → `no-store`. Responses carry no `ETag`. Cloudflare sits in front (`cf-cache-status`).

**Scope:** EVM wallet address → fungible tokens + NFTs across Ethereum, Polygon, Base, Arbitrum, Optimism.
**Source policy:** primary sources only (`docs.opensea.io`, OpenAPI definitions embedded in those pages). Each fact carries its source URL. Items the docs do not state are marked **not documented**.

> **Important sourcing note on "real example responses":** The OpenSea v2 reference pages publish each endpoint as an **OpenAPI 3.1 definition**. These definitions contain **per-field `example` values inside the schemas**, but they do **not** contain a complete assembled response body for the NFT-assets or token-balances endpoints. I therefore reproduce the schema field-by-field with its documented `example`, and reconstruct a single illustrative object **only** from those documented field examples (clearly labeled as assembled-from-examples, not a verbatim server payload). Where the docs genuinely lack a full sample, I say so.

**Base URL (all endpoints):** `https://api.opensea.io` — from the `servers` block of every endpoint's OpenAPI definition.
[Get NFTs by account](https://docs.opensea.io/reference/get_nfts_by_account), [Get token balances by account](https://docs.opensea.io/reference/get_token_balances_by_account)

---

## 1. Endpoints that list NFTs by account

### 1a. GET `/api/v2/chain/{chain}/account/{address}/nfts`
Source: [https://docs.opensea.io/reference/get_nfts_by_account](https://docs.opensea.io/reference/get_nfts_by_account) (OpenAPI `operationId: get_nfts_by_account`, tag "NFT Endpoints").

Description (verbatim): *"Get all NFTs owned by a specific account on a blockchain, with optional collection filtering. Each NFT includes the quantity the account holds, which can exceed 1 for ERC-1155."*

**Parameters (verbatim from OpenAPI `parameters`):**

| Name | In | Required | Type / default | Notes (from doc) |
|---|---|---|---|---|
| `address` | path | **true** | string | "Account address" |
| `chain` | path | **true** | `ChainIdentifier` (default `ethereum`, example `ethereum`) | "The blockchain on which to filter the results" |
| `collection` | query | false | string | optional collection filter |
| `include_auto_hidden` | query | false | boolean, default `false` | "Include NFTs that were hidden automatically because a third party minted or sent them to this account. NFTs the account holder hid themselves are not returned, and this does not surface NFTs removed for policy violations." |
| `limit` | query | false | integer int32, default/example `20`, **minimum 1, maximum 200** | "Number of items to return per page" |
| `next` | query | false | string | pagination cursor (request side) |

- **Chain identifiers** (enum `ChainIdentifier`, verbatim): `base`, `ethereum`, `zora`, `arbitrum`, `sei`, `avalanche`, `polygon`, `optimism`, `ape_chain`, `flow`, `soneium`, `ronin`, `bera_chain`, `solana`, `shape`, `unichain`, `gunzilla`, `abstract`, `animechain`, `hyperevm`, `somnia`, `monad`, `hyperliquid`, `megaeth`, `ink`, `robinhood`.
  - **All five target chains are supported by slug:** `ethereum`, `polygon`, `base`, `arbitrum`, `optimism`. Default is `ethereum`.
- **Pagination cursor name:** request query param is `next`; the response carries the next-page cursor in a top-level field also named `next`. (Both literally `next` in the spec.)
- **Page size limit:** `limit` max = **200**, default = 20, min = 1.
- **One call per chain or all chains?** → **One call per chain.** `chain` is a **required path parameter** and there is no multi-chain array on this endpoint. To cover the 5 chains you must issue 5 separate requests. (Researcher observation: this is the opposite of the token-balances endpoint, which takes a `chains` array.)
- **Response wrapper:** `AccountNftListResponse` = `{ next: string|null, nfts: AccountNft[] }` (required field: `nfts`).

---

## 2. Fungible token balances and native ETH balance

### 2a. GET `/api/v2/account/{address}/tokens` — fungible (ERC-20) balances
Source: [https://docs.opensea.io/reference/get_token_balances_by_account](https://docs.opensea.io/reference/get_token_balances_by_account) (OpenAPI `operationId: get_token_balances_by_account`, tag "Token Endpoints").

Description (verbatim): *"Get fungible token balances for a wallet. Returns each balance as `quantity` in display units and `quantity_raw` in the token's smallest unit, plus its USD value and token metadata."*

**Parameters (verbatim):**

| Name | In | Required | Type / default | Notes |
|---|---|---|---|---|
| `address` | path | **true** | string, example `0xd8dA6BF26964aF9D7eEd9e03E53415D37aA96045` | "Wallet address" |
| `limit` | query | false | integer int32, default/example `20` | "Number of results to return (default: 20, max: 100)" |
| `chains` | query | false | array of `ChainIdentifier`, example `ethereum` | "Filter by blockchain(s)" |
| `sort_by` | query | false | string enum, default/example `usd_value` | enum: `usd_value`, `market_cap`, `one_day_volume`, `price`, `one_day_price_change`, `seven_day_price_change` |
| `sort_direction` | query | false | string enum, default/example `desc` | enum: `asc`, `desc` |
| `disable_spam_filtering` | query | false | boolean, default `false` | Disables heuristic spam filtering; surfaced tokens carry a `status` field. Trust/safety-flagged tokens stay filtered. |
| `cursor` | query | false | string | "Pagination cursor for next page" |

- **Page size limit:** default 20, **max 100** (the spec field says `"default": 20`; the description text and third-party summaries state max 100).
- **Pagination cursor name:** **asymmetric** — the **request** param is named `cursor`, but the **response** field that carries the next-page token is named `next`. (Both are literal names in the spec: `TokenBalancePaginatedResponse.next` = "Cursor for the next page of results".) ⚠️ Domain-model note: do not assume `cursor`/`next` symmetry across OpenSea endpoints; the NFT endpoint uses `next` on both sides, the token endpoint uses `cursor` (request) / `next` (response).
- **One call per chain or all chains?** → **All chains in one call is supported.** `chains` is a query **array**; omit it to query all chains, or pass multiple. This is the recommended pattern for a 5-chain portfolio — one request for fungibles vs. five requests for NFTs.
- **Response wrapper:** `TokenBalancePaginatedResponse` = `{ next: string|null, token_balances: TokenBalanceResponse[] }` (required: `token_balances`).

### 2b. Native ETH balance — **NOT DOCUMENTED as a dedicated field/endpoint**
- The token-balances endpoint returns `token_balances[]`, and each item requires an `address` described as *"The contract address of the token"*. There is **no documented field** for native (non-contract) currency (ETH / MATIC / etc.) and **no documented separate endpoint** returning a native coin balance for an account.
- The account profile (`/api/v2/accounts/{address_or_username}`) and identifier-resolve (`/api/v2/accounts/resolve/{identifier}`) endpoints do **not** return any balances (schemas verified — profile returns bio/social/ENS/wallets only). [Get account](https://docs.opensea.io/reference/get_account), [Resolve account](https://docs.opensea.io/reference/resolve_account)
- **Plainly:** OpenSea v2 does **not** document a native-ETH (or native coin) balance. To show native balances you must source them elsewhere (e.g. a JSON-RPC `eth_getBalance`, or another provider). **This is a functional gap for the wallet app** and should be flagged in the domain model as needing a non-OpenSea source.
- Whether a native-currency entry (e.g. wrapped ETH, or a synthetic native row) appears in `token_balances` for real wallets is **not documented**; treat as unverified.

---

## 3. Response JSON shapes (verbatim from the OpenAPI schemas)

### 3a. `AccountNft` (element of `AccountNftListResponse.nfts`)
Source: [https://docs.opensea.io/reference/get_nfts_by_account](https://docs.opensea.io/reference/get_nfts_by_account)

```jsonc
{
  "collection": "string",              // REQUIRED
  "contract": "string",                // REQUIRED
  "decimals": "integer|null",          // int32
  "description": "string|null",
  "display_animation_url": "string|null",
  "display_image_url": "string|null",
  "estimated_value_usd": "number|null",// double
  "identifier": "string",              // REQUIRED — the token id
  "image_url": "string|null",
  "is_disabled": "boolean",            // REQUIRED
  "is_nsfw": "boolean",                // REQUIRED
  "metadata_url": "string|null",
  "name": "string|null",
  "opensea_url": "string",             // REQUIRED
  "original_animation_url": "string|null",
  "original_image_url": "string|null",
  "quantity": 0,                       // REQUIRED, int32 — "Units of this NFT the account holds, in raw base units. Always 1 for ERC-721. Capped at 2147483647; read quantity_string for the exact value."
  "quantity_string": "string",         // REQUIRED — "Exact units held, as a decimal string."
  "token_standard": "string",          // REQUIRED (e.g. ERC-721 / ERC-1155)
  "traits": [ Trait ],                 // REQUIRED (array)
  "updated_at": "string"               // REQUIRED
}
```
- **Required fields (verbatim list):** `collection`, `contract`, `identifier`, `is_disabled`, `is_nsfw`, `opensea_url`, `quantity`, `quantity_string`, `token_standard`, `traits`, `updated_at`.
- **`Trait` object** (verbatim): `{ display_type?: string|null, max_value?: string|null, trait_type: string, value: any }`; required = `trait_type`, `value`.
- **All requested fields are present** in the schema: identifier ✓, collection ✓, contract ✓, token_standard ✓, name ✓, description ✓, image_url ✓, display_image_url ✓, display_animation_url ✓, metadata_url ✓, is_disabled ✓, is_nsfw ✓, updated_at ✓. (Additional useful fields exist: `opensea_url`, `original_image_url`, `original_animation_url`, `estimated_value_usd`, `decimals`, `quantity`/`quantity_string`, `traits`.)
- **Full sample response body:** **not published** by the docs. Only the per-field schema above (no field-level `example` values are attached to `AccountNft` properties).

### 3b. `TokenBalanceResponse` (element of `token_balances`)
Source: [https://docs.opensea.io/reference/get_token_balances_by_account](https://docs.opensea.io/reference/get_token_balances_by_account)

```jsonc
{
  "address": "0xa0b86991c6218b36c1d19d4a2e9eb0ce3606eb48", // REQUIRED — "The contract address of the token"
  "base_token_liquidity_usd": "125000.5",   // string|null
  "chain": "ethereum",                      // REQUIRED — "The blockchain the token is on"
  "decimals": 6,                            // REQUIRED, int32 — "Number of decimal places"
  "image_url": "string|null",               // "URL of the token's image" (this is the logo)
  "name": "USDC",                           // REQUIRED — display name
  "opensea_url": "string",                  // REQUIRED — URL to token page on OpenSea
  "quantity": "1.5",                        // REQUIRED — string, "Token balance in display units (divided by 10^decimals), not raw/wei"
  "quantity_raw": "1500000",                // string — "Exact token balance in the token's smallest unit, encoded as a decimal integer string"
  "quote_token_liquidity_usd": "125000.5",  // string|null
  "status": "OK",                           // enum, default "OK": OK | WARNING | SPAM | LOW_LIQUIDITY | LOW_VALUE
  "symbol": "USDC",                         // REQUIRED — ticker symbol
  "usd_price": "1.0",                       // REQUIRED — string, "Current price in USD"
  "usd_value": "3518.51835185"              // REQUIRED — string, "Total USD value of the balance (quantity * usd_price)"
}
```
- **Required fields (verbatim list):** `address`, `chain`, `decimals`, `name`, `opensea_url`, `quantity`, `symbol`, `usd_price`, `usd_value`.
- **Requested coverage:** symbol ✓, decimals ✓, quantity ✓ (**string**, display units), `quantity_raw` ✓ (string, raw smallest unit), usd price ✓ (`usd_price` string; also `usd_value`), logo ✓ (`image_url`).
- **Full sample response body:** **not published** as a single object; the values above are the **documented per-field `example`s** from the schema. (Note: `quantity`/`usd_price`/`usd_value`/`quantity_raw` examples are illustrative field values, not one internally-consistent record — e.g. `"1.5"` × `"1.0"` ≠ `"3518.51835185"`. Do not treat them as a real coupled payload.)
- **Assembled illustrative single item (built ONLY from documented field examples above — NOT a verbatim server response):**
```json
{
  "address": "0xa0b86991c6218b36c1d19d4a2e9eb0ce3606eb48",
  "chain": "ethereum",
  "name": "USDC",
  "symbol": "USDC",
  "decimals": 6,
  "quantity": "1.5",
  "quantity_raw": "1500000",
  "usd_price": "1.0",
  "usd_value": "3518.51835185",
  "status": "OK",
  "opensea_url": "https://opensea.io/...",
  "image_url": null,
  "base_token_liquidity_usd": "125000.5",
  "quote_token_liquidity_usd": "125000.5"
}
```

---

## 4. Authentication, rate limits, and errors

### 4a. Auth header name
- OpenAPI security scheme `ApiKeyAuth` (verbatim): `"type": "apiKey"`, `"name": "x-api-key"`, `"in": "header"`.
- The prose pages use the uppercase form: *"Use the returned key in the `X-API-KEY` header on all subsequent requests"* and *"include it in the headers of your request in the `X-API-KEY` field."* HTTP header names are case-insensitive; the canonical schema name is `x-api-key`, prose uses `X-API-KEY`.
- Sources: securitySchemes block on every reference page; [API keys](https://docs.opensea.io/reference/api-keys); [Authentication](https://docs.opensea.io/reference/auth) (`| API key | X-API-KEY | REST and MCP access and quota |`).
- Public REST requests need only the API key. Wallet-scoped requests additionally need a wallet JWT in `Authorization: Bearer <token>`. [Authentication](https://docs.opensea.io/reference/auth)

### 4b. Rate limits
Source: [https://docs.opensea.io/reference/api-keys](https://docs.opensea.io/reference/api-keys), [https://docs.opensea.io/reference/auth](https://docs.opensea.io/reference/auth)
- Algorithm (verbatim): *"OpenSea uses a **token bucket** algorithm. Your API key has a bucket of request tokens that refills over a fixed time window. Each request consumes one token. When the bucket is empty, the API returns `429 Too Many Requests` until tokens replenish."*
- *"All API keys under the same account share a single rate limit bucket. Creating multiple API keys will not increase your overall rate limit."*
- Rate-limit headers on **all authenticated responses**:
  | Header | Meaning |
  |---|---|
  | `X-RateLimit-Limit` | Max requests in current window |
  | `X-RateLimit-Remaining` | Requests remaining |
  | `X-RateLimit-Reset` | Unix epoch **seconds** when window resets |
  | `Retry-After` | On `429` responses only — seconds to wait before retrying |
- Free "instant agent" key documented limits (from `POST /api/v2/auth/keys` response example): `rate_limits: { "read": "600/h", "write": "30/h", "fulfillment": "5/m" }`. Free-tier keys **expire after 7 days**. The docs explicitly advise: *"Read those [headers] rather than hardcoding numbers"* — per-endpoint-group metering may be tighter than the headline read rate.
- Docs recommend batching: `/api/v2/tokens/batch`, `/api/v2/nfts/batch`, `/api/v2/collections/batch`.
- **Specific requests-per-second figure for a paid/full key:** **not documented** as a fixed number (only the token-bucket model + headers are given).

### 4c. Error body shape
- Error schema `V1ErrorWrapper` (verbatim, same on all endpoints):
```json
{
  "code": "MINTER_NOT_ELIGIBLE",   // optional string — "Stable machine-readable error code, on the errors that have one. Branch on it rather than on the message text, which may change."
  "errors": ["string"]             // REQUIRED array of strings
}
```
- Required field list (verbatim): `["errors"]`. `code` is present only on errors that carry one.
- Source: `V1ErrorWrapper` component on [get_nfts_by_account](https://docs.opensea.io/reference/get_nfts_by_account), [get_token_balances_by_account](https://docs.opensea.io/reference/get_token_balances_by_account), [resolve_account](https://docs.opensea.io/reference/resolve_account).
- The `opensea-cli` changelog confirms error bodies of the form `{"errors": [...]}` (SDK joins them into a message, keeps raw body under `response_body`).

### 4d. Status codes (from the OpenAPI `responses` blocks)
Both `get_nfts_by_account` and `get_token_balances_by_account` declare the identical set:

| Status | Doc label | Body | Notes |
|---|---|---|---|
| **400** | `BadRequest` — *"For error reasons, review the response data."* | `V1ErrorWrapper` | The **invalid-address** case. A concrete message string (e.g. `"invalid address"`) is **not documented** — the schema only guarantees `{ errors: [...], code? }`. |
| **401** | `Unauthorized` | `V1ErrorWrapper` | Missing/invalid API key. Auth page: *"Supply or replace the API key, or refresh an expired wallet JWT once."* |
| **403** | `Forbidden` | `V1ErrorWrapper` | Auth page: *"Request a PAT or OAuth token with the missing scope; do not retry unchanged credentials."* |
| **404** | `NotFound` / `Not Found` | `V1ErrorWrapper` | *"Resource not found."* |
| **409** | `Conflict` | `V1ErrorWrapper` | Declared on both endpoints (no message text documented). |
| **429** | Rate limited | (rate-limit body; `Retry-After` header present) | **Not listed in the per-endpoint OpenAPI `responses` block**, but explicitly documented on the API-keys/auth pages: empty bucket → `429 Too Many Requests`, includes `Retry-After`. |
| **500** | `InternalError` — *"Internal server error. Please open a support ticket…"* | (no schema body) | |

- **400 invalid address** exact behavior: the endpoint **declares 400 → `V1ErrorWrapper`**, but the docs **do not publish a literal example message body** for a malformed address. **not documented** (exact string).

---

## 5. Amount representation & ENS handling

### 5a. Amount representation (critical for a wallet ledger)
- **NFT quantity** (`AccountNft`): `quantity` is `int32` in **raw base units** and is **capped at 2,147,483,647**; *"Always 1 for ERC-721."* The docs explicitly say *"read `quantity_string` for the exact value"* — `quantity_string` is a **decimal string** carrying the exact, uncapped count. → **Model NFT holdings using `quantity_string`** (string) as the source of truth; `quantity` is the lossy int.
- **Fungible token balance** (`TokenBalanceResponse`) provides **both**:
  - `quantity` — **string**, in **display units** (human decimal, already divided by 10^decimals; verbatim *"not raw/wei"*). Example `"1.5"`.
  - `quantity_raw` — **string**, the **exact raw integer** in the token's smallest unit, *"encoded as a decimal integer string"*. Example `"1500000"` (with `decimals: 6`).
  - `decimals` — `int32` number (e.g. `6`), required.
  - Prices/values: `usd_price`, `usd_value`, `base_token_liquidity_usd`, `quote_token_liquidity_usd` are all **strings** (even though semantically numeric). ⚠️ Domain-model note: **all monetary/quantity fields come back as strings, not JSON numbers** — parse as arbitrary-precision decimal, not float.
- **Recommended domain representation:** store balance as `{ raw: string (quantity_raw), decimals: int, display: string (quantity) }`; compute/round from `raw` + `decimals`, never from the float-ish `display`/`usd_value` strings.
- Sources: field descriptions verbatim on [get_nfts_by_account](https://docs.opensea.io/reference/get_nfts_by_account) and [get_token_balances_by_account](https://docs.opensea.io/reference/get_token_balances_by_account).

### 5b. ENS handling
- **NFT and token-balance endpoints take a raw `address` path param** typed as a plain `string` ("Account address" / "Wallet address"). The docs do **not** state that these two endpoints accept an ENS name in place of an address → **ENS acceptance on the balance endpoints: not documented** (assume EVM hex address required).
- **Dedicated ENS resolution endpoint:** GET `/api/v2/accounts/resolve/{identifier}`.
  - Description (verbatim): *"Resolve an ENS name (e.g. vitalik.eth), OpenSea username, or wallet address to canonical account info including address, username, and ENS name. The ENS path performs both forward resolution (name → address) and reverse lookup (address → canonical primary name)."*
  - `identifier`: string, maxLength 256, minLength 0, example `vitalik.eth`.
  - Response `AccountResolveResponse`: `{ address: string (REQUIRED, example 0xd8dA6BF26964aF9D7eEd9e03E53415D37aA96045), ens_name: string|null (example vitalik.eth), username: string|null }`.
  - Note: the `get_account` doc's sibling behavior is that `counterparty_address`-style fields elsewhere take **only an address** and answer a username with `400 "Invalid counterparty address"`; the CLI resolves via `/api/v2/accounts/resolve` first. (from [opensea-cli docs](https://github.com/ProjectOpenSea/opensea-cli/blob/master/docs/cli-reference.md) — secondary, not the API reference.)
  - Source: [https://docs.opensea.io/reference/resolve_account](https://docs.opensea.io/reference/resolve_account)
- **Practical pattern for the app:** user enters `vitalik.eth` → call `resolve` → use returned `address` → then call the per-chain NFT endpoints and the single multi-chain token endpoint with that hex address. The account **profile** endpoint (`/api/v2/accounts/{address_or_username}`) also returns an `ens_name` field (reverse lookup, for display), but that is separate from balances.

---

## Contradictions / nuances worth flagging
- **Auth header casing:** schema says `x-api-key`; prose says `X-API-KEY`. Same header (HTTP case-insensitive) — just pick one constant. **Not a real contradiction.**
- **Pagination cursor naming differs per endpoint:** NFT uses `next` for both request and response; tokens use `cursor` for request but `next` for response. Verified directly from the two OpenAPI blocks. This is a real asymmetry to encode in the domain model.
- **`429` not in per-endpoint OpenAPI `responses`,** but explicitly documented on the API-keys/auth pages. Treat `429` as a live, expected status despite its absence from the endpoint schema's response map.
- **Multi-chain semantics differ:** NFT = one call **per chain** (required path `chain`); tokens = **all chains in one call** (optional `chains` array). Directly relevant to orchestration/fan-out design.
- **`limit` maxima differ:** NFT max **200**; token max **100**.

## Missing evidence / not documented
- **Native ETH (or native coin) balance** — no endpoint or field documented. Must be sourced outside OpenSea v2.
- **Full verbatim response bodies** for `get_nfts_by_account` and `get_token_balances_by_account` — docs publish OpenAPI schemas with per-field examples only; no complete sample JSON payload. The assembled objects above are built strictly from documented field examples.
- **Exact error `message` strings** for 400 invalid-address, 404, 429 — only the `V1ErrorWrapper` shape (`{ errors: [...], code? }`) is documented; literal server messages not given.
- **Concrete paid/full-key rate limit (req/s or /h)** — not published as a number; only the token-bucket model + response headers.
- **Whether the balance endpoints accept ENS directly** — not documented (only `resolve` and the profile endpoint explicitly handle ENS/usernames).

## Sources (primary, kept)
- [Get NFTs by account (OpenAPI)](https://docs.opensea.io/reference/get_nfts_by_account) — NFT-by-account path, params, `ChainIdentifier`, `AccountNft` schema, auth scheme, error responses.
- [Get token balances by account (OpenAPI)](https://docs.opensea.io/reference/get_token_balances_by_account) — token path, `chains` array, `cursor`/`next`, `TokenBalanceResponse` schema (quantity/quantity_raw/usd_*).
- [API keys](https://docs.opensea.io/reference/api-keys) — `X-API-KEY` header, token-bucket rate limits, `X-RateLimit-*` + `Retry-After`, free-tier rates, batching guidance.
- [Authentication](https://docs.opensea.io/reference/auth) — credential matrix, 401/403/429 error table.
- [Resolve an account identifier (OpenAPI)](https://docs.opensea.io/reference/resolve_account) — ENS/username/address resolution, `AccountResolveResponse`.
- [Get an OpenSea account profile (OpenAPI)](https://docs.opensea.io/reference/get_account) — confirms profile endpoint carries no balances; has `ens_name`.

## Next steps
1. Confirm native-ETH balance source (JSON-RPC `eth_getBalance` per chain, or another vendor) — OpenSea v2 won't provide it.
2. Optionally hit the live endpoints (free instant key via `POST /api/v2/auth/keys`) to capture **real** response bodies for the NFT and token endpoints, since the docs only give schemas — this would close the "no verbatim sample" gap and reveal whether native/wrapped-ETH rows appear in `token_balances`.
3. Check `/api/v2/tokens/batch` and `/api/v2/nfts/batch` shapes if you later need batched metadata enrichment.
