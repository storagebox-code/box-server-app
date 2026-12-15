# BOX 서버 전용 안드로이드 앱

마인크래프트 자바판 서버 하나만을 위한 안드로이드 앱이에요. 앱을 열면 서버의 모드팩(.mrpack)을 알아서 받고, 업데이트가 있으면 다시 맞춰요.
[BOX 런처 메이커](https://storagebox.kro.kr/)로 만든 서버 런처와 같은 모드팩을 써요.

## 바꾸는 곳은 `box/` 폴더뿐이에요
| 파일 | 내용 |
|---|---|
| `box/app.properties` | 앱 이름, 앱 ID(`kr.내이름.서버`), 버전 |
| `box/server.json` | 서버 이름, `packInfoUrl`(BOX 런처 메이커가 올리는 `mobile/pack.json` 주소) |
| `box/icon.png` | 앱 아이콘 (512×512 PNG) |

바꿔서 GitHub에 올리면 **Actions → BOX 서버 앱 빌드**가 APK를 만들고, 릴리스에 `server-app.apk`로 올려요.
고정 내려받기 주소: `https://github.com/<계정>/<저장소>/releases/latest/download/server-app.apk`

## 조작 (마인크래프트 모바일 배치)
- 왼쪽 조이스틱으로 이동하고, 위로 끝까지 밀면 달리기가 고정돼요.
- 화면을 짧게 누르면 사용·설치, 길게 누르면 부수기·공격이에요. 드래그하면 시점이 돌아가요.
- 오른쪽 아래에 점프, 웅크리기(토글), 공격, 사용, 달리기 버튼이 있어요.
- 위쪽 오른쪽에 일시정지, 가방, 채팅, 접속자 목록 버튼이 있어요.
- 왼쪽 위 **더보기**에는 시점 바꾸기, 버리기, 왼손 바꾸기, 명령어, 블록 고르기, 발전과제, 스크린샷, F3, HUD 숨기기, 키보드, 마우스, 조작 숨기기가 들어 있어요.
- 핫바 칸을 누르면 선택, 두 번 누르면 왼손으로 바꾸고, 길게 누르면 버려요.
- 가방을 열면 **Shift 빠른 이동**과 **키보드** 버튼이 나와요.
- 버튼 배치는 `box/make_controls.py`로 다시 만들 수 있고, 앱 안의 조작 편집기에서도 바꿀 수 있어요.

## 서명 (선택)
저장소 Settings → Secrets에 `BOX_KEYSTORE_BASE64`(jks를 base64로), `BOX_KEYSTORE_PASSWORD`, `BOX_KEY_ALIAS`를 넣으면 그 열쇠로 서명해요. 넣지 않으면 공개 디버그 열쇠로 서명해요(설치는 되지만, 나중에 열쇠를 바꾸면 앱을 지우고 다시 깔아야 해요).

## 라이선스
이 앱은 [Amethyst-Android](https://github.com/AngelAuraMC/Amethyst-Android)(PojavLauncher 기반)를 고친 것이고, 원본과 같이 **LGPL-3.0**을 따라요(`LICENSE` 참고). 고친 부분: `box/`, `net/kdt/pojavlaunch/box/BoxServer.java`, 기본 조작 배치, 빌드 설정. 원본 조작 배치는 `assets/default-amethyst.json`에 남겨 뒀어요.
