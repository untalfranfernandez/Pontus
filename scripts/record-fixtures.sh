#!/usr/bin/env bash
# Records live OpenSea responses for the three sample wallets into the committed test
# fixtures. The API key is read from local.properties and piped to curl's header stdin
# (`-H @-`), so it never lands in argv, on disk (no here-string temp file on bash 3.2) or in
# a recorded response. Safe to re-run: the recorded wallet folders are rewritten from
# scratch, `edge/` (hand-made cases) is left alone.
set -euo pipefail

root=$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)
fixtures="$root/vendor/opensea/src/commonMain/composeResources/files/fixtures"
api=https://api.opensea.io/api/v2
token_limit=100 # documented max for /account/{address}/tokens
nft_limit=50
chains=(ethereum polygon base arbitrum optimism)

small=0x14c8959f87ae2daef4161dbb667e4000244d9ccc
vitalik=0xd8da6bf26964af9d7eed9e03e53415d37aa96045
empty=0x869f114c48cc2d7aa5c35d0566dcf90690cc3488

die() {
  echo "record-fixtures: $*" >&2
  exit 1
}

api_key=$(sed -n 's/^opensea\.apiKey=//p' "$root/local.properties" 2>/dev/null | head -1 || true)
[[ -n $api_key ]] || die "opensea.apiKey missing from $root/local.properties"

tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT

# fetch <url> <dest> [curl -G data args...] — writes pretty JSON to <dest>.
fetch() {
  local url=$1 dest=$2
  shift 2
  printf 'x-api-key: %s\n' "$api_key" |
    curl -sS --fail --connect-timeout 10 --max-time 60 --retry 4 --retry-delay 5 -G -H @- "$url" "$@" \
      -o "$tmp/body.json" -w '%{http_code}' >"$tmp/status" ||
    die "request failed: $url"
  [[ $(cat "$tmp/status") == 200 ]] || die "HTTP $(cat "$tmp/status") from $url"
  python3 -c 'import json, sys
with open(sys.argv[1]) as f:
    data = json.load(f)
json.dump(data, sys.stdout, indent=2)
sys.stdout.write("\n")' "$tmp/body.json" >"$dest" || die "response was not JSON: $url"
}

next_cursor() { # next_cursor <file> — the response's `next` cursor, empty when null
  python3 -c 'import json, sys
print(json.load(open(sys.argv[1])).get("next") or "")' "$1"
}

record_tokens() { # record_tokens <address> <dir> <max_pages>
  local address=$1 dir=$2 max=$3 page=1 cursor="" dest args next
  while :; do
    if ((page == 1)); then dest="$dir/tokens.json"; else dest="$dir/tokens-page$page.json"; fi
    args=(--data-urlencode "limit=$token_limit")
    for c in "${chains[@]}"; do args+=(--data-urlencode "chains=$c"); done
    [[ -z $cursor ]] || args+=(--data-urlencode "cursor=$cursor")
    fetch "$api/account/$address/tokens" "$dest" "${args[@]}"
    next=$(next_cursor "$dest")
    ((page < max)) && [[ -n $next ]] || break
    cursor=$next
    page=$((page + 1))
  done
}

record_nfts() { # record_nfts <address> <chain> <dir> <max_pages>
  local address=$1 chain=$2 dir=$3 max=$4 page=1 next dest args
  while :; do
    if ((page == 1)); then dest="$dir/nfts-$chain.json"; else dest="$dir/nfts-$chain-page$page.json"; fi
    args=(--data-urlencode "limit=$nft_limit")
    [[ $page == 1 ]] || args+=(--data-urlencode "next=$next")
    fetch "$api/chain/$chain/account/$address/nfts" "$dest" "${args[@]}"
    next=$(next_cursor "$dest")
    ((page < max)) && [[ -n $next ]] || break
    page=$((page + 1))
  done
}

record_wallet() { # record_wallet <name> <address>
  local name=$1 address=$2 dir="$tmp/$1"
  mkdir -p "$dir"
  record_tokens "$address" "$dir" 100 # all pages
  for c in "${chains[@]}"; do
    # Only vitalik.eth has more than one page of NFTs; record the second on ethereum.
    if [[ $name == vitalik && $c == ethereum ]]; then
      record_nfts "$address" "$c" "$dir" 2
    else
      record_nfts "$address" "$c" "$dir" 1
    fi
  done
}

record_wallet small "$small"
record_wallet vitalik "$vitalik"
record_wallet empty "$empty"

mkdir -p "$fixtures"
for w in small vitalik empty; do
  rm -rf "${fixtures:?}/$w"
  mv "$tmp/$w" "$fixtures/$w"
done

echo "recorded $(find "$fixtures" -path '*/edge' -prune -o -name '*.json' -print | wc -l | tr -d ' ') files into ${fixtures#"$root"/} on $(date +%F)"
