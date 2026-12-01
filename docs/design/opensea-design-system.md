# OpenSea mobile design system: reference for the Compose Multiplatform rebuild

Source: Mobbin (read-only). OpenSea **iOS** is on Mobbin. I found **no Android** entry; the iOS query results contained only `platform: ios` and `web`.
Images are saved in the repo at `docs/design/mobbin/`. iOS captures are 1179×2676 (@3x, 393pt wide). Web captures are 1920×1320.

> **Every hex value, size and radius here is an ESTIMATE.** Hex values were sampled from JPEG pixels, so compression and anti-aliasing shift them. Sizes were measured off screenshots. Where a sample agrees with OpenSea's published brand colours (`#2081E2` blue, `#04111D` ink), I say so.

## 0. Key finding: two visual languages

| | iOS app (Mobbin, 2024-25 capture) | Web "OS2" (Mobbin, 2025 capture) |
|---|---|---|
| Theme | **Light only.** I searched for dark-mode screens and found none. | **Dark-first.** Near-black surfaces |
| Accent | `#2081E2` (legacy OpenSea blue) | `#0086FF` (brighter blue) |
| Type | Poppins-style geometric headings with a neutral sans body | Neutral grotesk (Inter-like) with **monospace** numerals and uppercase labels |
| Feel | Rounded cards, soft shadows, airy | Dense, 1px hairline borders, flat |

**Recommendation for Pontus:** use the iOS app for **structure and components** (profile header, tabs, 2-column NFT cards, list rows, search). Use web OS2 for the **dark palette, token-table data styling, chain badges and empty/error states**. Ship light theme = iOS tokens and dark theme = OS2 tokens, with the same component shapes in both.

---

## 1. Reference images → screens (a)–(f)

| Screen | Primary refs (local → Mobbin) | Composition / what to take |
|---|---|---|
| **(a) Wallet search + preset list** | `ios-search-empty-recents.jpg` → [f292c972](https://mobbin.com/screens/f292c972-e9b6-4fba-9e84-5d655174a062) | Pill search field (grey fill, leading magnifier, trailing "Cancel" text button). Below it, a "Recents" H3 with a muted helper line. This is the empty presets/recents layout. |
| | `ios-enter-address-sheet.jpg` → [fb3c974a](https://mobbin.com/screens/fb3c974a-58f9-419f-93ce-362b3aa23995) | **Direct address-input pattern:** bottom sheet titled "Enter ethereum address", a single outlined field (blue focus border, radius ~10), and a full-width blue "Confirm" button above the keyboard. Use it for the paste/enter-wallet entry point. |
| | `ios-search-results-accounts.jpg` → [0a5fbe57](https://mobbin.com/screens/0a5fbe57-da31-4cd5-b06c-52472979026f) | Account rows: 40pt circular avatar + bold name. Segmented underline tabs (Collections / Accounts). **Use this as the preset sample-wallet list row.** |
| | `ios-search-results-collections.jpg` → [2820a6a4](https://mobbin.com/screens/2820a6a4-cc10-49d7-ad15-169873ba2b5f) | Row: square rounded thumbnail, name + verified badge, then a chain glyph · "10K items" · "15.17 ETH" meta line. There is a clear (×) button inside the field. |
| | `ios-search-trending-grid.jpg` → [8d92db69](https://mobbin.com/screens/8d92db69-89f6-4165-930c-32d56f04e997) | Idle search state: 2-column card grid (banner + overlapping logo + name). Alternative "featured wallets" layout. |
| **(b) Wallet overview header** | `ios-profile-collected-grid.jpg` → [95ee1575](https://mobbin.com/screens/95ee1575-7f96-4eb0-9801-3d3ca9a44eed) | Grey banner (~150pt). An ~88pt circular avatar with a 3pt white ring overlaps the banner. Name H1, then ETH glyph + truncated address + copy icon. Circular white share/menu buttons on the banner. Scrollable underline tabs with counts ("Collected 4"). |
| | `web-dark-profile-tokens.jpg` → [4e4e5077](https://mobbin.com/screens/4e4e5077-88bf-4446-8b3e-ce60f63498c0) | Dark header: avatar, `0xdeaf…fb8b`, copy/more icons, mono chips ("JOINED JUN 2023", "DEAF7A"). Stat strip of uppercase mono labels over values (Portfolio value / USD value / NFTs / Tokens). |
| | `web-dark-wallet-panel-tokens.jpg` → [3541fbce](https://mobbin.com/screens/3541fbce-5a6b-488d-ba7b-2c0dad712e79) | **Mobile-width** wallet panel: Crypto / Items tabs, big mono balance "0.0047 ETH" over "$14.55", then a token list. Closest to a phone wallet overview in dark. |
| **(c) Tokens list** | `web-dark-wallet-panel-tokens.jpg` (above) | Row: 32pt round token icon with a **chain badge at the bottom-right corner**. Left column: name, then mono "0.0042 ETH". Right column, right-aligned: "$12.99" over a green/red "+4.7%". **Best match for (c).** |
| | `web-dark-profile-tokens.jpg` (above) | Full table version (held value, qty, price, 1D/7D change, sparkline). Use it for the column semantics and the chain-chip filter list. |
| | `ios-home-owned-list.jpg` → [bf81187d](https://mobbin.com/screens/bf81187d-7ada-4afc-935e-400c86fccb37) | Light-mode row anatomy: 52pt rounded-square thumb, bold name + verified, muted sub-line. Right-aligned bold value "0.48 ETH" over a coloured % change. Filter chips row ("24h ▾", "All chains ▾"). |
| **(d) NFT grid** | `ios-profile-collected-grid.jpg` (above) and `ios-collection-items-grid.jpg` → [91ae0117](https://mobbin.com/screens/91ae0117-2f29-4be8-bba5-bf2d818a67b1) | 2 columns, ~16pt outer margin, ~10pt gutter. White card with a soft shadow, ~10pt radius. Square image (top corners rounded), then token name (bold), collection name + verified badge (regular), then price + heart count. Floating blue "Filter" pill FAB. |
| | `web-dark-profile-nfts-grid.jpg` → [0c403043](https://mobbin.com/screens/0c403043-1d35-4274-a60d-5b8a34d82d0e) | Dark card: `#141414` surface with a hairline border. **Chain badge (ETH glyph in a dark circle) at the top-left of the image.** Then title, collection, and a muted "Not listed"/"Listed $0.32" footer. Selected state = 1–2px blue border + blue count badge. |
| **(e) NFT detail** | `ios-nft-detail-hero.jpg` → [38d42912](https://mobbin.com/screens/38d42912-081b-4608-a104-6a41bbfc4258) | Full-width image with circular back/share/flag buttons. Blue collection link + badge, H1 token name, description with "…more". 4-up stat row (icon / number / label). |
| | `ios-nft-detail-price-owner.jpg` → [c246f3e2](https://mobbin.com/screens/c246f3e2-4e05-475c-9c28-3106613d7b29) | Bordered price card: label "Current Price", H2 "0.148 ETH", muted "$472.75". "Created by / Owned by" rows with avatars and blue links. Underline tabs. |
| | `ios-nft-detail-chain-details.jpg` → [dc236466](https://mobbin.com/screens/dc236466-b5d3-436c-922a-1317913f26b1) | Collapsible sections (H3 + chevron, full-width dividers). Traits list (uppercase label, blue value, % right). Key/value "Details" table: Contract Address (blue, truncated), Token ID, Token Standard, **Chain**, Metadata. |
| | `web-dark-nft-detail.jpg` → [abac9c80](https://mobbin.com/screens/abac9c80-04ac-437f-b97d-50288159ad7c) | Dark version: H1, collection + owner line, **mono tag chips** (ERC721 · ETHEREUM · TOKEN #102). Bordered stat box (uppercase mono labels). Primary blue + secondary outlined buttons. Accordions. Trait cards with tinted count chips (blue/purple). |
| | `web-dark-nft-detail-owned.jpg` → [22a15d9d](https://mobbin.com/screens/22a15d9d-16bb-453d-8a6e-ebf7bd8f40e0) | Owner variant: Buy/Sell segmented toggle, stepper, accordions with leading icon tiles (Traits, Price history, About, Blockchain details). |
| **(f) Empty** | `web-dark-empty-no-results.jpg` → [5f1ea200](https://mobbin.com/screens/5f1ea200-3f67-424c-adb8-7adf6cfde08c) | Centred: 48pt rounded icon tile (`#24242C`) with a "search-off" glyph, H2 "No results found", muted body, secondary button "Clear filters". |
| | `ios-search-empty-recents.jpg`, `ios-profile-logged-out-empty.jpg` → [1b7f6426](https://mobbin.com/screens/1b7f6426-2d81-419d-8f46-ad3b2be7d57e) | Light empty: muted helper text only, or the hero-illustration + H1 + full-width blue CTA + text link pattern. |
| **(f) Loading / skeleton** | `web-dark-empty-over-skeleton.jpg` → [fcfa910b](https://mobbin.com/screens/fcfa910b-1462-4013-9cdb-3436cd2c7f2e) | Skeleton table rows: flat `#18181C` rounded bars (≈8pt tall, 4pt radius) plus a square thumb placeholder. No visible shimmer in the still. |
| | `ios-item-activity-placeholders.jpg` → [b7ed9f89](https://mobbin.com/screens/b7ed9f89-5405-4857-8d28-4d10e4097356) | Light-mode inline placeholders: pale grey rounded bars next to the row title and under the timestamp. This is the light skeleton style. |
| | `web-dark-loading-splash.jpg` → [2847f828](https://mobbin.com/screens/2847f828-cdc4-4907-bdb6-435960e63189) | App-launch loader: logo + thin progress bar + mono status text. Optional. |
| **(f) Error** | `web-dark-error-retry.jpg` → [51741f35](https://mobbin.com/screens/51741f35-5559-49ae-94c5-f5bbe04f8a9c) | Inline error row: leading icon + "Insufficient funds", a red "Error" status pill (red dot + label on a tinted bg), and a small blue "Retry" button. Also a yellow warning pill ("Price changed"). **No full-screen error state was found.** Compose the empty-state layout with a red-tinted icon tile + "Retry". |

Other saved supporting refs: `ios-profile-activity-list.jpg` ([ee34e72f](https://mobbin.com/screens/ee34e72f-a2c3-41ef-9d2f-923c43ddccb5), list rows with dropdown chips), `ios-filter-sheet-chips.jpg` ([7aa8c22c](https://mobbin.com/screens/7aa8c22c-784f-460c-9fae-b2d8048a6aec), bottom sheet, selectable chips, full-width primary button), `ios-profile-created-sparse.jpg` ([e16916ad](https://mobbin.com/screens/e16916ad-95d9-4594-845c-e1e15f5ab083), single-item grid).


---

## 2. Color tokens (estimates)

### Light (from the iOS app)
| Token | Hex (est.) | Evidence |
|---|---|---|
| `primary` / accent | **#2081E2** | Sampled #2080E2 on the Filter FAB, Apply and Log in buttons, and the logo. Matches the legacy brand blue. |
| `onPrimary` | #FFFFFF | Button labels |
| `background` | #FFFFFF | Page |
| `surface` (card) | #FBFDFE | NFT card body (sampled #FBFDFE) |
| `surfaceVariant` (field / chip fill) | #F5F5F5 | Search field (sampled #F4F4F4–#F5F5F5) |
| `selectedChipBg` | #F3FAFE | Selected filter chip (sampled), with blue text |
| `banner` placeholder | #CFD2D5 | Profile banner without an image |
| `outline` / hairline | #E5E8EB | Chip border (sampled #E4E8E8–#E6E8E9). Matches legacy OpenSea border. |
| `cardShadow` edge | #F2F2F2 | Soft 1–2pt shadow ring around cards |
| `textPrimary` | **#04111D** | Darkest/most-saturated text samples were navy-black (#03142A). Matches the legacy ink. |
| `textSecondary` | #545D66 | Inactive tabs and column headers (sampled #4E5961–#50555C) |
| `textTertiary` / inactive icon | #8A939B | Tab-bar inactive icons (sampled #82888C–#8A959D) |
| `link` | #2081E2 | Collection names, "Owned by fdc7ee", contract address |
| `verified` | #2081E2 (badge) | Blue rosette with a white check |
| `positive` | #34C77B | Green % change. Visual estimate; the sample was too thin to read. Web sample was #3FBF82. |
| `negative` | #EB5757 | Red % change and countdown (sampled #FA4451–#FB3A59) |
| `scrim` | #000000 @ ~50% | Behind dialogs and sheets |
| `skeleton` | #EEF0F2 | Visual estimate from the item-activity placeholders |
| `tabBarBg` | #F7F7F7 | Translucent bottom bar |

### Dark (from web OS2)
| Token | Hex (est.) | Evidence |
|---|---|---|
| `primary` / accent | **#0086FF** | Buy now, Create, Retry, selected badge (sampled #0484FC–#0088FC) |
| `background` | #101010 | Page (flat sample #101010) |
| `backgroundDeep` | #080808 | Behind modals and outer edge |
| `surface` | #141414 | Cards, panels, accordions, sidebar (flat #141414) |
| `surfaceRaised` / chip / secondary button | #1C1C1E | Selected "All" chip, "Clear filters" (sampled #181C1C–#1C2020) |
| `surfaceHighest` / icon tile | #24242C | Empty-state icon tile, toast/card on sheet |
| `outline` / hairline | #272729 | Dividers and borders (most-saturated divider sample #272729) |
| `skeleton` | #18181C | Skeleton bars (flat #18181A–#1A1A1C) |
| `textPrimary` | #FFFFFF | Titles, values |
| `textSecondary` | #C4C4C4 | Labels, inactive tabs, column headers (brightest samples #BEBEBE–#CACACA). Likely white @ ~75%. |
| `textTertiary` | #8A8A8A | Fine print. Visual estimate. |
| `positive` | #3FBF82 | "+5.1%" (sampled) |
| `negative` | #ED3B4D | Error pill dot and text (sampled) |
| `warning` | #FFDB00 | "Price changed" pill icon (sampled) |
| `infoChipBg` / `infoChipFg` | #143C58 / #4DA6FF | Trait count chip, blue tint |
| `accent2ChipBg` / fg | #482458 / #C77DFF | Trait count chip, purple tint |

Chain chip colours (web filter list) use each chain's brand glyph colour on a neutral chip; they are not theme tokens.

---

## 3. Typography (estimates)

**Families (likely):**
- iOS headings: **Poppins** (geometric, the legacy OpenSea brand face; visible in "Trending / Top / Owned", "Filter", "Apply"). iOS body: system sans (SF Pro) or Inter.
- Web OS2: an **Inter-like grotesk** for UI. A **monospace** (Geist Mono / JetBrains Mono class) for balances, prices, addresses, uppercase micro-labels and tag chips.
- **Recommendation:** in CMP, bundle **Inter** (UI) and **JetBrains Mono** or **Geist Mono** (numbers and labels) via `compose.resources`. Optionally add Poppins for display headings if you want the iOS feel.

| Role | Size / line (sp, est.) | Weight | Seen in |
|---|---|---|---|
| `displayL` (balance) | 28 / 34 | SemiBold, mono in dark | "0.0047 ETH", "$45.1K" |
| `titleL` (H1) | 22 / 28 | SemiBold–Bold | Profile name, "RENGA #6771", "No results found" |
| `titleM` (H2/section) | 18 / 24 | SemiBold | "Details", "About collection", home tabs |
| `titleS` (row title) | 15 / 20 | SemiBold | Token/NFT/collection names, row values "0.48 ETH" |
| `body` | 14 / 20 | Regular | Descriptions, row meta |
| `label` (tabs, buttons) | 14 / 18 | Medium (active SemiBold) | Underline tabs, buttons |
| `caption` | 12 / 16 | Regular | "Floor: 0.08 PRIME", "$472.75", "1 year ago" |
| `overline` (mono, uppercase, +0.5–1sp tracking) | 10–11 / 14 | Medium | "TOP OFFER", "HELD VALUE", "ERC721 · ETHEREUM" |
| `numeric` | match the role | use `fontFeatureSettings = "tnum"` | All prices and percentages, right-aligned |

---

## 4. Spacing, radii, borders, elevation (estimates, dp)

- **Spacing scale:** 4, 8, 12, 16, 24, 32. Screen horizontal padding **16**. Grid gutter **10–12**. Row vertical padding **12**. Section gaps **24**.
- **Sizes:** search field height **44–48**. Chip height **32–36**. Primary button **48–52**. List thumb **40** (token icon, round) or **48–52** (collection/NFT, rounded square). Chain badge **14–16** circle at the bottom-right of the token icon (or top-left of the NFT image), with a 1.5–2dp ring in the background colour. Profile avatar **88** with a 3dp ring. Bottom bar ~**56** + inset.
- **Radii:** chips **8**, search field **12**, NFT/collection cards **12**, list thumbs **8–10**, buttons **10–12** (iOS) / **8** (web), floating "Filter" FAB **full pill**, avatars / account rows / token icons **circle**, skeleton bars **4**, bottom sheets **16** top.
- **Borders:** 1dp hairline `outline` on chips, price cards and dividers (full-bleed between list rows and sections). Dark theme relies on borders, not shadow.
- **Elevation:** light NFT cards use a soft ambient shadow (~2–4dp, very low alpha) plus the hairline. FAB ~6dp. Dark theme uses no shadows; layer with surface → surfaceRaised → surfaceHighest.

---

## 5. Component inventory

| Component | Spec (from refs) |
|---|---|
| **SearchField** | Filled `surfaceVariant`, radius 12, leading 20dp magnifier, placeholder in `textSecondary` ("Search OpenSea" / "Search items"). Trailing clear (×) when non-empty. Optional trailing text action "Cancel". Dark: `surface` fill + hairline. |
| **UnderlineTabs** (segmented) | Scrollable text tabs, `label` style. Active = `textPrimary` + 2dp underline in `textPrimary` (not blue). Inactive = `textSecondary`. Full-width hairline beneath. Optional counts ("Collected 4"). |
| **FilterChip / DropdownChip** | Height 32–36, radius 8, hairline border, label + chevron ("All chains ▾"). Selected: blue text on `selectedChipBg` (light) or `surfaceRaised` (dark). |
| **TagChip (mono)** | Dark: `surfaceRaised` bg, radius 4–6, overline mono uppercase ("ERC721", "ETHEREUM"). Light: grey pill ("Ethereum", "ERC 721"). |
| **ChainBadge** | Small circle with the chain glyph, overlaid on the icon/image corner with a ring. Also used inline before an address or item count. |
| **VerifiedBadge** | 14–16dp blue rosette with a white check, after the name. |
| **StatusPill** | Tinted bg + dot/icon + label: Error (red), Warning (yellow), Live/Minting (green dot). |
| **TokenRow** | Icon (40, round) + chain badge · column{ `titleS` name, `caption` mono amount "0.0042 ETH" } · spacer · right column{ `titleS` fiat "$12.99", `caption` change coloured +/− }. |
| **ListRow (collection/account)** | Thumb (round = account, rounded square = collection) + title/verified + meta line. Optional trailing value block or star. Divider full-bleed or inset. |
| **NftCard** | Square image (top radius 12) · padding 12 · `titleS` token name (1 line, ellipsis) · `caption` collection + verified · footer (price / "Not listed"). Chain badge on the image's top-left (dark style). |
| **ProfileHeader** | Banner (≈150) · overlapping avatar 88 · name `titleL` · address row (chain glyph, truncated `0x1234…abcd`, copy icon → "Address copied!" toast) · optional stat strip (overline label / value). |
| **PriceCard** | Bordered `surface`, radius 12, padding 16: overline label, `displayL` crypto value, `caption` fiat. |
| **KeyValueTable** | Two columns: key `body` textPrimary, value `body` textSecondary or blue link (truncated contract). |
| **CollapsibleSection** | `titleM` + trailing chevron, 56dp header, hairline dividers. Dark variant: bordered card with a leading 24dp icon tile. |
| **Buttons** | Primary: filled accent, white `label`, height 48–52, radius 10–12. Secondary: `surfaceRaised` or outlined hairline. Text: blue label ("Other options", "Learn more"). Icon button: 36–40 white circle on imagery. |
| **FAB pill** | Accent fill, icon + "Filter", full radius, floats bottom-right above the tab bar. |
| **Toast** | `surfaceVariant` (light) / `surfaceHighest` (dark), radius 8–10, centred short text ("Address copied!", "Logged out successfully"). |
| **BottomSheet / Dialog** | White/`surface`, top radius 16, centred title + close ×, full-width primary action. |
| **Skeleton** | Flat `skeleton` rounded rects shaped like the real row/card. Add a subtle shimmer (my addition; not observable in stills). |
| **EmptyState** | Centred icon tile 48 (radius 10, `surfaceHighest`) or illustration · `titleL` · `body` secondary (max ~280dp) · secondary button. |
| **ErrorState** | My composition: EmptyState layout + red-tinted icon tile + primary "Retry". Inline errors use StatusPill + small blue "Retry". |
| **BottomNav** | 4 icon-only destinations (Home, Search, Calendar/Drops, Profile). Active = accent, inactive = `textTertiary`. No labels. |

## 6. Iconography

- **Outline, 1.5–2dp stroke, rounded caps**, 20–24dp. In the style of Material Symbols Outlined / Lucide: magnifier, share (node graph), hamburger, heart, copy, chevrons, flag, star, filter (three-line funnel), tag. Web adds a few filled micro-icons (layers, bag).
- Navigation icons are outline. The active tab is tinted accent; there is no filled swap.
- Brand/data glyphs are coloured assets: chain logos (ETH diamond, Base, Polygon, Solana, …), the verified rosette, and the OpenSea sailboat logo.
- **CMP suggestion:** `material-icons-extended` (Outlined) or Lucide via an icon pack (e.g. composables "Lucide"). Ship chain logos as vector drawables in `composeResources`.

## 7. Lane takeaways
1. iOS on Mobbin is light-only. Dark tokens must come from web OS2, which is consistent and well suited to a crypto wallet viewer.
2. **Monospace, tabular numerals + uppercase mono labels** is the strongest OS2 signature. Use it for balances, addresses and chain/standard tags.
3. Token rows put the **chain badge on the icon's corner** and right-align fiat over % change (green/red).
4. Active tab = ink underline, not blue. Blue is reserved for primary actions, links and verified badges.
5. Skeletons are flat, low-contrast blocks that mirror the final layout. Empty states pair a small icon tile with a heading, a muted line and one secondary action.
