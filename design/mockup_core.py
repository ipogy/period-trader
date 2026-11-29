import base64
from typing import Any

OUT_OP = r"c:\Users\sghar\Documents\apps\period-trader\design\period_trader.op"
HERO_IMG = r"c:\Users\sghar\Documents\apps\period-trader\design\assets\arena_hero.jpg"

W = 412
H = 915
X_STEP = W + 40
Y_STEP = H + 60

# Palette - Dark Cyber-Financial Game UI
BG = "#080E1C"
SURFACE = "#111A2E"
SURFACE_ALT = "#16223B"
SURFACE_DEEP = "#0B1324"
BORDER = "#24324D"
BORDER_BRIGHT = "#3B527A"

TEXT_PRI = "#F8FAFC"
TEXT_SEC = "#CBD5E1"
TEXT_MUTED = "#94A3B8"

GOLD = "#F59E0B"
GOLD_SOFT = "#FCD34D"
GOLD_BG = "#2D1E07"
ON_GOLD = "#0B1120"

CYAN = "#38BDF8"
TEAL = "#10B981"
TEAL_BTN = "#0F766E"
TEAL_BG = "#062C28"
ON_DARK_BTN = "#F8FAFC"

ROSE = "#FB7185"
ROSE_BG = "#331020"

VIOLET_DEEP = "#1E1B4B"
VIOLET_TOP = "#2E1065"
VIOLET_BORDER = "#818CF8"
VIOLET_SOFT = "#C4B5FD"

FONT_JP = "Noto Sans JP"
FONT_NUM = "DM Mono"

# Single Source of Truth Simulation Metrics (1-yen reconciled across 01, 04, 05, 06, 08, 09, 10, 19, 20)
SIM: dict[str, Any] = {
    "t42_turn": 42,
    "t42_date": "2023/06/30",
    "t42_principal": 3_450_000,
    "t42_equity": 4_285_400,
    "t42_pnl": 835_400,
    "t42_pct": "+24.2%",
    "t42_pre_cash": 972_400,
    "q1_tot": 272_800,
    "q3_tot": 120_000,
    "q2_pre_cash": 579_600,
    "q2_margin": 288_600,
    "q2_fee": 1_200,
    "q2_tot": 289_800,
    "q2_lev": "10x",
    "q2_eff_lev": "10.0x",
    "q2_rate": "144.30",
    "q2_sl": "152.96",
    "q2_maint": "250%",
    "q2_notional_close": 1_443_000,
    "q2_notional_open": 2_886_000,
    "q2_notional_total": 4_329_000,
    "t42_q_sum": 682_600,
    "t42_rem_cash": 289_800,
    "t43_turn": 43,
    "t43_date": "2023/09/29",
    "t43_deposit": 80_000,
    "t43_principal": 3_530_000,
    "t43_pure_gain": 125_800,
    "t43_pure_pct": "+2.9%",
    "t43_equity": 4_491_200,
    "t43_cum_pnl": 961_200,
    "t43_cum_pct": "+27.2%",
    "t43_h_spy": 1_401_400,
    "t43_h_1625": 734_000,
    "t43_h_bond": 274_200,
    "t43_h_fund": 1_386_000,
    "t43_h_fx_margin": 288_600,
    "t43_h_fx_unreal": -25_200,
    "t43_h_fx_net": 263_400,
    "t43_h_cash": 432_200,
}

_id_counter = 0


def nid(prefix: str = "n") -> str:
    global _id_counter
    _id_counter += 1
    return f"{prefix}{_id_counter}"


def solid(color: str) -> list[dict[str, Any]]:
    return [{"type": "solid", "color": color}]


def lin_grad(angle: float, stops: list[tuple[float, str]]) -> list[dict[str, Any]]:
    return [
        {
            "type": "linear_gradient",
            "angle": float(angle),
            "stops": [{"offset": float(o), "color": c} for o, c in stops],
        }
    ]


def stroke(color: str, thickness: float = 1.5) -> dict[str, Any]:
    return {"thickness": float(thickness), "align": "inside", "fill": solid(color)}


def frame(
    name: str,
    width: Any = "fill_container",
    height: Any = "fit_content",
    layout: str = "vertical",
    gap: float = 0,
    padding: Any = 0,
    fill: Any = None,
    border: dict[str, Any] | None = None,
    radius: float = 0,
    align: str = "start",
    justify: str = "start",
    clip: bool = False,
    children: list[dict[str, Any]] | None = None,
    x: float | None = None,
    y: float | None = None,
    role: str | None = None,
    screen: str | None = None,
    opacity: float | None = None,
) -> dict[str, Any]:
    node: dict[str, Any] = {
        "type": "frame",
        "id": nid("f"),
        "name": name,
        "width": width,
        "height": height,
        "layout": layout,
        "gap": gap,
        "padding": padding,
        "alignItems": align,
        "justifyContent": justify,
        "fill": fill if fill is not None else [],
        "children": children or [],
    }
    if border is not None:
        node["stroke"] = border
    if radius:
        node["cornerRadius"] = radius
    if clip:
        node["clipContent"] = True
    if x is not None:
        node["x"] = float(x)
    if y is not None:
        node["y"] = float(y)
    if role is not None:
        node["role"] = role
    if screen is not None:
        node["screen"] = screen
    if opacity is not None:
        node["opacity"] = float(opacity)
    return node


def rect(
    name: str,
    width: Any,
    height: Any,
    fill: Any,
    radius: float = 0,
    border: dict[str, Any] | None = None,
    x: float | None = None,
    y: float | None = None,
    opacity: float | None = None,
) -> dict[str, Any]:
    node: dict[str, Any] = {
        "type": "rectangle",
        "id": nid("r"),
        "name": name,
        "width": width,
        "height": height,
        "fill": fill,
    }
    if radius:
        node["cornerRadius"] = radius
    if border is not None:
        node["stroke"] = border
    if x is not None:
        node["x"] = float(x)
    if y is not None:
        node["y"] = float(y)
    if opacity is not None:
        node["opacity"] = float(opacity)
    return node


def ellipse(
    name: str,
    width: float,
    height: float,
    fill: Any,
    border: dict[str, Any] | None = None,
    x: float | None = None,
    y: float | None = None,
) -> dict[str, Any]:
    node: dict[str, Any] = {
        "type": "ellipse",
        "id": nid("e"),
        "name": name,
        "width": width,
        "height": height,
        "fill": fill,
    }
    if border is not None:
        node["stroke"] = border
    if x is not None:
        node["x"] = float(x)
    if y is not None:
        node["y"] = float(y)
    return node


def path(
    name: str,
    d: str,
    width: float,
    height: float,
    stroke_color: str | None = None,
    stroke_width: float = 2.0,
    fill_color: str | None = None,
    x: float | None = None,
    y: float | None = None,
) -> dict[str, Any]:
    node: dict[str, Any] = {
        "type": "path",
        "id": nid("p"),
        "name": name,
        "d": d,
        "width": float(width),
        "height": float(height),
        "fill": solid(fill_color) if fill_color else [],
    }
    if stroke_color:
        node["stroke"] = {"thickness": float(stroke_width), "fill": solid(stroke_color)}
    if x is not None:
        node["x"] = float(x)
    if y is not None:
        node["y"] = float(y)
    return node


def txt(
    name: str,
    content: str,
    size: float = 13,
    color: str = TEXT_PRI,
    weight: int = 500,
    family: str = FONT_JP,
    width: Any = "fit_content",
    growth: str = "auto",
    align: str = "left",
    line_height: float = 1.32,
    x: float | None = None,
    y: float | None = None,
    letter_spacing: float = 0,
) -> dict[str, Any]:
    assert size >= 12, f"Font size {size} < 12 on {name}: {content}"
    node: dict[str, Any] = {
        "type": "text",
        "id": nid("t"),
        "name": name,
        "content": str(content),
        "fontFamily": family,
        "fontSize": float(size),
        "fontWeight": int(weight),
        "lineHeight": float(line_height),
        "letterSpacing": float(letter_spacing),
        "textAlign": align,
        "textGrowth": growth,
        "width": width,
        "fill": solid(color),
    }
    if x is not None:
        node["x"] = float(x)
    if y is not None:
        node["y"] = float(y)
    return node


def num(
    name: str,
    content: str,
    size: float = 14,
    color: str = TEXT_PRI,
    weight: int = 700,
    align: str = "left",
    width: Any = "fit_content",
    growth: str = "auto",
    x: float | None = None,
    y: float | None = None,
) -> dict[str, Any]:
    return txt(
        name=name,
        content=content,
        size=size,
        color=color,
        weight=weight,
        family=FONT_NUM,
        width=width,
        growth=growth,
        align=align,
        line_height=1.18,
        x=x,
        y=y,
    )


def icon(
    name: str,
    glyph: str,
    size: float = 20,
    color: str = TEXT_PRI,
    x: float | None = None,
    y: float | None = None,
) -> dict[str, Any]:
    node: dict[str, Any] = {
        "type": "icon_font",
        "id": nid("i"),
        "name": name,
        "iconFontName": glyph,
        "iconFontFamily": "lucide",
        "width": float(size),
        "height": float(size),
        "fill": solid(color),
    }
    if x is not None:
        node["x"] = float(x)
    if y is not None:
        node["y"] = float(y)
    return node


def icon_btn(
    name: str,
    glyph: str,
    bg: Any = None,
    border_color: str | None = BORDER,
    icon_color: str = TEXT_PRI,
    size: float = 48,
    icon_size: float = 20,
    radius: float = 12,
) -> dict[str, Any]:
    return frame(
        name=name,
        width=size,
        height=size,
        layout="horizontal",
        align="center",
        justify="center",
        radius=radius,
        fill=bg if bg is not None else solid(SURFACE),
        border=stroke(border_color, 1.2) if border_color else None,
        children=[icon(f"{name}_ic", glyph, icon_size, icon_color)],
    )


def pill(
    name: str,
    label: str,
    bg: str,
    fg: str,
    glyph: str | None = None,
    border_color: str | None = None,
    size: float = 12,
    pad: list[int] | None = None,
    height: Any = "fit_content",
    radius: float = 999,
) -> dict[str, Any]:
    kids = []
    if glyph:
        kids.append(icon(f"{name}_ic", glyph, 14, fg))
    kids.append(txt(f"{name}_lbl", label, size=size, color=fg, weight=700))
    return frame(
        name=name,
        width="fit_content",
        height=height,
        layout="horizontal",
        gap=5,
        padding=pad or [3, 9],
        align="center",
        justify="center",
        radius=radius,
        fill=solid(bg),
        border=stroke(border_color, 1.2) if border_color else None,
        children=kids,
    )


def btn(
    name: str,
    label: str,
    bg: Any,
    fg: str,
    glyph: str | None = None,
    height: float = 52,
    width: Any = "fill_container",
    radius: float = 14,
    border_color: str | None = None,
    size: float = 15,
    weight: int = 700,
    opacity: float | None = None,
) -> dict[str, Any]:
    kids = []
    if glyph:
        kids.append(icon(f"{name}_ic", glyph, 18, fg))
    kids.append(txt(f"{name}_txt", label, size=size, color=fg, weight=weight, align="center"))
    return frame(
        name=name,
        width=width,
        height=height,
        layout="horizontal",
        gap=8,
        padding=[0, 12],
        align="center",
        justify="center",
        radius=radius,
        fill=bg,
        border=stroke(border_color, 1.5) if border_color else None,
        opacity=opacity,
        children=kids,
    )


def android_status_bar(bg: Any = None, x: float | None = None, y: float | None = None) -> dict[str, Any]:
    """Clean Android Material 3 bar: clock on left, center x=186..226 reserved empty for center punch-hole."""
    signal_bars = frame(
        name="AndroidSignalBars",
        width=18,
        height=12,
        layout="horizontal",
        gap=2,
        align="end",
        justify="center",
        children=[
            rect("sb1", 3, 4, solid("#E2E8F0"), 1),
            rect("sb2", 3, 6, solid("#E2E8F0"), 1),
            rect("sb3", 3, 9, solid("#E2E8F0"), 1),
            rect("sb4", 3, 12, solid("#E2E8F0"), 1),
        ],
    )
    battery = frame(
        name="AndroidBattery",
        width=24,
        height=12,
        layout="horizontal",
        gap=1,
        align="center",
        children=[
            frame(
                name="BatShell",
                width=20,
                height=12,
                layout="horizontal",
                padding=[2, 2],
                align="center",
                radius=3,
                border=stroke("#94A3B8", 1.2),
                children=[rect("BatFill", 13, 8, solid(TEAL), 1)],
            ),
            rect("BatCap", 2, 6, solid("#94A3B8"), 1),
        ],
    )
    return frame(
        name="AndroidStatusBar",
        width="fill_container" if x is None else W,
        height=32,
        layout="horizontal",
        padding=[0, 18],
        align="center",
        justify="space_between",
        fill=bg if bg is not None else solid(BG),
        x=x,
        y=y,
        children=[
            frame(
                name="StatusLeft",
                width="fit_content",
                height="fit_content",
                layout="horizontal",
                gap=6,
                align="center",
                children=[num("SysTime", "13:44", size=13, color="#E2E8F0", weight=600)],
            ),
            frame(
                name="CenterPunchHoleSafeZone",
                width=40,
                height=12,
                layout="horizontal",
            ),
            frame(
                name="StatusRight",
                width="fit_content",
                height="fit_content",
                layout="horizontal",
                gap=8,
                align="center",
                children=[
                    num("Net5G", "5G", size=12, color=TEXT_SEC, weight=700),
                    signal_bars,
                    icon("SysWifi", "wifi", 14, "#E2E8F0"),
                    battery,
                    num("BatPct", "84%", size=12, color=TEXT_SEC, weight=600),
                ],
            ),
        ],
    )


def android_gesture_bar(bg: Any = None, x: float | None = None, y: float | None = None) -> dict[str, Any]:
    return frame(
        name="AndroidGestureBar",
        width="fill_container" if x is None else W,
        height=24,
        layout="horizontal",
        align="center",
        justify="center",
        fill=bg if bg is not None else solid(BG),
        x=x,
        y=y,
        children=[rect("GestureHandle", 112, 4, solid("#64748B"), 2)],
    )


def top_app_bar(
    title: str,
    back_btn: bool = True,
    pause_btn: bool = True,
    right_extra: list[dict[str, Any]] | None = None,
    title_color: str = TEXT_PRI,
    subtitle: str | None = None,
) -> dict[str, Any]:
    kids: list[dict[str, Any]] = []
    if back_btn:
        back = icon_btn("NavBackBtn", "arrow-left", solid(SURFACE), BORDER, TEXT_PRI, size=48)
        back["events"] = {"onTap": [{"pop": None}]}
        kids.append(back)
    mid_kids = [txt("TopTitle", title, size=17, color=title_color, weight=700)]
    if subtitle:
        mid_kids.append(txt("TopSub", subtitle, size=12, color=TEXT_MUTED, weight=500))
    mid = frame(
        name="TopTitleWrap",
        width="fill_container",
        height="fit_content",
        layout="vertical",
        gap=1,
        align="center" if (back_btn and (pause_btn or right_extra)) else "start",
        children=mid_kids,
    )
    kids.append(mid)
    right_kids = list(right_extra or [])
    if pause_btn:
        right_kids.append(icon_btn("TopPauseBtn", "pause", solid(SURFACE), BORDER_BRIGHT, GOLD_SOFT, size=48))
    if right_kids:
        kids.append(
            frame(
                name="TopRightWrap",
                width="fit_content",
                height=48,
                layout="horizontal",
                gap=6,
                align="center",
                children=right_kids,
            )
        )
    elif back_btn:
        kids.append(frame("TopRightPlaceholder", width=48, height=48, layout="horizontal"))

    return frame(
        name="TopAppBar",
        width="fill_container",
        height=56,
        layout="horizontal",
        gap=8,
        padding=[0, 14],
        align="center",
        justify="space_between",
        fill=solid(BG),
        border=None,
        children=kids,
    )


def sticky_footer(children: list[dict[str, Any]], bg: str = SURFACE_DEEP) -> dict[str, Any]:
    """Pinned bottom CTA area with explicit top divider line separating scroll viewport from footer."""
    return frame(
        name="StickyFooter",
        width="fill_container",
        height="fit_content",
        layout="vertical",
        gap=0,
        padding=0,
        fill=solid(bg),
        border=None,
        children=[
            rect("StickyFooterDivider", "fill_container", 1, solid(BORDER)),
            frame(
                name="StickyFooterPad",
                width="fill_container",
                height="fit_content",
                layout="vertical",
                gap=8,
                padding=[10, 16, 10, 16],
                children=children,
            ),
        ],
    )


def screen_root(
    name: str,
    route: str,
    x_pos: float,
    y_pos: float,
    children: list[dict[str, Any]],
    layout: str = "vertical",
    bg: str = BG,
) -> dict[str, Any]:
    return frame(
        name=name,
        width=W,
        height=H,
        layout=layout,
        gap=0,
        padding=0,
        fill=solid(bg),
        clip=True,
        x=x_pos,
        y=y_pos,
        screen=route,
        children=children,
    )


def hero_b64() -> str:
    with open(HERO_IMG, "rb") as f:
        return "data:image/jpeg;base64," + base64.b64encode(f.read()).decode("ascii")


def spark_svg(name: str, pts: list[tuple[float, float]], color: str, w: float = 56, h: float = 24) -> dict[str, Any]:
    d = "M " + " L ".join(f"{px:.1f} {py:.1f}" for px, py in pts)
    return frame(
        name=name,
        role="chart",
        width=w,
        height=h,
        layout="none",
        children=[path(f"{name}_p", d, w, h, stroke_color=color, stroke_width=2.0, x=0, y=0)],
    )


def build_candlestick_chart_canvas(
    name: str,
    width: float = 364,
    height: float = 286,
    show_future_curtain: bool = True,
    mode: str = "tactical",
) -> dict[str, Any]:
    """
    Strictly zoned canvas (0 collision, 0 line piercing):
      - Zone 1 (y=2..86): Event Callout Cards (topmost band, NEVER touches candles/SMA/gridlines)
      - Zone 2 (y=92..206): Candles, SMA25, anchored trade pin dot, right Y-axis, opaque FutureCurtain
      - Zone 3 (y=210..234): Pinned Trade Chip strip above Volume (or blank headroom in reveal)
      - Zone 4 (y=238..264): Volume Histogram
      - Zone 5 (y=268..284): X-axis dates
    """
    plot_r = width - 56.0  # 308
    grid_w = (plot_r - 60.0) if show_future_curtain else (plot_r - 8.0)
    layers: list[dict[str, Any]] = []

    if mode in ("tactical", "fund"):
        is_fund = mode == "fund"
        # Q2 uptrend (Fund: ¥19,500->¥21,400 / SPY: $402->$443): low at y~198, ends on y=124
        candles = [
            (10, 178, 198, 183, 194, True),
            (26, 174, 196, 178, 190, True),
            (42, 180, 204, 184, 199, False),  # 3/10 SVB dip
            (58, 184, 205, 188, 201, False),
            (74, 178, 200, 184, 196, True),   # 4/03 Trade pin -> y=196
            (90, 168, 190, 173, 185, True),
            (106, 170, 188, 174, 184, False),
            (122, 158, 178, 162, 173, True),
            (138, 150, 172, 155, 166, True),
            (154, 142, 164, 146, 158, True),
            (170, 145, 166, 150, 161, False),
            (186, 134, 156, 138, 150, True),  # 6/02 NFP
            (202, 128, 150, 133, 144, True),  # 6/13 CPI
            (218, 130, 152, 135, 146, False),
            (234, 118, 138, 122, 132, True),  # 6/30 Close
        ]
        sma_pts = [(14, 191), (46, 194), (78, 190), (110, 181), (142, 170), (174, 157), (206, 145), (238, 133)]
        y_ticks = (
            [(92, "¥22,500", None), (124, "¥21,400", CYAN), (164, "¥20,200", None), (196, "¥19,400", None)]
            if is_fund else
            [(92, "$460", None), (124, "$443", CYAN), (164, "$420", None), (196, "$400", None)]
        )
        x_ticks = [("3/01", 6), ("4/03", 70), ("5/01", 132), ("6/01", 196), ("6/30", 252)]

        # Zone 1: Event callouts staggered cleanly so ZERO stems pass behind another box
        ev1 = frame(
            "Ev_SVB", 146, 38, "vertical", gap=0, padding=[3, 8], radius=8,
            fill=solid("#2B0F1A"), border=stroke(ROSE, 1.2), x=4, y=2,
            children=[
                txt("Ev1T", "3/10 世界情勢", size=12, color=ROSE, weight=700),
                txt("Ev1D", "米SVB破綻・金融不安", size=12, color=TEXT_PRI, weight=600),
            ],
        )
        ev2 = frame(
            "Ev_CPI", 150, 38, "vertical", gap=0, padding=[3, 8], radius=8,
            fill=solid("#062925"), border=stroke(TEAL, 1.2), x=156, y=2,
            children=[
                txt("Ev2T", "6/13 米CPI前年比", size=12, color=TEAL, weight=700),
                num("Ev2D", "+4.0% (4.9%→鈍化)", size=12, color=TEXT_PRI, weight=600),
            ],
        )
        ev3 = frame(
            "Ev_NFP", 152, 38, "vertical", gap=0, padding=[3, 8], radius=8,
            fill=solid("#2D1D06"), border=stroke(GOLD, 1.2), x=58, y=44,
            children=[
                txt("Ev3T", "6/02 米雇用統計", size=12, color=GOLD_SOFT, weight=700),
                num("Ev3D", "NFP+33.9万 失業3.7%", size=12, color=TEXT_PRI, weight=600),
            ],
        )
        pin_lbl = "積立 @19,800" if is_fund else "買増 @402"
        pin = pill("TradePin", pin_lbl, GOLD, ON_GOLD, glyph="arrow-up-right", pad=[2, 8])
        pin["x"] = 20.0
        pin["y"] = 211.0
        layers.extend([ev1, ev2, ev3, pin])
        # Unobstructed vertical stems: x=45 (<58), x=189 (bottom of Ev_NFP y=82), x=219 (>210)
        layers.append(rect("Stem_SVB", 2, 138, solid(ROSE), x=45, y=40))
        layers.append(ellipse("Dot_SVB", 8, 8, solid(ROSE), x=42, y=174))
        layers.append(rect("Stem_NFP", 2, 50, solid(GOLD_SOFT), x=189, y=82))
        layers.append(ellipse("Dot_NFP", 8, 8, solid(GOLD_SOFT), x=186, y=128))
        layers.append(rect("Stem_CPI", 2, 86, solid(TEAL), x=219, y=40))
        layers.append(ellipse("Dot_CPI", 8, 8, solid(TEAL), x=216, y=122))
        layers.append(rect("Stem_Pin", 2, 15, solid(GOLD_SOFT), x=77, y=196))
        layers.append(ellipse("Dot_Pin", 8, 8, solid(GOLD), x=74, y=191))

    elif mode == "reveal":
        # Q3 downtrend ($443 -> $427): starts at $443 (y=124), peaks ~$455 (y=102), drops after 8/01 to $427 (y=152)!
        candles = [
            (10, 118, 134, 123, 130, True),   # 7/03 open ~$443
            (28, 110, 128, 114, 124, True),
            (46, 102, 122, 106, 116, True),   # July peak ~$454
            (64, 104, 124, 108, 118, False),
            (82, 114, 138, 118, 132, False),  # 8/01 US AA+ downgrade drop!
            (100, 122, 146, 127, 140, False),
            (118, 126, 148, 131, 141, True),
            (136, 122, 142, 126, 136, True),
            (154, 128, 148, 132, 143, False),
            (172, 134, 156, 138, 150, False),
            (190, 130, 152, 136, 146, True),  # 9/01 NFP brief bounce
            (208, 134, 156, 139, 151, False),
            (226, 140, 162, 144, 156, False),
            (244, 144, 168, 148, 160, False),
            (262, 146, 168, 150, 162, False),
            (280, 144, 164, 148, 157, True),  # 9/29 close at $427 (y=152)
        ]
        sma_pts = [(14, 126), (50, 116), (86, 123), (122, 132), (158, 137), (194, 142), (230, 147), (284, 152)]
        y_ticks = [(94, "$460", None), (124, "$443", TEXT_SEC), (152, "$427", CYAN), (196, "$400", None)]
        x_ticks = [("7/03", 8), ("8/01", 80), ("9/01", 186), ("9/29", 272)]

        ev1 = frame(
            "Rev_Ev1", 146, 38, "vertical", gap=0, padding=[3, 8], radius=8,
            fill=solid("#2B0F1A"), border=stroke(ROSE, 1.2), x=6, y=2,
            children=[
                txt("Rev1T", "8/01 世界情勢", size=12, color=ROSE, weight=700),
                txt("Rev1D", "米国債AA+格下げ", size=12, color=TEXT_PRI, weight=600),
            ],
        )
        ev2 = frame(
            "Rev_Ev2", 148, 38, "vertical", gap=0, padding=[3, 8], radius=8,
            fill=solid("#2D1D06"), border=stroke(GOLD, 1.2), x=156, y=2,
            children=[
                txt("Rev2T", "9月 米雇用・CPI", size=12, color=GOLD_SOFT, weight=700),
                num("Rev2D", "+18.7万 CPI+3.7%", size=12, color=TEXT_PRI, weight=600),
            ],
        )
        layers.extend([ev1, ev2])
        layers.append(rect("Stem_R1", 2, 74, solid(ROSE), x=85, y=40))
        layers.append(ellipse("Dot_R1", 8, 8, solid(ROSE), x=82, y=110))
        layers.append(rect("Stem_R2", 2, 90, solid(GOLD_SOFT), x=193, y=40))
        layers.append(ellipse("Dot_R2", 8, 8, solid(GOLD_SOFT), x=190, y=126))

    elif mode == "bond":
        # Bond yield/price downtrend as yields surge to 4.38% ($86.4 -> $84.12)
        candles = [
            (10, 114, 134, 119, 129, True), (26, 116, 136, 121, 131, False),
            (42, 120, 140, 124, 135, False), (58, 118, 138, 122, 132, True),
            (74, 124, 146, 128, 140, False), (90, 128, 150, 132, 144, False),
            (106, 134, 156, 138, 150, False), (122, 138, 160, 142, 153, False),
            (138, 136, 158, 140, 151, True), (154, 142, 164, 146, 157, False),
            (170, 146, 170, 150, 164, False), (186, 150, 174, 155, 168, False),
            (202, 154, 178, 159, 171, False), (218, 158, 182, 163, 175, False),
            (234, 160, 184, 165, 176, True),
        ]
        sma_pts = [(14, 124), (62, 131), (110, 144), (158, 154), (206, 165), (238, 170)]
        y_ticks = [(96, "$90.0", None), (132, "$87.0", None), (168, "$84.1", CYAN), (198, "$81.0", None)]
        x_ticks = [("3/01", 6), ("4/03", 70), ("5/01", 132), ("6/01", 196), ("6/30", 252)]
        ev1 = frame(
            "Ev_Fomc", 148, 38, "vertical", gap=0, padding=[3, 8], radius=8,
            fill=solid("#2B0F1A"), border=stroke(ROSE, 1.2), x=4, y=2,
            children=[
                txt("EvB1T", "5/03 FOMC利上げ", size=12, color=ROSE, weight=700),
                txt("EvB1D", "FF金利 5.25%到達", size=12, color=TEXT_PRI, weight=600),
            ],
        )
        ev2 = frame(
            "Ev_Cpn", 150, 38, "vertical", gap=0, padding=[3, 8], radius=8,
            fill=solid("#062925"), border=stroke(TEAL, 1.2), x=156, y=2,
            children=[
                txt("EvB2T", "5/15 半年利払", size=12, color=TEAL, weight=700),
                num("EvB2D", "利回り YTM 4.38%", size=12, color=TEXT_PRI, weight=600),
            ],
        )
        layers.extend([ev1, ev2])
        layers.append(rect("Stem_B1", 2, 94, solid(ROSE), x=141, y=40))
        layers.append(ellipse("Dot_B1", 8, 8, solid(ROSE), x=138, y=132))

    else:
        # FX / Fund variant (144.30 USD/JPY uptrend)
        candles = [
            (10, 180, 198, 184, 194, True), (26, 172, 192, 177, 187, True),
            (42, 176, 196, 181, 191, False), (58, 166, 188, 170, 182, True),
            (74, 158, 180, 163, 174, True), (90, 162, 182, 167, 176, False),
            (106, 150, 172, 155, 166, True), (122, 144, 166, 149, 160, True),
            (138, 146, 164, 150, 159, False), (154, 136, 158, 141, 151, True),
            (170, 128, 150, 133, 144, True), (186, 122, 144, 127, 138, True),
            (202, 118, 140, 122, 134, True), (218, 114, 134, 118, 129, True),
            (234, 110, 130, 114, 125, True),
        ]
        sma_pts = [(14, 188), (62, 176), (110, 162), (158, 149), (206, 133), (238, 123)]
        y_ticks = [(96, "148.0", None), (122, "144.3", CYAN), (160, "138.0", None), (196, "132.0", None)]
        x_ticks = [("3/01", 6), ("4/03", 70), ("5/01", 132), ("6/01", 196), ("6/30", 252)]
        ev1 = frame(
            "Ev_BOJ", 150, 38, "vertical", gap=0, padding=[3, 8], radius=8,
            fill=solid("#2D1D06"), border=stroke(GOLD, 1.2), x=4, y=2,
            children=[
                txt("EvF1T", "4/28 日銀政策会合", size=12, color=GOLD_SOFT, weight=700),
                txt("EvF1D", "YCC維持・円安加速", size=12, color=TEXT_PRI, weight=600),
            ],
        )
        ev2 = frame(
            "Ev_Verb", 150, 38, "vertical", gap=0, padding=[3, 8], radius=8,
            fill=solid("#2B0F1A"), border=stroke(ROSE, 1.2), x=156, y=2,
            children=[
                txt("EvF2T", "6/27 政府口先介入", size=12, color=ROSE, weight=700),
                num("EvF2D", "144円台で警戒感", size=12, color=TEXT_PRI, weight=600),
            ],
        )
        layers.extend([ev1, ev2])
        layers.append(rect("Stem_Fx1", 2, 110, solid(GOLD_SOFT), x=109, y=40))
        layers.append(ellipse("Dot_Fx1", 8, 8, solid(GOLD_SOFT), x=106, y=146))
        layers.append(rect("Stem_Fx2", 2, 74, solid(ROSE), x=221, y=40))
        layers.append(ellipse("Dot_Fx2", 8, 8, solid(ROSE), x=218, y=110))

    # Solid opaque Future Curtain cleanly separated from grid lines
    if show_future_curtain:
        curtain = frame(
            "FutureCurtain", 54, 174, "vertical", gap=4, padding=4, align="center", justify="center",
            radius=10, fill=solid("#172236"), border=stroke("#334155", 1.0),
            x=plot_r - 58, y=88,
            children=[
                icon("CurtIc", "eye-off", 16, TEXT_MUTED),
                txt("CurtT1", "未踏", size=12, color=TEXT_SEC, weight=700, align="center"),
                num("CurtT2", "7/03-", size=12, color=TEXT_MUTED, weight=600, align="center"),
            ],
        )
        layers.append(curtain)

    # Grid lines stop BEFORE FutureCurtain so they NEVER pierce the curtain
    for yt in y_ticks:
        yy, label, col_opt = yt
        col = col_opt if col_opt else TEXT_MUTED
        layers.append(rect(f"Grid_{label}", grid_w, 1.0, solid(col_opt if col_opt else "#1E293B"), x=4, y=yy + 7, opacity=0.65 if col_opt else 1.0))
        layers.append(num(f"Y_{label}", label, size=12, color=col, weight=700 if col_opt else 600, align="right", width=54, growth="fixed-width", x=plot_r - 2, y=yy))

    for dt_lbl, xx in x_ticks:
        layers.append(num(f"X_{dt_lbl}", dt_lbl, size=12, color=TEXT_MUTED, weight=600, x=xx, y=268))

    # Bounded SMA25 curve + Candles + Volume (y=236..264)
    min_sx, max_sx = min(px for px, _ in sma_pts), max(px for px, _ in sma_pts)
    min_sy, max_sy = min(py for _, py in sma_pts), max(py for _, py in sma_pts)
    sma_d = "M " + " L ".join(f"{sx - min_sx} {sy - min_sy}" for sx, sy in sma_pts)
    layers.append(path("SMA25Curve", sma_d, max_sx - min_sx, max(4, max_sy - min_sy), GOLD, 2.0, x=min_sx, y=min_sy))
    for idx, (cx, high, low, top, bot, up) in enumerate(candles):
        c_col = TEAL if up else ROSE
        layers.append(rect(f"Wick_{idx}", 2, low - high, solid(c_col), x=cx + 3, y=high))
        layers.append(rect(f"Body_{idx}", 8, max(8, bot - top), solid(c_col), radius=2, x=cx, y=top))
        vol_h = 8 + ((idx * 5) % 16)
        layers.append(rect(f"Vol_{idx}", 8, vol_h, solid("rgba(16,185,129,0.55)" if up else "rgba(251,113,133,0.55)"), radius=1, x=cx, y=262 - vol_h))

    return frame(name, role="chart", width="fill_container", height=height, layout="none", clip=True, children=layers)


def build_equity_curve_chart(
    width: float = 356,
    height: float = 132,
    principal_end_man: float = 353.0,
    dca_end_man: float = 424.3,
    player_end_man: float = 449.1,
    y_max_man: float = 500.0,
    y_min_man: float = 100.0,
    x_dates: list[str] | None = None,
) -> dict[str, Any]:
    """Uniform equal-interval Y-axis equity chart with mathematically proportional paths."""
    y_mid_man = (y_max_man + y_min_man) / 2.0

    def val_y(v: float) -> float:
        return round(96.0 - ((v - y_min_man) / max(1.0, y_max_man - y_min_man)) * 76.0, 1)

    pts_p = [(14, val_y(y_min_man)), (100, val_y(y_min_man + (principal_end_man - y_min_man) * 0.33)), (190, val_y(y_min_man + (principal_end_man - y_min_man) * 0.67)), (280, val_y(principal_end_man))]
    pts_d = [(14, val_y(y_min_man)), (100, val_y(y_min_man + (dca_end_man - y_min_man) * 0.30)), (190, val_y(y_min_man + (dca_end_man - y_min_man) * 0.64)), (280, val_y(dca_end_man))]
    pts_y = [(14, val_y(y_min_man)), (100, val_y(y_min_man + (player_end_man - y_min_man) * 0.24)), (190, val_y(y_min_man + (player_end_man - y_min_man) * 0.68)), (280, val_y(player_end_man))]

    def bounded_curve(cname: str, pts: list[tuple[float, float]], col: str, sw: float) -> dict[str, Any]:
        mx, xx = min(p[0] for p in pts), max(p[0] for p in pts)
        my, xy = min(p[1] for p in pts), max(p[1] for p in pts)
        d = "M " + " L ".join(f"{px - mx:.1f} {py - my:.1f}" for px, py in pts)
        return path(cname, d, max(4.0, xx - mx), max(4.0, xy - my), col, sw, x=mx, y=my)

    dates = x_dates or ["2020/03", "2021/12", "2023/09"]
    children: list[dict[str, Any]] = [
        rect("EqG1", 272, 1, solid("#1E293B"), x=12, y=20),
        num("EqY1", f"¥{int(y_max_man)}万", size=12, color=TEXT_MUTED, x=292, y=12),
        rect("EqG2", 272, 1, solid("#1E293B"), x=12, y=58),
        num("EqY2", f"¥{int(y_mid_man)}万", size=12, color=TEXT_MUTED, x=292, y=50),
        rect("EqG3", 272, 1, solid("#1E293B"), x=12, y=96),
        num("EqY3", f"¥{int(y_min_man)}万", size=12, color=TEXT_MUTED, x=292, y=88),
        bounded_curve("Curve_Prin", pts_p, "#64748B", 2.0),
        bounded_curve("Curve_DCA", pts_d, TEAL, 2.2),
        bounded_curve("Curve_Player", pts_y, GOLD, 3.0),
        num("EqX1", dates[0], size=12, color=TEXT_MUTED, x=12, y=108),
        num("EqX2", dates[1], size=12, color=TEXT_MUTED, x=116, y=108),
        num("EqX3", dates[2], size=12, color=TEXT_MUTED, x=224, y=108),
    ]
    return frame("EquityCurveChart", role="chart", width="fill_container", height=height, layout="none", fill=solid(SURFACE_DEEP), radius=12, children=children)


def swatch_legend_row() -> dict[str, Any]:
    def item(lid: str, label: str, color: str) -> dict[str, Any]:
        return frame(lid, "fit_content", "fit_content", "horizontal", gap=6, align="center", children=[
            rect(f"{lid}_Sw", 16, 3, solid(color), radius=2),
            txt(f"{lid}_Txt", label, size=12, color=TEXT_SEC, weight=600),
        ])

    return frame(
        name="BenchmarkLegendRow",
        width="fill_container",
        height="fit_content",
        layout="horizontal",
        gap=16,
        align="center",
        children=[item("LgYou", "あなた", GOLD), item("LgDca", "定額積立", TEAL), item("LgPri", "累計元本", "#64748B")],
    )
