# Pontus

Pontus looks up a public wallet address and shows what it holds: its tokens and its NFTs, chain by chain.

## Language

### Wallets and chains

**Wallet address**:
The public identifier a user searches for. Today it is an EVM hex address (`0x` + 40 hex characters).
_Avoid_: Account, wallet ID, user

**Chain**:
One blockchain on which a wallet address can hold assets, such as Ethereum, Polygon, Base, Arbitrum or Optimism.
_Avoid_: Network, blockchain

**Chain family**:
A group of chains that share one address format and one wallet address space. EVM is the only chain family today.
_Avoid_: Chain type, ecosystem, VM

**Sample wallet**:
A labelled wallet address offered as a preset in search, chosen because it shows a known case (small, large, empty).
_Avoid_: Demo wallet, test wallet, preset

### Assets

**Token**:
A fungible asset that a wallet address holds an amount of on one chain, including the chain's native coin (for example ETH).
_Avoid_: Coin, currency, ERC-20, fungible

**NFT**:
A non-fungible item, identified by its contract and token identifier on one chain, that a wallet address holds.
_Avoid_: Collectible, asset, item

**Holdings**:
All tokens and NFTs that one wallet address holds across the supported chains.
_Avoid_: Portfolio, balances, inventory
