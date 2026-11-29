from typing import Any
from mockup_core import (
    BG, BORDER, BORDER_BRIGHT, CYAN, GOLD, GOLD_BG, GOLD_SOFT, H, ON_DARK_BTN, ON_GOLD, ROSE, ROSE_BG,
    SIM, SURFACE, SURFACE_ALT, SURFACE_DEEP, TEAL, TEAL_BG, TEAL_BTN, TEXT_MUTED, TEXT_PRI, TEXT_SEC,
    VIOLET_BORDER, VIOLET_DEEP, VIOLET_SOFT, VIOLET_TOP, W, X_STEP, Y_STEP,
    android_gesture_bar, android_status_bar, btn, build_candlestick_chart_canvas, build_equity_curve_chart,
    frame, icon, icon_btn, lin_grad, num, pill, rect, screen_root, solid, sticky_footer, stroke, swatch_legend_row,
    top_app_bar, txt,
)


def build_11_title_completed_full() -> dict[str, Any]:
    """Row 3 Col 0: Completed save slot state + full 3-slot overwrite modal."""
    dim_title = frame(
        name="TitleFullSlotsBg", width=W, height=H, layout="vertical", x=0, y=0, opacity=0.35,
        children=[
            frame("S11_St", width=W, height=32, layout="horizontal"),
            frame("S11_Body", "fill_container", "fill_container", "vertical", gap=10, padding=[16, 16], children=[
                frame("S11_Slot1", "fill_container", "fit_content", "vertical", gap=6, padding=[12, 14], radius=16, fill=solid(SURFACE), border=stroke(GOLD, 1.5), children=[
                    frame("S11_S1Top", "fill_container", "fit_content", "horizontal", justify="space_between", align="center", children=[
                        txt("S11_S1N", "2008年 リーマン危機〜回復", size=14, color=TEXT_PRI, weight=700),
                        pill("S11_S1B", "完走・結果閲覧可", GOLD_BG, GOLD_SOFT, glyph="award", border_color=GOLD),
                    ]),
                    num("S11_S1V", "¥6,842,500 (+62.5%・再開不可)", size=13, color=GOLD_SOFT, weight=700),
                ]),
                frame("S11_Slot2", "fill_container", "fit_content", "vertical", gap=6, padding=[12, 14], radius=16, fill=solid(SURFACE), border=stroke(ROSE, 1.2), children=[
                    frame("S11_S2Top", "fill_container", "fit_content", "horizontal", justify="space_between", align="center", children=[
                        txt("S11_S2N", "2020年 コロナ〜AI相場編", size=14, color=TEXT_PRI, weight=700),
                        pill("S11_S2B", "リタイア終了", ROSE_BG, ROSE, glyph="flag", border_color=ROSE),
                    ]),
                    num("S11_S2V", "¥4,285,400 (+24.2%・PDF閲覧のみ)", size=13, color=TEXT_SEC, weight=700),
                ]),
            ]),
        ],
    )
    scrim = rect("S11_Scrim", W, H, solid("rgba(5, 9, 20, 0.72)"), x=0, y=0)

    def slot_choice(cid: str, title: str, tag: str, eq: str, selected: bool = False) -> dict[str, Any]:
        return frame(
            name=cid, width="fill_container", height=58, layout="horizontal", gap=8, padding=[0, 12],
            align="center", justify="space_between", radius=12,
            fill=solid(GOLD_BG if selected else SURFACE_DEEP),
            border=stroke(GOLD if selected else BORDER, 1.5 if selected else 1.2),
            children=[
                frame(f"{cid}_L", "fill_container", "fit_content", "vertical", gap=2, children=[
                    txt(f"{cid}_T", title, size=13, color=TEXT_PRI, weight=700, width="fill_container", growth="fixed-width"),
                    num(f"{cid}_Eq", eq, size=12, color=GOLD_SOFT if selected else TEXT_MUTED, weight=600),
                ]),
                pill(f"{cid}_P", tag, GOLD if selected else SURFACE, ON_GOLD if selected else TEXT_SEC),
            ],
        )

    modal = frame(
        name="OverwriteChooserModal", width=364, height="fit_content", layout="vertical", gap=12,
        padding=[18, 18], radius=20, fill=solid(SURFACE), border=stroke(GOLD, 1.5), x=24, y=236,
        children=[
            frame("OwHdr", "fill_container", "fit_content", "horizontal", gap=8, align="center", children=[
                icon("OwIc", "shield-alert", 20, GOLD_SOFT),
                txt("OwTitle", "全3枠使用中：上書き先を選択", size=16, color="#FFFFFF", weight=700),
            ]),
            txt("OwDesc", "新規データを開始するため、削除して上書きするスロットを選んでください。", size=12, color=TEXT_SEC, width="fill_container", growth="fixed-width"),
            slot_choice("OwS1", "枠1: 2008 リーマン編 (完走済)", "上書き対象", "¥6,842,500 ・ RANK S", True),
            slot_choice("OwS2", "枠2: 2020 コロナ〜AI編 (リタイア)", "完結記録", "¥4,285,400 ・ TURN 42"),
            slot_choice("OwS3", "枠3: 2026 リアルタイム (進行中)", "進行中", "¥1,482,300 ・ TURN 7"),
            frame("OwBtns", "fill_container", 48, "horizontal", gap=8, children=[
                btn("OwCancel", "戻る", solid(SURFACE_DEEP), TEXT_PRI, height=48, radius=12, border_color=BORDER, size=14),
                btn("OwConfirm", "枠1を上書き開始", solid(GOLD), ON_GOLD, height=48, radius=12, size=14, weight=800),
            ]),
        ],
    )
    return screen_root("11_Title_Completed_Full", "/title-overwrite", 0, Y_STEP * 2, [android_status_bar(x=0, y=0), android_gesture_bar(x=0, y=H - 24), modal, scrim, dim_title], layout="none")


def build_12_setup_realtime_custom() -> dict[str, Any]:
    """Row 3 Col 1: 02 Setup Variants (Realtime mode locking historical presets + Custom date picker modal)."""
    dim_bg = frame(
        name="SetupRealtimeBg", width=W, height=H, layout="vertical", x=0, y=0, opacity=0.42,
        children=[
            frame("S12_St", width=W, height=32, layout="horizontal"),
            top_app_bar("舞台とルール設定", back_btn=True, pause_btn=False, right_extra=[pill("S12_Badge", "リアルタイム選択", CYAN, ON_GOLD)]),
            frame("S12_DimBody", "fill_container", "fill_container", "vertical", gap=10, padding=[8, 16], children=[
                frame("S12_Modes", "fill_container", 52, "horizontal", gap=8, children=[
                    btn("S12_Hist", "歴史リプレイ", solid(SURFACE), TEXT_MUTED, height=48, radius=12, border_color=BORDER, size=13, opacity=0.5),
                    btn("S12_Real", "リアルタイム", solid(TEAL_BG), TEAL, height=48, radius=12, border_color=CYAN, size=13, weight=700),
                ]),
                frame("S12_LockBanner", "fill_container", 54, "horizontal", gap=8, padding=[0, 12], align="center", radius=12, fill=solid(SURFACE_DEEP), border=stroke(BORDER, 1.0), children=[
                    icon("S12_Lk", "lock", 16, GOLD_SOFT),
                    txt("S12_LkT", "現在日 2026/11/27 から実時刻で進行（年代指定は無効）", size=12, color=TEXT_SEC),
                ]),
            ]),
        ],
    )
    scrim = rect("S12_Scrim", W, H, solid("rgba(5, 9, 20, 0.72)"), x=0, y=0)
    picker_modal = frame(
        name="CustomDateRangeModal", width=364, height="fit_content", layout="vertical", gap=12,
        padding=[18, 18], radius=20, fill=solid(SURFACE), border=stroke(CYAN, 1.5), x=24, y=224,
        children=[
            frame("PkHdr", "fill_container", "fit_content", "horizontal", justify="space_between", align="center", children=[
                txt("PkTitle", "任意開始日・終了日を指定", size=16, color="#FFFFFF", weight=700),
                pill("PkHistTag", "歴史リプレイ専用", TEAL_BG, TEAL, border_color=TEAL),
            ]),
            frame("PkStartRow", "fill_container", 54, "horizontal", padding=[0, 12], align="center", justify="space_between", radius=12, fill=solid(SURFACE_DEEP), border=stroke(CYAN, 1.2), children=[
                txt("PkSL", "開始日 (2008〜)", size=12, color=TEXT_MUTED),
                num("PkSV", "2015 / 01 / 05", size=15, color=CYAN, weight=800),
            ]),
            frame("PkEndRow", "fill_container", 54, "horizontal", padding=[0, 12], align="center", justify="space_between", radius=12, fill=solid(SURFACE_DEEP), border=stroke(BORDER_BRIGHT, 1.2), children=[
                txt("PkEL", "終了日 (最大現在迄)", size=12, color=TEXT_MUTED),
                num("PkEV", "2024 / 12 / 30", size=15, color=TEXT_PRI, weight=700),
            ]),
            frame("PkTurnEst", "fill_container", "fit_content", "horizontal", padding=[8, 12], justify="space_between", radius=10, fill=solid(TEAL_BG), border=stroke(TEAL, 1.0), children=[
                txt("PkTE_L", "推定ターン数（1カ月周期）", size=12, color=TEXT_SEC),
                num("PkTE_V", "119 ターン", size=13, color=TEAL, weight=800),
            ]),
            frame("PkBtns", "fill_container", 48, "horizontal", gap=8, children=[
                btn("PkCancel", "キャンセル", solid(SURFACE_DEEP), TEXT_PRI, height=48, radius=12, border_color=BORDER, size=14),
                btn("PkApply", "この期間で設定", solid(CYAN), ON_GOLD, height=48, radius=12, size=14, weight=800),
            ]),
        ],
    )
    return screen_root("12_Setup_Realtime_Custom", "/setup-custom-picker", X_STEP, Y_STEP * 2, [android_status_bar(x=0, y=0), android_gesture_bar(x=0, y=H - 24), picker_modal, scrim, dim_bg], layout="none")


def build_13_setup_capital_bonus_modal() -> dict[str, Any]:
    """Row 3 Col 2: Capital total funding forecast + Same-month Salary+Bonus merge rule + Step editor modal."""
    dim_bg = frame(
        name="CapBg", width=W, height=H, layout="vertical", x=0, y=0, opacity=0.42,
        children=[
            frame("S13_St", width=W, height=32, layout="horizontal"),
            top_app_bar("軍資金と増額プラン", back_btn=True, pause_btn=False),
            frame("S13_PreviewCard", "fill_container", "fit_content", "vertical", gap=6, padding=[14, 16], radius=16, fill=solid(TEAL_BG), border=stroke(TEAL, 1.5), children=[
                txt("S13_PT", "期間合計 総投入予定元本（70ターン）", size=13, color=TEAL, weight=700),
                num("S13_PV", "¥6,480,000（初期100万 + 積立498万 + 臨時50万）", size=13, color=TEXT_PRI, weight=700),
                txt("S13_PMerge", "24カ月目は基本+8万とボーナス+50万を合算(+¥580,000)", size=12, color=GOLD_SOFT),
            ]),
        ],
    )
    scrim = rect("S13_Scrim", W, H, solid("rgba(5, 9, 20, 0.72)"), x=0, y=0)
    edit_modal = frame(
        name="SurplusStepModal", width=364, height="fit_content", layout="vertical", gap=12,
        padding=[18, 18], radius=20, fill=solid(SURFACE), border=stroke(GOLD, 1.5), x=24, y=224,
        children=[
            txt("SmTitle", "増額ステップ・臨時投入を追加", size=16, color="#FFFFFF", weight=700),
            frame("SmKind", "fill_container", 48, "horizontal", gap=8, children=[
                btn("SmRec", "毎月ステップ増額", solid(SURFACE_DEEP), TEXT_SEC, height=48, radius=10, border_color=BORDER, size=13),
                btn("SmOne", "ボーナス単発", solid(GOLD_BG), GOLD_SOFT, height=48, radius=10, border_color=GOLD, size=13, weight=700),
            ]),
            frame("SmMRow", "fill_container", 54, "horizontal", padding=[0, 12], align="center", justify="space_between", radius=12, fill=solid(SURFACE_DEEP), border=stroke(BORDER_BRIGHT, 1.2), children=[
                txt("SmML", "実行月（経過月数）", size=12, color=TEXT_MUTED),
                num("SmMV", "24 カ月目", size=15, color=CYAN, weight=800),
            ]),
            frame("SmARow", "fill_container", 54, "horizontal", padding=[0, 12], align="center", justify="space_between", radius=12, fill=solid(SURFACE_DEEP), border=stroke(GOLD, 1.2), children=[
                txt("SmAL", "投入金額（円）", size=12, color=TEXT_MUTED),
                num("SmAV", "+¥500,000", size=18, color=GOLD_SOFT, weight=800),
            ]),
            txt("SmMergeHint", "同月の定期積立 (+¥80,000) と自動合算し +¥580,000 を投入", size=12, color=TEAL, width="fill_container", growth="fixed-width"),
            frame("SmBtns", "fill_container", 48, "horizontal", gap=8, children=[
                btn("SmCancel", "閉じる", solid(SURFACE_DEEP), TEXT_PRI, height=48, radius=12, border_color=BORDER, size=14),
                btn("SmSave", "プランに保存", solid(TEAL_BTN), ON_DARK_BTN, height=48, radius=12, size=14, weight=800),
            ]),
        ],
    )
    return screen_root("13_Setup_Capital_BonusModal", "/setup-capital-modal", X_STEP * 2, Y_STEP * 2, [android_status_bar(x=0, y=0), android_gesture_bar(x=0, y=H - 24), edit_modal, scrim, dim_bg], layout="none")


def build_14_pause_rules_and_commit_confirm() -> dict[str, Any]:
    """Row 3 Col 3: Rule & Surplus Plan inspection modal launched from Pause Menu."""
    dim_bg = frame(
        name="S14_Bg", width=W, height=H, layout="vertical", x=0, y=0, opacity=0.35,
        children=[
            frame("S14_St", width=W, height=32, layout="horizontal"),
            top_app_bar("ポーズ・中断メニュー", back_btn=False, pause_btn=True),
        ],
    )
    scrim = rect("S14_Scrim", W, H, solid("rgba(5, 9, 20, 0.78)"), x=0, y=0)
    modal = frame(
        name="RuleAndPlanModal", width=364, height="fit_content", layout="vertical", gap=10,
        padding=[18, 18], radius=20, fill=solid(SURFACE), border=stroke(BORDER_BRIGHT, 1.5), x=24, y=184,
        children=[
            frame("RmHdr", "fill_container", "fit_content", "horizontal", justify="space_between", align="center", children=[
                txt("RmTitle", "適用ルール・増額プラン確認", size=16, color="#FFFFFF", weight=700),
                pill("RmLock", "変更不可", GOLD_BG, GOLD_SOFT, glyph="lock", border_color=GOLD),
            ]),
            frame("RmRuleBox", "fill_container", "fit_content", "vertical", gap=4, padding=[10, 12], radius=12, fill=solid(SURFACE_DEEP), border=stroke(BORDER, 1.0), children=[
                txt("RmR1", "舞台：歴史リプレイ 2020年 コロナ〜AI相場編", size=12, color=TEXT_PRI, weight=700),
                txt("RmR2", "期間：2020/03/02 〜 2025/12/30（1カ月周期）", size=12, color=TEXT_SEC),
                txt("RmR3", "ルール：③ 信用・FX有効（株3.3x / FX25x・追証100%）", size=12, color=VIOLET_SOFT),
            ]),
            frame("RmCapBox", "fill_container", "fit_content", "vertical", gap=4, padding=[10, 12], radius=12, fill=solid(SURFACE_DEEP), border=stroke(BORDER, 1.0), children=[
                txt("RmC1", "初期軍資金：¥1,000,000（現在累計元本 ¥3,450,000）", size=12, color=GOLD_SOFT, weight=700),
                txt("RmC2", "1〜12M +¥50,000/月 ／ 13M〜 +¥80,000/月", size=12, color=TEXT_SEC),
                txt("RmC3", "24M ボーナス +¥500,000（同月合計 +¥580,000）", size=12, color=CYAN),
            ]),
            frame("RmLockNotice", "fill_container", "fit_content", "horizontal", gap=8, padding=[10, 12], align="center", radius=12, fill=solid(TEAL_BG), border=stroke(TEAL, 1.2), children=[
                icon("RmLkIc", "shield", 16, TEAL),
                txt("RmLkT", "各ターンの確定後は過去ターンに戻れない鉄人設定が有効です。", size=12, color=TEXT_PRI, width=278, growth="fixed-width"),
            ]),
            btn("RmCloseBtn", "ポーズメニューへ戻る", solid(TEAL_BTN), ON_DARK_BTN, height=48, radius=12, size=14),
        ],
    )
    return screen_root("14_Pause_RulesModal", "/pause-rules", X_STEP * 3, Y_STEP * 2, [android_status_bar(x=0, y=0), android_gesture_bar(x=0, y=H - 24), modal, scrim, dim_bg], layout="none")


def build_15_final_retired_early() -> dict[str, Any]:
    """Row 3 Col 4: Early retirement branch from Pause Menu (TURN 42 retired ending)."""
    topbar = top_app_bar("最終戦績レポート（リタイア終了）", back_btn=False, pause_btn=False, title_color=ROSE, subtitle="TURN 42 時点記録確定・再開不可")
    hero = frame(
        name="RetireRankHero", width="fill_container", height="fit_content", layout="vertical", gap=10,
        padding=[14, 16], radius=18, fill=lin_grad(145, [(0.0, "#1E293B"), (1.0, "#2B0F1A")]), border=stroke(ROSE, 1.5),
        children=[
            frame("RtTop", "fill_container", "fit_content", "horizontal", justify="space_between", align="center", children=[
                frame("RtL", "fill_container", "fit_content", "vertical", gap=3, children=[
                    pill("RtBadge", "TURN 42 リタイア終了・1カ月・③", ROSE_BG, ROSE, glyph="flag", border_color=ROSE),
                    txt("RtPeriod", "2020/03/02 〜 2023/06/30 (途中終了)", size=12, color=TEXT_SEC, weight=600),
                ]),
                frame("RtRank", 76, 76, "vertical", align="center", justify="center", radius=14, fill=solid(CYAN), children=[
                    txt("RtRL", "RANK", size=12, color=ON_GOLD, weight=800),
                    num("RtRC", "A", size=28, color=ON_GOLD, weight=800),
                ]),
            ]),
            frame("RtEqBox", "fill_container", "fit_content", "horizontal", padding=[10, 12], align="center", justify="space_between", radius=12, fill=solid(SURFACE_DEEP), children=[
                frame("RtEL", "fit_content", "fit_content", "vertical", gap=1, children=[
                    txt("RtELL", "リタイア確定総資産", size=12, color=TEXT_MUTED),
                    num("RtELV", f"¥{SIM['t42_equity']:,}", size=24, color="#FFFFFF", weight=800),
                ]),
                frame("RtER", "fit_content", "fit_content", "vertical", gap=1, align="end", children=[
                    txt("RtERL", f"累計元本 ¥{SIM['t42_principal']:,}", size=12, color=TEXT_MUTED),
                    num("RtERV", f"純益 {SIM['t42_pct']}", size=15, color=TEAL, weight=800),
                ]),
            ]),
        ],
    )
    curve = frame(
        name="RetireCurveCard", width="fill_container", height="fit_content", layout="vertical", gap=6,
        padding=[10, 14], radius=14, fill=solid(SURFACE), border=stroke(BORDER, 1.2),
        children=[
            txt("RcHdr", "リタイア時点までの資産推移（42期）", size=13, color=TEXT_PRI, weight=700),
            swatch_legend_row(),
            build_equity_curve_chart(principal_end_man=345.0, dca_end_man=402.0, player_end_man=428.5, y_max_man=500.0, y_min_man=100.0, x_dates=["2020/03", "2021/10", "2023/06"]),
        ],
    )
    costs = frame(
        name="RetireCostCard", width="fill_container", height="fit_content", layout="vertical", gap=4, padding=[10, 14], radius=14, fill=solid(SURFACE), border=stroke(BORDER, 1.2),
        children=[
            txt("RtCsHdr", "リタイア時コスト・課税集計", size=13, color=TEXT_PRI, weight=700),
            frame("RtCsR1", "fill_container", "fit_content", "horizontal", justify="space_between", children=[
                txt("RtCs1L", "売買手数料・スプレッド計", size=12, color=TEXT_SEC),
                num("RtCs1V", "-¥61,200", size=13, color=ROSE, weight=700),
            ]),
            frame("RtCsR2", "fill_container", "fit_content", "horizontal", justify="space_between", children=[
                txt("RtCs2L", "譲渡益・配当課税 (20.315%)", size=12, color=TEXT_SEC),
                num("RtCs2V", "-¥158,400", size=13, color=ROSE, weight=700),
            ]),
        ],
    )
    body = frame("RetireBody", "fill_container", "fill_container", "vertical", gap=10, padding=[8, 14, 8, 14], children=[hero, curve, costs])
    footer = sticky_footer([
        btn("RtPdfBtn", "リタイア時点レポート（PDF）保存", solid(GOLD), ON_GOLD, glyph="download", height=52, size=14, weight=800),
        btn("RtTitleBtn", "タイトルへ戻る", solid(SURFACE), TEXT_PRI, glyph="home", height=48, radius=12, border_color=BORDER_BRIGHT, size=13),
    ])
    return screen_root("15_Final_Retired_Early", "/final-retired", X_STEP * 4, Y_STEP * 2, [android_status_bar(), topbar, body, footer, android_gesture_bar(solid(SURFACE_DEEP))])


def build_16_market_bond() -> dict[str, Any]:
    """Row 4 Col 0: Existing Sovereign Bond battlefield layout (Yield YTM, coupon, maturity, accrued interest)."""
    rail = frame("BondChipRail", "fill_container", 48, "horizontal", gap=8, padding=[0, 14], align="center", children=[
        btn("B_US10Y", "米10Y_31 (4.38%)", solid(GOLD), ON_GOLD, width=142, height=48, radius=12, size=12, weight=800),
        btn("B_US20Y", "米20Y_43", solid(SURFACE), TEXT_PRI, width=102, height=48, radius=12, border_color=BORDER, size=12),
        btn("B_JGB10", "日本10Y_33", solid(SURFACE), TEXT_PRI, width=110, height=48, radius=12, border_color=BORDER, size=12),
    ])
    qcard = frame("BondQuoteCard", "fill_container", "fit_content", "vertical", gap=5, padding=[10, 14], radius=14, fill=solid(SURFACE), border=stroke(CYAN, 1.2), children=[
        frame("BqTop", "fill_container", "fit_content", "horizontal", justify="space_between", align="center", children=[
            txt("BqName", "米国10年既発国債 (31/05満期)", size=14, color=TEXT_PRI, weight=700),
            num("BqPrice", "$84.12", size=20, color="#FFFFFF", weight=800),
        ]),
        frame("BqSpecs", "fill_container", "fit_content", "horizontal", justify="space_between", children=[
            num("BqYtm", "最終利回り YTM 4.38%", size=13, color=CYAN, weight=800),
            num("BqCpn", "表面 1.625% ｜ 残存7.9年", size=12, color=TEXT_SEC, weight=600),
        ]),
        txt("BqAccr", "次回利払 11/15（半年毎）｜ 経過利子 $0.20 / 額面$100", size=12, color=GOLD_SOFT, width="fill_container", growth="fixed-width"),
    ])
    ccard = frame("BondChartCard", "fill_container", "fit_content", "vertical", gap=6, padding=[8, 10, 10, 10], radius=16, fill=solid(SURFACE), border=stroke(BORDER, 1.5), children=[
        frame("BcHdr", "fill_container", "fit_content", "horizontal", justify="space_between", children=[
            txt("BcHT", "既発国債 理論価格推移（YTM連動）", size=13, color=TEXT_PRI, weight=700),
            pill("BcRule", "半年利払インカム", TEAL_BG, TEAL, border_color=TEAL),
        ]),
        build_candlestick_chart_canvas("BondChartCanvas", 364, 286, True, "bond"),
    ])
    pcard = frame("BondPosCard", "fill_container", "fit_content", "vertical", gap=4, padding=[10, 14], radius=14, fill=solid(SURFACE), border=stroke(BORDER, 1.2), children=[
        txt("BpT", "米10Y_31 保有・発注ステータス", size=13, color=TEXT_PRI, weight=700),
        num("BpV", "待機予約：買 額面$2,000（概算 ¥272,800・手数料込）", size=12, color=GOLD_SOFT, weight=700),
    ])
    body = frame("BondBody", "fill_container", "fill_container", "vertical", gap=8, padding=[4, 14, 6, 14], children=[qcard, ccard, pcard])
    footer = sticky_footer([
        txt("BondHint", "既発国債は現物取引（レバレッジ不可）｜ 額面$1,000単位", size=12, color=TEXT_MUTED, width="fill_container", growth="fixed-width", align="center"),
        frame("BondActs", "fill_container", 48, "horizontal", gap=8, children=[
            btn("B_Buy", "買い（額面指定）", solid(TEAL_BTN), ON_DARK_BTN, height=48, radius=12, size=14),
            btn("B_Sell", "売決済（保有なし）", solid(SURFACE_DEEP), TEXT_MUTED, height=48, radius=12, border_color=BORDER, size=14, opacity=0.45),
        ]),
    ])
    return screen_root("16_Market_Bond_YTM", "/market-bond", 0, Y_STEP * 3, [android_status_bar(), top_app_bar("既発国債 戦場", True, True, [pill("BDate", "2023/06/30", SURFACE, GOLD_SOFT, border_color=BORDER_BRIGHT)]), rail, body, footer, android_gesture_bar(solid(SURFACE_DEEP))])


def build_17_market_fund() -> dict[str, Any]:
    """Row 4 Col 1: Mutual Fund NAV view + Rule ① (Spot Only: Short/Doten disabled cleanly)."""
    rail = frame("FundChipRail", "fill_container", 48, "horizontal", gap=8, padding=[0, 14], align="center", children=[
        btn("Fn_AC", "オルカン", solid(GOLD), ON_GOLD, width=106, height=48, radius=12, size=13, weight=800),
        btn("Fn_SP", "eMAXIS米国", solid(SURFACE), TEXT_PRI, width=124, height=48, radius=12, border_color=BORDER, size=12),
        btn("Fn_TO", "TOPIX連動", solid(SURFACE), TEXT_PRI, width=116, height=48, radius=12, border_color=BORDER, size=12),
    ])
    qcard = frame("FundQuoteCard", "fill_container", "fit_content", "vertical", gap=4, padding=[10, 14], radius=14, fill=solid(SURFACE), border=stroke(BORDER, 1.2), children=[
        frame("FqTop", "fill_container", "fit_content", "horizontal", justify="space_between", align="center", children=[
            txt("FqName", "eMAXIS Slim 全世界株式", size=14, color=TEXT_PRI, weight=700),
            num("FqPrice", "¥21,400", size=20, color="#FFFFFF", weight=800),
        ]),
        frame("FqSub", "fill_container", "fit_content", "horizontal", justify="space_between", children=[
            num("FqUnit", "1万口あたり基準価額 ｜ 信託報酬 0.058%", size=12, color=TEXT_SEC),
            num("FqChg", "+3.9%", size=13, color=TEAL, weight=700),
        ]),
    ])
    ccard = frame("FundChartCard", "fill_container", "fit_content", "vertical", gap=6, padding=[8, 10, 10, 10], radius=16, fill=solid(SURFACE), border=stroke(BORDER, 1.5), children=[
        frame("FcHdr", "fill_container", "fit_content", "horizontal", justify="space_between", children=[
            txt("FcHT", "基準価額・SMA25（約定は当日終値）", size=13, color=TEXT_PRI, weight=700),
            pill("FcRule", "ルール① 現物のみ", SURFACE_DEEP, TEXT_SEC, border_color=BORDER),
        ]),
        build_candlestick_chart_canvas("FundChartCanvas", 364, 286, True, "fund"),
    ])
    pcard = frame("FundPosCard", "fill_container", "fit_content", "vertical", gap=4, padding=[10, 14], radius=14, fill=solid(SURFACE), border=stroke(BORDER, 1.2), children=[
        txt("FpT", "オルカン 現保有状況", size=13, color=TEXT_PRI, weight=700),
        num("FpV", "保有 60.0万口（評価 ¥1,284,000 ｜ 評価損益 +¥224,000）", size=12, color=TEAL, weight=600),
    ])
    body = frame("FundBody", "fill_container", "fill_container", "vertical", gap=8, padding=[4, 14, 6, 14], children=[qcard, ccard, pcard])
    footer = sticky_footer([
        txt("FundRuleNote", "投信・ルール①適用中：買い・保有分からの解約売却のみ可", size=12, color=TEXT_MUTED, width="fill_container", growth="fixed-width", align="center"),
        frame("FundActs", "fill_container", 48, "horizontal", gap=8, children=[
            btn("F_Buy", "購入（口数）", solid(TEAL_BTN), ON_DARK_BTN, height=48, radius=12, size=13),
            btn("F_Sell", "解約売り", solid(SURFACE_ALT), TEXT_PRI, height=48, radius=12, border_color=BORDER_BRIGHT, size=13),
            btn("F_Short", "空売(不可)", solid(SURFACE_DEEP), TEXT_MUTED, height=48, radius=12, border_color=BORDER, size=12, opacity=0.38),
            btn("F_Doten", "ドテン(不可)", solid(SURFACE_DEEP), TEXT_MUTED, height=48, radius=12, border_color=BORDER, size=12, opacity=0.38),
        ]),
    ])
    return screen_root("17_Market_Fund_NAV", "/market-fund", X_STEP, Y_STEP * 3, [android_status_bar(), top_app_bar("投資信託 戦場", True, True, [pill("FDate", "2023/06/30", SURFACE, GOLD_SOFT, border_color=BORDER_BRIGHT)]), rail, body, footer, android_gesture_bar(solid(SURFACE_DEEP))])


def build_18_market_fx() -> dict[str, Any]:
    """Row 4 Col 2: FX Battlefield (no ¥ symbol on exchange rates, swap/margin/leverage clear)."""
    rail = frame("FxChipRail", "fill_container", 48, "horizontal", gap=8, padding=[0, 14], align="center", children=[
        btn("Fx_UJ", "USD/JPY", solid(GOLD), ON_GOLD, width=96, height=48, radius=12, size=13, weight=800),
        btn("Fx_EJ", "EUR/JPY", solid(SURFACE), TEXT_PRI, width=96, height=48, radius=12, border_color=BORDER, size=13),
        btn("Fx_GJ", "GBP/JPY", solid(SURFACE), TEXT_PRI, width=96, height=48, radius=12, border_color=BORDER, size=13),
        btn("Fx_EU", "EUR/USD", solid(SURFACE), TEXT_PRI, width=96, height=48, radius=12, border_color=BORDER, size=13),
    ])
    qcard = frame("FxQuoteCard", "fill_container", "fit_content", "vertical", gap=4, padding=[10, 14], radius=14, fill=solid(SURFACE), border=stroke(BORDER, 1.2), children=[
        frame("FxqTop", "fill_container", "fit_content", "horizontal", justify="space_between", align="center", children=[
            txt("FxqName", "USD/JPY ・ 米ドル/円", size=14, color=TEXT_PRI, weight=700),
            num("FxqPrice", "144.30", size=21, color="#FFFFFF", weight=800),
        ]),
        frame("FxqSub", "fill_container", "fit_content", "horizontal", justify="space_between", children=[
            num("FxqSp", "スプレッド 0.2銭 ｜ 買スワップ +170円/日", size=12, color=CYAN, weight=600),
            num("FxqChg", "+0.82%", size=13, color=TEAL, weight=700),
        ]),
    ])
    ccard = frame("FxChartCard", "fill_container", "fit_content", "vertical", gap=6, padding=[8, 10, 10, 10], radius=16, fill=solid(SURFACE), border=stroke(BORDER, 1.5), children=[
        frame("FxcHdr", "fill_container", "fit_content", "horizontal", justify="space_between", children=[
            txt("FxcHT", "USD/JPY 日足・要人発言・指標", size=13, color=TEXT_PRI, weight=700),
            pill("FxcLev", "最大25x対応", VIOLET_DEEP, VIOLET_SOFT, border_color=VIOLET_BORDER),
        ]),
        build_candlestick_chart_canvas("FxChartCanvas", 364, 286, True, "fx"),
    ])
    pcard = frame("FxPosCard", "fill_container", "fit_content", "vertical", gap=4, padding=[10, 14], radius=14, fill=lin_grad(145, [(0.0, VIOLET_TOP), (1.0, VIOLET_DEEP)]), border=stroke(VIOLET_BORDER, 1.5), children=[
        txt("FxpT", "保有：買 10,000通貨 (証拠金 ¥144,300・実効10.0x)", size=12, color="#FFFFFF", weight=700),
        num("FxpQ", "待機予約：ドテン売 20,000通貨 (証拠金+手数料 ¥289,800)", size=12, color=GOLD_SOFT, weight=700),
    ])
    body = frame("FxBody", "fill_container", "fill_container", "vertical", gap=8, padding=[4, 14, 6, 14], children=[qcard, ccard, pcard])
    footer = sticky_footer([
        txt("FxRuleHint", "適用中：ルール③ 信用・FX（最大レバ25x・追証ライン100%）", size=12, color=VIOLET_SOFT, width="fill_container", growth="fixed-width", align="center"),
        frame("FxActs", "fill_container", 48, "horizontal", gap=8, children=[
            btn("Fx_Buy", "買い", solid(TEAL_BTN), ON_DARK_BTN, height=48, radius=12, size=14),
            btn("Fx_Sell", "売決済", solid(SURFACE_ALT), TEXT_PRI, height=48, radius=12, border_color=BORDER_BRIGHT, size=14),
            btn("Fx_Short", "新規売", solid(SURFACE_ALT), TEXT_PRI, height=48, radius=12, border_color=BORDER_BRIGHT, size=14),
            btn("Fx_Doten", "ドテン", solid(VIOLET_DEEP), "#FFFFFF", height=48, radius=12, border_color=VIOLET_BORDER, size=14),
        ]),
    ])
    return screen_root("18_Market_FX_Spot", "/market-fx", X_STEP * 2, Y_STEP * 3, [android_status_bar(), top_app_bar("為替FX 戦場", True, True, [pill("FxDate", "2023/06/30", SURFACE, GOLD_SOFT, border_color=BORDER_BRIGHT)]), rail, body, footer, android_gesture_bar(solid(SURFACE_DEEP))])


def build_19_portfolio_holdings_tab() -> dict[str, Any]:
    """Row 4 Col 3: Screen 09 Tab 2 - Individual Holdings + FX Margin/Unrealized + Cash = ¥4,491,200 EXACT match."""
    topbar = top_app_bar("戦績・保有詳細", True, True, [pill("HStatsR", "RANK S", GOLD, ON_GOLD, glyph="star")], subtitle=f"TURN {SIM['t43_turn']} ｜ {SIM['t43_date']}")
    subtabs = frame("HSubTabs", "fill_container", 48, "horizontal", gap=8, padding=[0, 14], children=[
        btn("H_Ov", "総評・内訳", solid(SURFACE), TEXT_PRI, height=48, radius=10, border_color=BORDER, size=12),
        btn("H_Hold", "保有銘柄別 (5)", solid(TEAL_BG), TEAL, height=48, radius=10, border_color=TEAL, size=12, weight=700),
        btn("H_Hist", "売買履歴", solid(SURFACE), TEXT_PRI, width=96, height=48, radius=10, border_color=BORDER, size=12),
    ])

    def h_card(hid: str, name: str, sub: str, val: str, subval: str, is_lev: bool = False, is_cash: bool = False) -> dict[str, Any]:
        fill_c = lin_grad(145, [(0.0, VIOLET_TOP), (1.0, VIOLET_DEEP)]) if is_lev else solid(SURFACE_DEEP if is_cash else SURFACE)
        bd_c = stroke(VIOLET_BORDER, 1.5) if is_lev else stroke(CYAN if is_cash else BORDER, 1.2)
        return frame(hid, "fill_container", "fit_content", "horizontal", padding=[9, 12], align="center", justify="space_between", radius=12, fill=fill_c, border=bd_c, children=[
            frame(f"{hid}_L", "fill_container", "fit_content", "vertical", gap=1, children=[
                txt(f"{hid}_T", name, size=13, color="#FFFFFF" if is_lev else TEXT_PRI, weight=700, width="fill_container", growth="fixed-width"),
                txt(f"{hid}_S", sub, size=12, color=VIOLET_SOFT if is_lev else TEXT_MUTED, width="fill_container", growth="fixed-width"),
            ]),
            frame(f"{hid}_R", "fit_content", "fit_content", "vertical", gap=1, align="end", children=[
                num(f"{hid}_V", val, size=13, color=CYAN if is_cash else TEXT_PRI, weight=800),
                num(f"{hid}_P", subval, size=12, color=GOLD_SOFT if is_lev else (TEXT_SEC if is_cash else TEAL), weight=700),
            ]),
        ])

    recon_hdr = frame("HReconHdr", "fill_container", "fit_content", "horizontal", padding=[10, 14], justify="space_between", align="center", radius=14, fill=solid(SURFACE), border=stroke(GOLD, 1.5), children=[
        txt("HrL", "現物+FX純資産+現金 合計", size=13, color=GOLD_SOFT, weight=700),
        num("HrV", f"¥{SIM['t43_equity']:,}", size=18, color="#FFFFFF", weight=800),
    ])
    list_col = frame("HoldingsDetailBody", "fill_container", "fill_container", "vertical", gap=7, padding=[6, 14, 6, 14], children=[
        recon_hdr,
        h_card("Hd_Spy", "SPY・S&P500 ETF", "22株 ｜ 現在 $427.00 (取得 $374.40)", f"¥{SIM['t43_h_spy']:,}", "+18.4%"),
        h_card("Hd_1625", "1625.T 電機精密ETF", "19株 ｜ 買増後平均 ¥35,240", f"¥{SIM['t43_h_1625']:,}", "+9.6%"),
        h_card("Hd_Bond", "米国10年既発国債 (31/05)", "額面 $2,000 ｜ YTM 4.58%", f"¥{SIM['t43_h_bond']:,}", "+¥1,400"),
        h_card("Hd_Fund", "eMAXIS Slim 全世界株式", "60.0万口 ｜ 積立保有", f"¥{SIM['t43_h_fund']:,}", "+21.2%"),
        h_card("Hd_Fx", "USD/JPY 売建玉 (20,000通貨)", "建玉¥2,984,000 ｜ 預託¥288,600 (実効10.0x)", f"純¥{SIM['t43_h_fx_net']:,}", "評価 -¥25,200", is_lev=True),
        h_card("Hd_Cash", "日本円 現金残高（余力）", "次回発注可能額・配当/利払受入後", f"¥{SIM['t43_h_cash']:,}", "組入比 9.6%", is_cash=True),
    ])
    footer = sticky_footer([btn("HPdfBtn", "中間戦績レポート (PDF) を保存", solid(TEAL_BTN), ON_DARK_BTN, glyph="download", height=52, size=14)])
    return screen_root("19_Portfolio_HoldingsTab", "/portfolio-holdings", X_STEP * 3, Y_STEP * 3, [android_status_bar(), topbar, subtabs, list_col, footer, android_gesture_bar(solid(SURFACE_DEEP))])


def build_20_portfolio_history_tab() -> dict[str, Any]:
    """Row 4 Col 4: Screen 09 Tab 3 - Executed Trade & Cashflow Ledger Timeline."""
    topbar = top_app_bar("戦績・保有詳細", True, True, [pill("TStatsR", "RANK S", GOLD, ON_GOLD, glyph="star")], subtitle=f"TURN {SIM['t43_turn']} ｜ {SIM['t43_date']}")
    subtabs = frame("TSubTabs", "fill_container", 48, "horizontal", gap=8, padding=[0, 14], children=[
        btn("T_Ov", "総評・内訳", solid(SURFACE), TEXT_PRI, height=48, radius=10, border_color=BORDER, size=12),
        btn("T_Hold", "保有銘柄別 (5)", solid(SURFACE), TEXT_PRI, height=48, radius=10, border_color=BORDER, size=12),
        btn("T_Hist", "売買履歴", solid(TEAL_BG), TEAL, width=96, height=48, radius=10, border_color=TEAL, size=12, weight=700),
    ])

    def hist_row(hid: str, dt_turn: str, desc: str, amt: str, badge_txt: str, col: str, is_lev: bool = False) -> dict[str, Any]:
        return frame(hid, "fill_container", "fit_content", "vertical", gap=3, padding=[9, 12], radius=12,
                     fill=lin_grad(145, [(0.0, VIOLET_TOP), (1.0, VIOLET_DEEP)]) if is_lev else solid(SURFACE),
                     border=stroke(VIOLET_BORDER if is_lev else BORDER, 1.2), children=[
            frame(f"{hid}_Top", "fill_container", "fit_content", "horizontal", justify="space_between", align="center", children=[
                num(f"{hid}_Dt", dt_turn, size=12, color=TEXT_MUTED, weight=600),
                pill(f"{hid}_B", badge_txt, GOLD_BG if is_lev else SURFACE_DEEP, col, border_color=col, pad=[2, 7]),
            ]),
            frame(f"{hid}_Mid", "fill_container", "fit_content", "horizontal", justify="space_between", align="center", children=[
                txt(f"{hid}_Desc", desc, size=13, color="#FFFFFF" if is_lev else TEXT_PRI, weight=700),
                num(f"{hid}_Amt", amt, size=13, color=col, weight=800),
            ]),
        ])

    body = frame("HistoryBody", "fill_container", "fill_container", "vertical", gap=8, padding=[8, 14, 8, 14], children=[
        txt("HistSummary", "直近約定・キャッシュフロー履歴（新しい順）", size=12, color=TEXT_SEC, weight=700),
        hist_row("Hs1", "2023/09/29 ｜ TURN 43", "余剰資金 定期ステップ積立投入", "+¥80,000", "元本増", CYAN),
        hist_row("Hs2", "2023/09/29 ｜ TURN 43", "配当・投信分配・米10Y国債経過利子", "+¥24,000", "インカム", TEAL),
        hist_row("Hs3", "2023/06/30 ｜ TURN 42", "USD/JPY ドテン売 (買10k決済→売20k)", "証拠金 ¥288,600", "レバ10.0x", GOLD_SOFT, is_lev=True),
        hist_row("Hs4", "2023/06/30 ｜ TURN 42", "米国10年既発国債 (買・額面$2,000)", "-¥272,800", "手数料込", TEAL),
        hist_row("Hs5", "2023/06/30 ｜ TURN 42", "1625.T 電機精密ETF (買増 3株)", "-¥120,000", "手数料込", TEAL),
        hist_row("Hs6", "2023/06/30 ｜ TURN 42", "四半期譲渡益・配当源泉税 (20.315%)", "-¥42,100", "税決済", ROSE),
    ])
    footer = sticky_footer([btn("TPdfBtn", "全取引CSV・戦績PDFを保存", solid(TEAL_BTN), ON_DARK_BTN, glyph="download", height=52, size=14)])
    return screen_root("20_Portfolio_HistoryTab", "/portfolio-history", X_STEP * 4, Y_STEP * 3, [android_status_bar(), topbar, subtabs, body, footer, android_gesture_bar(solid(SURFACE_DEEP))])


def build_21_cmd_idle_commit_confirm() -> dict[str, Any]:
    """Row 5 Col 0: Command Room 0-order state ('売買せず次へ進む') + Irreversible turn advance confirm modal."""
    dim_cmd = frame(
        name="CmdIdleBg", width=W, height=H, layout="vertical", x=0, y=0, opacity=0.45,
        children=[
            frame("C21_St", width=W, height=32, layout="horizontal"),
            top_app_bar("TURN 42 ｜ 2023/06/30", back_btn=False, pause_btn=True),
            frame("C21_Body", "fill_container", "fill_container", "vertical", gap=10, padding=[8, 14], children=[
                frame("C21_EmptyQ", "fill_container", 64, "vertical", align="center", justify="center", radius=14, fill=solid(SURFACE_DEEP), border=stroke(BORDER, 1.0), children=[
                    txt("C21_EmptyT", "今ターンの待機注文はありません（静観）", size=13, color=TEXT_MUTED),
                ]),
            ]),
            sticky_footer([btn("C21_PassBtn", "売買せず次のターン (2023/09/29) へ進む", solid(TEAL_BTN), ON_DARK_BTN, glyph="arrow-right", height=52, size=14)]),
            android_gesture_bar(solid(SURFACE_DEEP)),
        ],
    )
    scrim = rect("C21_Scrim", W, H, solid("rgba(5, 9, 20, 0.72)"), x=0, y=0)
    modal = frame(
        name="TurnCommitConfirmModal", width=364, height="fit_content", layout="vertical", gap=12,
        padding=[18, 18], radius=20, fill=solid(SURFACE), border=stroke(GOLD, 1.5), x=24, y=250,
        children=[
            frame("TcHdr", "fill_container", "fit_content", "horizontal", gap=8, align="center", children=[
                icon("TcIc", "lock", 20, GOLD_SOFT),
                txt("TcTitle", "TURN 42 を確定して時間を進めますか？", size=15, color="#FFFFFF", weight=700, width="fill_container", growth="fixed-width"),
            ]),
            frame("TcMeta", "fill_container", "fit_content", "vertical", gap=4, padding=[10, 12], radius=12, fill=solid(SURFACE_DEEP), border=stroke(BORDER, 1.0), children=[
                txt("TcM1", "・発注予約：0件（既存ポジションをそのまま保有継続）", size=12, color=TEXT_SEC),
                txt("TcM2", "・次の判定日：2023/09/29（期間配当・利払・スワップを決済）", size=12, color=CYAN),
                txt("TcM3", "・鉄人セーブのため確定後に過去ターンへ戻ることはできません。", size=12, color=GOLD_SOFT, weight=700),
            ]),
            frame("TcBtns", "fill_container", 48, "horizontal", gap=8, children=[
                btn("TcCancel", "まだ見直す", solid(SURFACE_DEEP), TEXT_PRI, height=48, radius=12, border_color=BORDER, size=14),
                btn("TcConfirm", "確定して進む", solid(GOLD), ON_GOLD, height=48, radius=12, size=14, weight=800),
            ]),
        ],
    )
    return screen_root("21_Cmd_IdleCommitConfirm", "/command-confirm", 0, Y_STEP * 4, [android_status_bar(x=0, y=0), android_gesture_bar(x=0, y=H - 24), modal, scrim, dim_cmd], layout="none")
