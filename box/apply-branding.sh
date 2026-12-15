#!/usr/bin/env bash
# BOX 서버 전용 앱 꾸미기: 서버 설정·아이콘을 앱 안에 넣어요 (GitHub Actions 에서 빌드 전에 실행)
set -euo pipefail
cd "$(dirname "$0")/.."
APP=app_pojavlauncher/src/main
mkdir -p "$APP/assets/box"
cp box/server.json "$APP/assets/box/server.json"
if [ -f box/icon.png ]; then
  # mipmap 크기별 아이콘 (런처 아이콘은 꽉 차게, 적응형 아이콘 앞면은 가운데 66%)
  for d in mdpi:48 hdpi:72 xhdpi:96 xxhdpi:144 xxxhdpi:192; do
    name=${d%%:*}; size=${d##*:}; fg=$(( size * 108 / 48 )); inner=$(( fg * 66 / 100 ))
    out="$APP/res/mipmap-$name"
    convert box/icon.png -resize ${size}x${size} "$out/ic_launcher.webp"
    convert box/icon.png -resize ${size}x${size} "$out/ic_launcher_round.webp"
    convert box/icon.png -resize ${inner}x${inner} -background none -gravity center -extent ${fg}x${fg} "$out/ic_launcher_foreground.webp"
    BG=$(python3 -c "import json;print(json.load(open('box/server.json')).get('iconBackground','#12161e'))")
    convert -size ${fg}x${fg} "xc:$BG" "$out/ic_launcher_background.webp"
  done
fi
echo "꾸미기 완료: $(python3 -c "import json;print(json.load(open('box/server.json'))['name'])")"
