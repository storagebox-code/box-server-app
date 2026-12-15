#!/usr/bin/env bash
# 앱이 하는 일을 그대로 따라 해 보는 점검: pack.json → 모드팩(sha1) → 모드 로더 정보
set -uo pipefail
cd "$(dirname "$0")/.."
fail=0
URL=$(python3 -c "import json;print(json.load(open('box/server.json'))['packInfoUrl'])")
echo "① 모드팩 정보: $URL"
INFO=$(curl -fsSL "$URL") || { echo "  ✗ pack.json 을 받을 수 없어요"; exit 1; }
echo "$INFO"
PACK=$(python3 -c "import json,sys,urllib.parse as u;i=json.loads(sys.argv[1]);print(u.urljoin(sys.argv[2], i['url']))" "$INFO" "$URL")
SHA=$(python3 -c "import json,sys;print(json.loads(sys.argv[1]).get('sha1',''))" "$INFO")
echo "② 모드팩: $PACK"
curl -fsSL "$PACK" -o /tmp/pack.mrpack || { echo "  ✗ 모드팩을 받을 수 없어요"; exit 1; }
GOT=$(sha1sum /tmp/pack.mrpack | cut -d' ' -f1)
[ -z "$SHA" ] || [ "$SHA" = "$GOT" ] && echo "  ✓ sha1 일치 ($GOT)" || { echo "  ✗ sha1 다름: pack.json $SHA / 실제 $GOT"; fail=1; }
DEPS=$(unzip -p /tmp/pack.mrpack modrinth.index.json | python3 -c "import json,sys;d=json.load(sys.stdin)['dependencies'];print(d.get('minecraft',''),d.get('fabric-loader',''),d.get('quilt-loader',''),d.get('forge',''),d.get('neoforge',''))")
read MC FABRIC QUILT FORGE NEO <<<"$DEPS ' ' ' ' ' '"
echo "③ minecraft $MC / fabric $FABRIC / quilt $QUILT / forge $FORGE / neoforge $NEO"
curl -fsSL "https://piston-meta.mojang.com/mc/game/version_manifest_v2.json" | python3 -c "import json,sys;v=[x['id'] for x in json.load(sys.stdin)['versions']];print('  ✓ 마인크래프트 버전 있음' if sys.argv[1] in v else '  ✗ 마인크래프트 버전이 없어요')" "$MC"
if [ -n "${FABRIC// /}" ]; then
  J=$(curl -fsSL "https://meta.fabricmc.net/v2/versions/loader/$MC/$FABRIC/profile/json") && echo "  ✓ Fabric 로더 정보: $(echo "$J" | python3 -c 'import json,sys;print(json.load(sys.stdin)["id"])')" || { echo "  ✗ Fabric $FABRIC 로더 정보를 받을 수 없어요 (meta.fabricmc.net)"; fail=1; }
fi
if [ -n "${QUILT// /}" ]; then
  curl -fsSL "https://meta.quiltmc.org/v3/versions/loader/$MC/$QUILT/profile/json" >/dev/null && echo "  ✓ Quilt 로더 정보" || { echo "  ✗ Quilt 로더 정보를 받을 수 없어요"; fail=1; }
fi
exit $fail
