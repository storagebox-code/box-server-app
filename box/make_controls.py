# 마인크래프트 모바일(베드락) 배치를 따라 한 터치 조작 레이아웃 → assets/default.json
import json, sys
def argb(a, rgb):
    v = (a << 24) | rgb
    return v - (1 << 32) if v >= (1 << 31) else v
BG = argb(0x66, 0x000000)      # 반투명 검정
BG_KEY = argb(0x80, 0x1B1F27)  # 큰 버튼
STROKE = argb(0x40, 0xFFFFFF)
S = lambda n: f"(px({n}) / 100.0 * ${{preferred_scale}})"
R = lambda right: f"${{screen_width}} - ${{width}} - {S(right)}"         # 오른쪽에서
B = lambda bottom: f"${{screen_height}} - ${{height}} - {S(bottom)}"     # 아래에서
L = lambda left: f"{S(left)}"
T = lambda top: f"{S(top)}"

def btn(name, key, x, y, w=60, h=60, toggle=False, swipe=False, game=True, menu=False, radius=100, bg=BG):
    return {"name": name, "keycodes": [key, 0, 0, 0], "dynamicX": x, "dynamicY": y, "width": w, "height": h,
            "isToggle": toggle, "isSwipeable": swipe, "displayInGame": game, "displayInMenu": menu,
            "passThruEnabled": False, "bgColor": bg, "strokeColor": STROKE, "strokeWidth": 1, "cornerRadius": radius, "opacity": 1}

# GLFW 키 코드
SPACE, LSHIFT, LCTRL, ESC, TAB = 32, 340, 341, 256, 258
E, Q, F, T_, L_, SLASH = 69, 81, 70, 84, 76, 47
F1, F2, F3, F5 = 290, 291, 292, 294
KEYBOARD, TOGGLECTRL, LMB, RMB, MOUSE, MMB = -1, -2, -3, -4, -5, -6

controls = [
    # ── 오른쪽 아래: 점프 · 웅크리기 · 공격 · 사용 (베드락 오른손 영역) ──
    btn("점프", SPACE, R(28), B(36), 84, 84, bg=BG_KEY),
    btn("웅크리기", LSHIFT, R(28 + 84 + 14), B(44), 66, 66, toggle=True),
    btn("공격\n부수기", LMB, R(36), B(36 + 84 + 16), 66, 66, swipe=True),
    btn("사용\n설치", RMB, R(36 + 66 + 14), B(36 + 84 + 16), 66, 66, swipe=True),
    btn("달리기", LCTRL, R(28 + 84 + 14 + 66 + 12), B(52), 54, 54, toggle=True),
    # ── 위쪽 오른쪽: 일시정지 · 가방 · 채팅 · 접속자 목록 ──
    btn("일시정지", ESC, R(12), T(10), 64, 40, menu=True, radius=30),
    btn("가방", E, R(12 + 64 + 8), T(10), 56, 40, menu=True, radius=30),
    btn("채팅", T_, R(12 + 64 + 8 + 56 + 8), T(10), 56, 40, radius=30),
    btn("목록", TAB, R(12 + 64 + 8 + 56 + 8 + 56 + 8), T(10), 52, 40, radius=30),
    # ── 메뉴 화면에서만: 키보드(표지판·모루 글 쓰기) · Shift(빠르게 옮기기) ──
    btn("키보드", KEYBOARD, L(12), T(10), 64, 40, game=False, menu=True, radius=30),
    btn("Shift\n빠른 이동", LSHIFT, L(12), B(24), 72, 52, game=False, menu=True, radius=30),
]

# ── 위쪽 왼쪽 '더보기' 서랍: 자주 안 쓰는 기능 전부 ──
def sub(name, key, menu=False):
    return {"name": name, "keycodes": [key, 0, 0, 0], "dynamicX": "0", "dynamicY": "0", "width": 72, "height": 40,
            "isToggle": False, "isSwipeable": False, "displayInGame": True, "displayInMenu": menu,
            "passThruEnabled": False, "bgColor": BG, "strokeColor": STROKE, "strokeWidth": 1, "cornerRadius": 30, "opacity": 1}

drawer = {
    "orientation": "DOWN",
    "properties": {**btn("더보기 ▾", 0, L(12), T(10), 72, 40, menu=False, radius=30)},
    "buttonProperties": [
        sub("시점 바꾸기", F5), sub("버리기", Q), sub("왼손 바꾸기", F), sub("명령어 /", SLASH),
        sub("블록 고르기", MMB), sub("발전과제", L_), sub("스크린샷", F2), sub("화면 정보 F3", F3),
        sub("HUD 숨기기", F1), sub("키보드", KEYBOARD), sub("마우스", MOUSE, menu=True), sub("조작 숨기기", TOGGLECTRL),
    ],
}

joystick = {
    "name": "이동", "keycodes": [0, 0, 0, 0],
    "dynamicX": L(36), "dynamicY": B(32), "width": 150, "height": 150,
    "isToggle": False, "isSwipeable": False, "displayInGame": True, "displayInMenu": False, "passThruEnabled": False,
    "bgColor": argb(0x55, 0x000000), "strokeColor": STROKE, "strokeWidth": 1.5, "cornerRadius": 100, "opacity": 1,
    "forwardLock": True,   # 위로 끝까지 밀면 달리기 고정 (베드락처럼)
    "absolute": False,
}

layout = {"version": 8, "scaledAt": 100, "mControlDataList": controls, "mDrawerDataList": [drawer], "mJoystickDataList": [joystick]}
out = sys.argv[1] if len(sys.argv) > 1 else "default.json"
json.dump(layout, open(out, "w", encoding="utf-8"), ensure_ascii=False, indent=2)
print(f"{out}: 버튼 {len(controls)}개, 더보기 {len(drawer['buttonProperties'])}개, 조이스틱 1개")
