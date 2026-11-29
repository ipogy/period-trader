import json
import os
import re
from typing import Any

from mockup_core import (
    BG, BORDER, BORDER_BRIGHT, CYAN, GOLD, GOLD_BG, GOLD_SOFT, H, ON_DARK_BTN, ON_GOLD, OUT_OP, ROSE, ROSE_BG,
    SIM, SURFACE, SURFACE_ALT, SURFACE_DEEP, TEAL, TEAL_BG, TEAL_BTN, TEXT_MUTED, TEXT_PRI, TEXT_SEC,
    VIOLET_BORDER, VIOLET_DEEP, VIOLET_SOFT, VIOLET_TOP, W, X_STEP, Y_STEP,
    android_gesture_bar, android_status_bar, btn, build_candlestick_chart_canvas, build_equity_curve_chart,
    frame, hero_b64, icon, icon_btn, lin_grad, num, path, pill, rect, screen_root, solid, spark_svg, sticky_footer,
    stroke, swatch_legend_row, top_app_bar, txt,
)
from mockup_variants import (
    build_11_title_completed_full, build_12_setup_realtime_custom, build_13_setup_capital_bonus_modal,
    build_14_pause_rules_and_commit_confirm, build_15_final_retired_early, build_16_market_bond,
    build_17_market_fund, build_18_market_fx, build_19_portfolio_holdings_tab, build_20_portfolio_history_tab,
    build_21_cmd_idle_commit_confirm,
)


def build_01_title(hero_uri: str) -> dict[str, Any]:
    hero_card = frame(
        name="HeroBanner", width="fill_container", height=224, layout="none", clip=True,
        children=[
            frame(
                name="HeroOverlayText", width=W, height=224, layout="vertical", gap=6, padding=[14, 18, 14, 18],
                justify="end", align="start", x=0, y=0,
                children=[
                    pill("HeroRulePill", "鉄人セーブ・過去巻き戻し不可", "#1B1206", GOLD_SOFT, glyph="shield", border_color=GOLD),
                    frame("TitleRow", "fill_container", "fit_content", "horizontal", gap=10, align="center", children=[
                        txt("AppTitle", "時限トレード", size=28, color="#FFFFFF", weight=800),
                        pill("HeroModeBadge", "2週・1月・3月", "#082F49", CYAN, border_color=CYAN),
                    ]),
                    txt("AppEnTitle", "PERIOD TRADER  -  NO UNDO STRATEGY", size=12, color=CYAN, weight=700, letter_spacing=0.6),
                    txt("HeroTagline", "決めた売買周期まで市場は待ってくれない。中断は自由、だが過去の決断には戻れない。", size=13, color=TEXT_SEC, weight=500, width="fill_container", growth="fixed-width"),
                ],
            ),
            rect("HeroScrim", W, 224, lin_grad(90, [(0.0, "rgba(8,14,28,0.94)"), (0.58, "rgba(8,14,28,0.68)"), (1.0, "rgba(8,14,28,0.18)")]), x=0, y=0),
            rect("HeroBottomFade", W, 92, lin_grad(180, [(0.0, "rgba(8,14,28,0.0)"), (1.0, BG)]), x=0, y=132),
            {"type": "image", "id": "hero_img", "name": "HeroArenaArtwork", "x": 0.0, "y": 0.0, "width": float(W), "height": 224.0, "objectFit": "crop", "src": hero_uri},
        ],
    )

    # Reconciled identically with Screen 04 (TURN 42: ¥4,285,400 / +24.2%)
    slot1 = frame(
        name="SaveSlot1_Active", width="fill_container", height="fit_content", layout="vertical", gap=8, padding=[12, 14],
        radius=16, fill=lin_grad(150, [(0.0, "#0F223A"), (1.0, SURFACE)]), border=stroke(TEAL, 1.5),
        children=[
            frame("S1_Top", "fill_container", "fit_content", "horizontal", gap=10, align="center", justify="space_between", children=[
                frame("S1_TitleCol", "fill_container", "fit_content", "vertical", gap=2, children=[
                    txt("S1_Name", "2020年 コロナ〜AI相場編", size=15, color=TEXT_PRI, weight=700, width="fill_container", growth="fixed-width"),
                    txt("S1_Meta", f"更新 11/27 13:10 ｜ TURN {SIM['t42_turn']}", size=12, color=TEXT_MUTED, width="fill_container", growth="fixed-width"),
                ]),
                pill("S1_Badge", "中断・再開可", TEAL_BG, TEAL, glyph="play", border_color=TEAL),
            ]),
            frame("S1_Bottom", "fill_container", 48, "horizontal", gap=10, align="center", justify="space_between", children=[
                frame("S1_Metrics", "fill_container", "fit_content", "horizontal", gap=10, align="center", children=[
                    num("S1_Eq", f"¥{SIM['t42_equity']:,}", size=19, color=TEXT_PRI, weight=800),
                    num("S1_Ret", SIM["t42_pct"], size=13, color=TEAL, weight=700),
                ]),
                frame("S1_Actions", "fit_content", 48, "horizontal", gap=6, align="center", children=[
                    txt("S1_RuleTag", "1月・③レバ", size=12, color=VIOLET_SOFT, weight=600),
                    icon_btn("S1_DelBtn", "trash", solid(SURFACE_DEEP), BORDER, ROSE, size=48, icon_size=18),
                ]),
            ]),
        ],
    )

    slot2 = frame(
        name="SaveSlot2_LockedRealtime", width="fill_container", height="fit_content", layout="vertical", gap=8, padding=[12, 14],
        radius=16, fill=solid(SURFACE), border=stroke("#475569", 1.5),
        children=[
            frame("S2_Top", "fill_container", "fit_content", "horizontal", gap=10, align="center", justify="space_between", children=[
                frame("S2_TitleCol", "fill_container", "fit_content", "vertical", gap=2, children=[
                    txt("S2_Name", "2026年 リアルタイム実戦", size=15, color=TEXT_PRI, weight=700, width="fill_container", growth="fixed-width"),
                    txt("S2_Meta", "更新 11/10 09:00 ｜ TURN 7", size=12, color=TEXT_MUTED, width="fill_container", growth="fixed-width"),
                ]),
                pill("S2_Badge", "閲覧のみ・18日後", GOLD_BG, GOLD_SOFT, glyph="lock", border_color=GOLD),
            ]),
            frame("S2_Bottom", "fill_container", 48, "horizontal", gap=10, align="center", justify="space_between", children=[
                frame("S2_Metrics", "fill_container", "fit_content", "horizontal", gap=10, align="center", children=[
                    num("S2_Eq", "¥1,482,300", size=19, color=TEXT_SEC, weight=800),
                    num("S2_Ret", "+14.0%", size=13, color=TEAL, weight=700),
                ]),
                frame("S2_Actions", "fit_content", 48, "horizontal", gap=6, align="center", children=[
                    txt("S2_Date", "12/15解禁", size=12, color=GOLD_SOFT, weight=600),
                    icon_btn("S2_DelBtn", "trash", solid(SURFACE_DEEP), BORDER, ROSE, size=48, icon_size=18),
                ]),
            ]),
        ],
    )

    slot3 = frame(
        name="SaveSlot3_Empty", width="fill_container", height=56, layout="horizontal", gap=10, padding=[0, 14],
        align="center", justify="space_between", radius=14, fill=solid(SURFACE_DEEP), border=stroke("#334155", 1.2),
        children=[
            frame("S3_Left", "fit_content", "fit_content", "horizontal", gap=10, align="center", children=[
                icon("S3_PlusIc", "plus", 18, CYAN),
                txt("S3_Txt", "スロット 3：空き枠（新規データを保存）", size=13, color=TEXT_SEC, weight=600),
            ]),
            txt("S3_EmptyTag", "空き", size=12, color=CYAN, weight=700),
        ],
    )

    body = frame("TitleBody", "fill_container", "fill_container", "vertical", gap=12, padding=[12, 16, 12, 16], children=[
        frame("SlotHeader", "fill_container", "fit_content", "horizontal", align="center", justify="space_between", children=[
            txt("SlotHdrTitle", "セーブデータを選択（最大3枠）", size=14, color=TEXT_PRI, weight=700),
            txt("SlotCap", "使用中 2 / 3 枠", size=12, color=CYAN, weight=700),
        ]),
        slot1, slot2, slot3,
    ])
    footer = sticky_footer([btn("NewGameBtn", "あたらしく相場に挑む（新規ゲーム）", solid(GOLD), ON_GOLD, glyph="zap", height=52, size=15)])
    return screen_root("01_Title_SaveSlots", "/", 0, 0, [android_status_bar(), hero_card, body, footer, android_gesture_bar(solid(SURFACE_DEEP))])


def build_02_setup_rules() -> dict[str, Any]:
    mode_row = frame("TimeModeRow", "fill_container", "fit_content", "horizontal", gap=10, children=[
        frame("ModeHistBtn", "fill_container", 52, "horizontal", gap=8, padding=[0, 12], align="center", justify="center", radius=14, fill=solid(TEAL_BG), border=stroke(TEAL, 1.5), children=[
            icon("ModeHistIc", "clock", 18, TEAL), txt("ModeHistTxt", "歴史リプレイ", size=14, color=TEXT_PRI, weight=700),
        ]),
        frame("ModeRealBtn", "fill_container", 52, "horizontal", gap=8, padding=[0, 12], align="center", justify="center", radius=14, fill=solid(SURFACE), border=stroke(BORDER, 1.5), children=[
            icon("ModeRealIc", "globe", 18, CYAN), txt("ModeRealTxt", "リアルタイム", size=14, color=TEXT_SEC, weight=600),
        ]),
    ])
    era_row = frame("ScenarioRow", "fill_container", "fit_content", "horizontal", gap=8, children=[
        frame("Scen2008", "fill_container", 54, "vertical", gap=2, padding=[6, 10], justify="center", radius=12, fill=solid(SURFACE), border=stroke(BORDER, 1.2), children=[
            num("Sc2008Y", "2008", size=13, color=TEXT_MUTED, weight=700), txt("Sc2008N", "リーマン", size=13, color=TEXT_PRI, weight=700),
        ]),
        frame("Scen2020", "fill_container", 54, "vertical", gap=2, padding=[6, 10], justify="center", radius=12, fill=solid(GOLD_BG), border=stroke(GOLD, 1.5), children=[
            num("Sc2020Y", "2020", size=13, color=GOLD_SOFT, weight=700), txt("Sc2020N", "コロナ〜AI", size=13, color=TEXT_PRI, weight=700),
        ]),
        frame("ScenCustom", "fill_container", 54, "vertical", gap=2, padding=[6, 10], justify="center", radius=12, fill=solid(SURFACE), border=stroke(BORDER, 1.2), children=[
            txt("ScCusY", "自由指定", size=12, color=CYAN, weight=700), txt("ScCusN", "任意日付", size=13, color=TEXT_PRI, weight=700),
        ]),
    ])
    date_preview = frame("DateRangeBox", "fill_container", 48, "horizontal", gap=8, padding=[0, 12], align="center", justify="space_between", radius=12, fill=solid(SURFACE_DEEP), border=stroke(BORDER, 1.2), children=[
        frame("DateLeft", "fit_content", "fit_content", "horizontal", gap=6, align="center", children=[
            icon("CalIc", "calendar", 16, CYAN), num("DateRangeNum", "2020/03/02  -  2025/12/30", size=13, color=TEXT_PRI, weight=600),
        ]),
        txt("DateEditHint", "期間変更", size=12, color=CYAN, weight=700),
    ])
    interval_row = frame("IntervalRow", "fill_container", "fit_content", "horizontal", gap=8, children=[
        btn("Iv2W", "2週間", solid(SURFACE), TEXT_PRI, height=48, radius=12, border_color=BORDER, size=14),
        btn("Iv1M", "1カ月", solid(GOLD), ON_GOLD, height=48, radius=12, size=14, weight=800),
        btn("Iv3M", "3カ月", solid(SURFACE), TEXT_PRI, height=48, radius=12, border_color=BORDER, size=14),
    ])
    rule1 = frame("Rule1Card", "fill_container", 48, "horizontal", padding=[0, 14], align="center", justify="space_between", radius=12, fill=solid(SURFACE), border=stroke(BORDER, 1.2), children=[
        txt("R1Txt", "① 現物ルール（買のみ・保有分から売却可）", size=13, color=TEXT_PRI, weight=600), txt("R1LevTag", "レバ不可", size=12, color=TEXT_MUTED, weight=600),
    ])
    rule2 = frame("Rule2Card", "fill_container", 48, "horizontal", padding=[0, 14], align="center", justify="space_between", radius=12, fill=solid(SURFACE), border=stroke(BORDER, 1.2), children=[
        txt("R2Txt", "② ガチホ買い増し限定（売却不可）", size=13, color=TEXT_PRI, weight=600), txt("R2LevTag", "レバ不可", size=12, color=TEXT_MUTED, weight=600),
    ])
    rule3 = frame("Rule3Card", "fill_container", "fit_content", "vertical", gap=8, padding=[10, 14], radius=14, fill=lin_grad(145, [(0.0, VIOLET_TOP), (1.0, VIOLET_DEEP)]), border=stroke(VIOLET_BORDER, 1.5), children=[
        frame("R3Header", "fill_container", "fit_content", "horizontal", align="center", justify="space_between", children=[
            txt("R3Title", "③ 信用・FXルール（空売り・ドテン可）", size=14, color="#FFFFFF", weight=700),
            pill("R3ActivePill", "選択中", GOLD, ON_GOLD, size=12, pad=[3, 8]),
        ]),
        frame("R3LevSubBox", "fill_container", "fit_content", "horizontal", gap=10, padding=[8, 12], align="center", justify="space_between", radius=12, fill=solid("#141236"), border=stroke("#4C468E", 1.2), children=[
            frame("LevInfoCol", "fill_container", "fit_content", "vertical", gap=2, children=[
                txt("LevTitle", "③専用オプション：レバレッジ", size=13, color=GOLD_SOFT, weight=700, width="fill_container", growth="fixed-width"),
                txt("LevSpec", "株信用 最大3.3x ／ FX 最大25x・追証ライン100%", size=12, color=TEXT_SEC, width="fill_container", growth="fixed-width"),
            ]),
            btn("LevToggleBtn", "あり", solid(GOLD), ON_GOLD, width=72, height=48, radius=10, size=14, weight=800),
        ]),
    ])
    body = frame("Setup1Body", "fill_container", "fill_container", "vertical", gap=9, padding=[8, 16, 12, 16], children=[
        txt("HdrMode", "時間進行モード（過去相場から開始）", size=13, color=TEXT_SEC, weight=700),
        mode_row,
        txt("HdrScen", "開始年代・期間指定", size=13, color=TEXT_SEC, weight=700),
        era_row,
        date_preview,
        txt("HdrIv", "売買周期（確定日まで取引不可）", size=13, color=TEXT_SEC, weight=700),
        interval_row,
        txt("HdrRules", "取引ルール（①・②・③）", size=13, color=TEXT_SEC, weight=700),
        rule1, rule2, rule3,
    ])
    footer = sticky_footer([
        txt("LockSummary", "進行モード・開始年代・期間・売買周期・ルールは開始後に変更できません", size=12, color=TEXT_MUTED, width="fill_container", growth="fixed-width", align="center"),
        btn("NextCapitalBtn", "次へ：軍資金と増額プランを組む", solid(TEAL_BTN), ON_DARK_BTN, glyph="arrow-right", height=52, size=15),
    ])
    return screen_root("02_Setup_Rules_Stage", "/setup-rules", X_STEP, 0, [android_status_bar(), top_app_bar("舞台とルール設定", True, False, [pill("Step1Badge", "STEP 1 / 2", SURFACE, CYAN, border_color=BORDER_BRIGHT)]), body, footer, android_gesture_bar(solid(SURFACE_DEEP))])


def build_03_setup_capital() -> dict[str, Any]:
    capital_card = frame("InitialCapitalCard", "fill_container", "fit_content", "vertical", gap=10, padding=[14, 16], radius=16, fill=solid(SURFACE), border=stroke(BORDER, 1.5), children=[
        frame("CapTopRow", "fill_container", "fit_content", "horizontal", align="center", justify="space_between", children=[
            txt("CapLabel", "初期軍資金（日本円・手入力可）", size=14, color=TEXT_SEC, weight=700),
            txt("CapRange", "10万〜1億円", size=12, color=TEXT_MUTED, weight=600),
        ]),
        frame("CapInputField", "fill_container", 54, "horizontal", padding=[0, 14], align="center", justify="space_between", radius=12, fill=solid(SURFACE_DEEP), border=stroke(CYAN, 1.5), children=[
            frame("CapValRow", "fit_content", "fit_content", "horizontal", gap=8, align="center", children=[
                num("CapYen", "¥", size=22, color=TEXT_MUTED, weight=700),
                num("CapNum", "1,000,000", size=28, color=GOLD_SOFT, weight=800),
            ]),
            icon_btn("CapEditIc", "square-pen", solid(SURFACE), BORDER, CYAN, size=48, icon_size=18),
        ]),
        frame("CapPresetRow", "fill_container", "fit_content", "horizontal", gap=8, children=[
            btn("CP_50", "¥50万", solid(SURFACE_ALT), TEXT_PRI, height=48, radius=10, border_color=BORDER, size=13),
            btn("CP_100", "¥100万", solid(GOLD), ON_GOLD, height=48, radius=10, size=13, weight=800),
            btn("CP_300", "¥300万", solid(SURFACE_ALT), TEXT_PRI, height=48, radius=10, border_color=BORDER, size=13),
            btn("CP_1000", "¥1000万", solid(SURFACE_ALT), TEXT_PRI, height=48, radius=10, border_color=BORDER, size=13),
        ]),
    ])

    def plan_row(name_id: str, period: str, amount: str, badge_c: str = TEAL) -> dict[str, Any]:
        return frame(name_id, "fill_container", 54, "horizontal", gap=8, padding=[0, 12], align="center", justify="space_between", radius=12, fill=solid(SURFACE_DEEP), border=stroke(BORDER, 1.2), children=[
            frame(f"{name_id}_L", "fill_container", "fit_content", "vertical", gap=2, children=[
                txt(f"{name_id}_P", period, size=13, color=TEXT_PRI, weight=600, width="fill_container", growth="fixed-width"),
                num(f"{name_id}_A", amount, size=13, color=badge_c, weight=700),
            ]),
            frame(f"{name_id}_Acts", "fit_content", 48, "horizontal", gap=4, align="center", children=[
                icon_btn(f"{name_id}_Ed", "square-pen", solid(SURFACE), BORDER, CYAN, size=48, icon_size=17),
                icon_btn(f"{name_id}_Del", "trash", solid(SURFACE), BORDER, ROSE, size=48, icon_size=17),
            ]),
        ])

    surplus_card = frame("SurplusPlanCard", "fill_container", "fit_content", "vertical", gap=8, padding=[12, 16], radius=16, fill=solid(SURFACE), border=stroke(BORDER, 1.5), children=[
        frame("SurplusTopHdr", "fill_container", "fit_content", "horizontal", justify="space_between", align="center", children=[
            txt("SurplusHdr", "余剰資金 増額プラン", size=14, color=TEXT_PRI, weight=700),
            num("TotalForecastPill", "期間総投入 ¥6,480,000", size=12, color=GOLD_SOFT, weight=700),
        ]),
        frame("SurplusModeTabs", "fill_container", "fit_content", "horizontal", gap=8, children=[
            btn("TabWithPlan", "増額プランあり", solid(TEAL_BG), TEAL, height=48, radius=10, border_color=TEAL, size=13, weight=700),
            btn("TabNoPlan", "増額なし(初期のみ)", solid(SURFACE_DEEP), TEXT_MUTED, height=48, radius=10, border_color=BORDER, size=13, weight=600),
        ]),
        txt("CycleRuleNote", "1カ月周期設定のため設定額を毎月投入・同月ステップとボーナスは自動合算", size=12, color=CYAN, width="fill_container", growth="fixed-width"),
        plan_row("PlanRow1", "1〜12カ月目（基本積立）", "+¥50,000 / 月", TEAL),
        plan_row("PlanRow2", "13カ月目以降（昇給ステップアップ）", "+¥80,000 / 月", TEAL),
        plan_row("PlanRow3", "24カ月目（ボーナス・同月合算 +¥58万）", "+¥500,000（単発）", GOLD_SOFT),
        btn("AddPlanRowBtn", "増額段階・臨時投入を追加する", solid(SURFACE_ALT), CYAN, glyph="plus", height=48, radius=12, border_color=BORDER_BRIGHT, size=14),
    ])

    friction_card = frame("FrictionSummaryCard", "fill_container", "fit_content", "vertical", gap=3, padding=[10, 14], radius=14, fill=solid(TEAL_BG), border=stroke(TEAL, 1.2), children=[
        frame("FricHdr", "fill_container", "fit_content", "horizontal", gap=6, align="center", children=[
            icon("FricIc", "circle-check", 16, TEAL), txt("FricT", "実戦コスト・インカム精算：有効", size=13, color=TEAL, weight=700),
        ]),
        txt("FricD", "配当・分配金・既発国債半年利払/経過利子・FXスワップ・手数料/スプレッド・税20.315%を反映", size=12, color=TEXT_SEC, width="fill_container", growth="fixed-width"),
    ])

    body = frame("Setup2Body", "fill_container", "fill_container", "vertical", gap=10, padding=[8, 16, 10, 16], children=[capital_card, surplus_card, friction_card])
    footer = sticky_footer([btn("StartGameBtn", "この資金ルールで相場へ出撃する", solid(GOLD), ON_GOLD, glyph="lock", height=52, size=15, weight=800)])
    return screen_root("03_Setup_Capital", "/setup-capital", X_STEP * 2, 0, [android_status_bar(), top_app_bar("軍資金と増額プラン", True, False, [pill("Step2Badge", "STEP 2 / 2", SURFACE, CYAN, border_color=BORDER_BRIGHT)]), body, footer, android_gesture_bar(solid(SURFACE_DEEP))])


def build_04_command_room() -> dict[str, Any]:
    hud_bar = frame("GameTopHUD", "fill_container", 56, "horizontal", gap=8, padding=[0, 14], align="center", justify="space_between", fill=solid(BG), children=[
        frame("HudLeft", "fill_container", "fit_content", "vertical", gap=1, children=[
            frame("TurnDateRow", "fit_content", "fit_content", "horizontal", gap=8, align="center", children=[
                num("TurnLbl", f"TURN {SIM['t42_turn']}", size=15, color=GOLD_SOFT, weight=800),
                num("DateLbl", SIM["t42_date"], size=14, color=TEXT_PRI, weight=700),
            ]),
            txt("HudSub", "1カ月周期・③信用FX(レバあり)", size=12, color=TEXT_MUTED),
        ]),
        frame("HudRight", "fit_content", 48, "horizontal", gap=8, align="center", children=[
            btn("StatsNavBtn", "戦績・保有", solid(SURFACE), GOLD_SOFT, glyph="chart-no-axes-column-increasing", width=124, height=48, radius=12, border_color=GOLD, size=13, weight=700),
            icon_btn("CmdPauseBtn", "pause", solid(SURFACE), BORDER_BRIGHT, GOLD_SOFT, size=48),
        ]),
    ])

    # 1-yen reconciled: Pre-order cash 972,400 - Queue total (incl fees) 682,600 = Remaining 289,800
    hero_hud = frame("HeroEquityHUD", "fill_container", "fit_content", "vertical", gap=7, padding=[10, 14], radius=16, fill=lin_grad(145, [(0.0, "#172554"), (0.55, SURFACE), (1.0, "#042F2E")]), border=stroke(BORDER_BRIGHT, 1.5), children=[
        frame("DopamineBadges", "fill_container", "fit_content", "horizontal", gap=6, align="center", justify="space_between", children=[
            frame("BadgePair", "fit_content", "fit_content", "horizontal", gap=6, children=[
                pill("StreakPill", "4期連続プラス", GOLD_BG, GOLD_SOFT, glyph="zap", border_color=GOLD),
                pill("AthPill", "自己ベスト", TEAL_BG, TEAL, glyph="trending-up", border_color=TEAL),
            ]),
            pill("RankPill", "RANK A", "#082F49", CYAN, glyph="star", border_color=CYAN),
        ]),
        frame("EquityRow", "fill_container", "fit_content", "horizontal", align="end", justify="space_between", children=[
            frame("EqL", "fit_content", "fit_content", "vertical", gap=1, children=[
                txt("EqTitle", "総資産評価額", size=12, color=TEXT_SEC, weight=600),
                num("EqMain", f"¥{SIM['t42_equity']:,}", size=26, color="#FFFFFF", weight=800),
            ]),
            frame("PnlR", "fit_content", "fit_content", "vertical", gap=1, align="end", children=[
                txt("PnlLbl", f"元本 ¥{SIM['t42_principal'] // 10000}万 ｜ 純損益", size=12, color=TEXT_MUTED),
                num("PnlNum", f"+¥{SIM['t42_pnl']:,} ({SIM['t42_pct']})", size=14, color=TEAL, weight=700),
            ]),
        ]),
        frame("CashReconBar", "fill_container", "fit_content", "horizontal", padding=[8, 10], align="center", justify="space_between", radius=10, fill=solid(SURFACE_DEEP), border=stroke(BORDER, 1.0), children=[
            frame("CrPre", "fit_content", "fit_content", "vertical", gap=1, children=[
                txt("CrPreL", "注文前余力", size=12, color=TEXT_MUTED),
                num("CrPreV", f"¥{SIM['t42_pre_cash']:,}", size=13, color=TEXT_SEC, weight=700),
            ]),
            frame("CrQue", "fit_content", "fit_content", "vertical", gap=1, children=[
                txt("CrQueL", "予約計(手数料込)", size=12, color=TEXT_MUTED),
                num("CrQueV", f"-¥{SIM['t42_q_sum']:,}", size=13, color=GOLD_SOFT, weight=700),
            ]),
            frame("CrRem", "fit_content", "fit_content", "vertical", gap=1, align="end", children=[
                txt("CrRemL", "注文後 残余力", size=12, color=CYAN, weight=700),
                num("CrRemV", f"¥{SIM['t42_rem_cash']:,}", size=14, color=CYAN, weight=800),
            ]),
        ]),
        frame("MarketRumorBar", "fill_container", "fit_content", "horizontal", gap=6, padding=[6, 10], align="center", radius=8, fill=solid("#101D36"), children=[
            icon("RumorIc", "activity", 14, GOLD_SOFT),
            txt("RumorTxt", "相場の兆候：米CPI 4.0%へ鈍化・米10Y 4.38%の高利回り圏", size=12, color=TEXT_SEC, width="fill_container", growth="fixed-width"),
        ]),
    ])

    def tile(tid: str, title: str, held: str, queued: str | None, metric: str, mcolor: str, pts: list[tuple[float, float]]) -> dict[str, Any]:
        badges = [txt(f"{tid}_h", held, size=12, color=TEXT_MUTED, weight=600)]
        if queued:
            badges.append(pill(f"{tid}_q", queued, GOLD_BG, GOLD_SOFT, border_color=GOLD, pad=[2, 7]))
        return frame(tid, "fill_container", "fit_content", "vertical", gap=5, padding=[9, 12], radius=14, fill=solid(SURFACE), border=stroke(BORDER_BRIGHT, 1.2), children=[
            frame(f"{tid}_T", "fill_container", "fit_content", "horizontal", align="center", justify="space_between", children=[
                txt(f"{tid}_Name", title, size=14, color=TEXT_PRI, weight=700), icon(f"{tid}_Arr", "chevron-right", 16, CYAN),
            ]),
            frame(f"{tid}_Badges", "fill_container", "fit_content", "horizontal", gap=6, align="center", justify="space_between", children=badges),
            frame(f"{tid}_Foot", "fill_container", 26, "horizontal", align="center", justify="space_between", children=[
                num(f"{tid}_M", metric, size=12, color=mcolor, weight=700), spark_svg(f"{tid}_Spk", pts, mcolor),
            ]),
        ])

    grid = frame("BattlefieldGrid", "fill_container", "fit_content", "vertical", gap=8, children=[
        frame("Row1Tiles", "fill_container", "fit_content", "horizontal", gap=8, children=[
            tile("Tile_ETF", "株式 ETF", "保有 2", "予約1", "SPY +4.8%", TEAL, [(2, 20), (16, 17), (30, 12), (44, 8), (54, 4)]),
            tile("Tile_Bond", "既発国債", "保有 0", "予約1", "米10Y 4.38%", CYAN, [(2, 18), (16, 14), (30, 15), (44, 9), (54, 7)]),
        ]),
        frame("Row2Tiles", "fill_container", "fit_content", "horizontal", gap=8, children=[
            tile("Tile_Fund", "投資信託", "保有 1", None, "オルカン +3.9%", TEAL, [(2, 21), (16, 19), (30, 14), (44, 11), (54, 6)]),
            tile("Tile_FX", "為替 FX", "建玉 1", "予約1", "USDJPY 144.30", ROSE, [(2, 16), (16, 11), (30, 13), (44, 6), (54, 9)]),
        ]),
    ])

    def q_row(qid: str, label: str, amt: str, is_lev: bool = False) -> dict[str, Any]:
        card_fill = lin_grad(145, [(0.0, VIOLET_TOP), (1.0, VIOLET_DEEP)]) if is_lev else solid(SURFACE)
        card_border = stroke(VIOLET_BORDER, 1.5) if is_lev else stroke(BORDER, 1.2)
        left_kids = [txt(f"{qid}_Lbl", label, size=13, color="#FFFFFF" if is_lev else TEXT_PRI, weight=700, width="fill_container", growth="fixed-width")]
        sub_kids = [num(f"{qid}_Amt", amt, size=12, color=GOLD_SOFT if is_lev else TEAL, weight=700)]
        if is_lev:
            sub_kids.append(pill(f"{qid}_Lev", f"レバ {SIM['q2_eff_lev']}", GOLD_BG, GOLD_SOFT, glyph="zap", border_color=GOLD, pad=[2, 6]))
        left_kids.append(frame(f"{qid}_Sub", "fit_content", "fit_content", "horizontal", gap=6, align="center", children=sub_kids))
        return frame(qid, "fill_container", 52, "horizontal", gap=6, padding=[0, 10, 0, 12], align="center", justify="space_between", radius=12, fill=card_fill, border=card_border, children=[
            frame(f"{qid}_Info", "fill_container", "fit_content", "vertical", gap=1, children=left_kids),
            frame(f"{qid}_Acts", "fit_content", 48, "horizontal", gap=4, align="center", children=[
                icon_btn(f"{qid}_Ed", "square-pen", solid(SURFACE_DEEP), BORDER, CYAN, size=48, icon_size=16),
                icon_btn(f"{qid}_Del", "trash", solid(SURFACE_DEEP), BORDER, ROSE, size=48, icon_size=16),
            ]),
        ])

    queue_sec = frame("OrderQueueSec", "fill_container", "fit_content", "vertical", gap=6, children=[
        frame("QHdr", "fill_container", "fit_content", "horizontal", align="center", justify="space_between", children=[
            txt("QT", "今ターンの同時発注キュー (3件)", size=13, color=TEXT_PRI, weight=700),
            num("QSum", f"拘束計 ¥{SIM['t42_q_sum']:,}", size=12, color=GOLD_SOFT, weight=700),
        ]),
        q_row("Q1_Bond", "米国10年既発国債 (買・額面$2,000)", f"¥{SIM['q1_tot']:,} (手数料込)", False),
        q_row("Q2_FX_Lev", "USD/JPY ドテン売 (買10k→売20k)", f"証拠金+手数料 ¥{SIM['q2_tot']:,}", True),
        q_row("Q3_ETF", "1625.T 電機精密ETF (買増 3株)", f"¥{SIM['q3_tot']:,} (手数料込)", False),
    ])

    body = frame("CmdBody", "fill_container", "fill_container", "vertical", gap=8, padding=[4, 14, 10, 14], children=[hero_hud, grid, queue_sec])
    footer = sticky_footer([btn("CommitTurnBtn", "3件を一括確定して時間を進める", solid(GOLD), ON_GOLD, glyph="lock", height=52, size=15, weight=800)])
    return screen_root("04_Turn_CommandRoom", "/command-room", X_STEP * 3, 0, [android_status_bar(), hud_bar, body, footer, android_gesture_bar(solid(SURFACE_DEEP))])


def build_05_market_chart() -> dict[str, Any]:
    # Horizontal chip strip with intentional right-edge scroll fade & chevron affordance (no awkward cut)
    chips_scroll = frame("SymbolChipsInner", W, 48, "horizontal", gap=8, padding=[0, 28, 0, 14], align="center", x=0, y=0, children=[
        btn("Sym_SPY", "SPY (指数)", solid(GOLD), ON_GOLD, width=102, height=48, radius=12, size=13, weight=800),
        btn("Sym_XLK", "XLK (テック)", solid(SURFACE), TEXT_PRI, width=106, height=48, radius=12, border_color=BORDER, size=13),
        btn("Sym_XLF", "XLF (金融)", solid(SURFACE), TEXT_PRI, width=96, height=48, radius=12, border_color=BORDER, size=13),
        btn("Sym_1625", "1625 (電精)", solid(SURFACE), TEXT_MUTED, width=100, height=48, radius=12, border_color=BORDER, size=13),
    ])
    scroll_fade = frame("RightScrollFade", 48, 48, "horizontal", align="center", justify="end", padding=[0, 6, 0, 0], fill=lin_grad(90, [(0.0, "rgba(8,14,28,0.0)"), (0.65, BG), (1.0, BG)]), x=W - 48, y=0, children=[
        icon("ScrollChevron", "chevron-right", 18, CYAN),
    ])
    chip_rail = frame("SymbolScrollRail", "fill_container", 48, "none", clip=True, children=[scroll_fade, chips_scroll])

    quote_card = frame("QuoteHeaderCard", "fill_container", "fit_content", "vertical", gap=4, padding=[10, 14], radius=14, fill=solid(SURFACE), border=stroke(BORDER, 1.2), children=[
        frame("QTop", "fill_container", "fit_content", "horizontal", align="center", justify="space_between", children=[
            txt("QSym", "SPY・SPDR S&P 500 ETF", size=14, color=TEXT_PRI, weight=700),
            num("QPrice", "$443.28", size=20, color="#FFFFFF", weight=800),
        ]),
        frame("QSub", "fill_container", "fit_content", "horizontal", align="center", justify="space_between", children=[
            txt("QHeld", "配当利回 1.5% ｜ 米国大型株指数", size=12, color=TEXT_SEC, weight=600),
            num("QJpy", "1株 ¥63,965 (+4.8%)", size=13, color=TEAL, weight=700),
        ]),
    ])

    filter_hdr = frame("ChartFilterBar", "fill_container", 48, "horizontal", align="center", justify="space_between", children=[
        txt("ChartModeT", "日足・SMA25・出来高", size=13, color=TEXT_PRI, weight=700),
        frame("FilterBtns", "fit_content", 48, "horizontal", gap=6, align="center", children=[
            btn("Flt_All", "全て", solid(TEAL_BG), TEAL, width=58, height=48, radius=10, border_color=TEAL, size=12, weight=700),
            btn("Flt_World", "世界", solid(SURFACE_DEEP), TEXT_SEC, width=58, height=48, radius=10, border_color=BORDER, size=12),
            btn("Flt_Macro", "雇用・CPI", solid(SURFACE_DEEP), TEXT_SEC, width=82, height=48, radius=10, border_color=BORDER, size=12),
        ]),
    ])

    chart_card = frame("ChartContainerCard", "fill_container", "fit_content", "vertical", gap=6, padding=[8, 10, 10, 10], radius=16, fill=solid(SURFACE), border=stroke(BORDER, 1.5), children=[
        filter_hdr,
        build_candlestick_chart_canvas("TacticalChartCanvas", width=364, height=286, show_future_curtain=True, mode="tactical"),
        frame("NextSignalRibbon", "fill_container", "fit_content", "horizontal", gap=6, padding=[6, 10], align="center", justify="space_between", radius=10, fill=solid(SURFACE_DEEP), children=[
            txt("NsLbl", "次回注目材料：7/12 米CPI・FOMC議事要旨", size=12, color=CYAN, weight=600),
            num("NsSma", "SMA25比 +3.2%", size=12, color=GOLD_SOFT, weight=700),
        ]),
    ])

    pos_summary_card = frame("ActiveSymbolPosCard", "fill_container", "fit_content", "vertical", gap=4, padding=[10, 14], radius=14, fill=solid(SURFACE), border=stroke(BORDER, 1.2), children=[
        frame("AspTop", "fill_container", "fit_content", "horizontal", align="center", justify="space_between", children=[
            txt("AspT", "SPY 現保有ポジション", size=13, color=TEXT_PRI, weight=700),
            pill("AspB", "保有中 22株", TEAL_BG, TEAL, border_color=TEAL),
        ]),
        frame("AspMid", "fill_container", "fit_content", "horizontal", justify="space_between", children=[
            txt("AspQty", "評価 ¥1,407,200 (平均$374.40 ｜ 配当+¥18,200)", size=12, color=TEXT_SEC),
            num("AspPnl", "+¥218,400", size=13, color=TEAL, weight=700),
        ]),
    ])

    body = frame("ChartBody", "fill_container", "fill_container", "vertical", gap=8, padding=[4, 14, 10, 14], children=[quote_card, chart_card, pos_summary_card])
    footer = sticky_footer([
        txt("RuleAwareHint", "適用中：ルール③ 信用・FX有効（空売り・ドテン可）", size=12, color=VIOLET_SOFT, width="fill_container", growth="fixed-width", align="center"),
        frame("TradeActRow", "fill_container", 48, "horizontal", gap=8, children=[
            btn("Act_Buy", "買い", solid(TEAL_BTN), ON_DARK_BTN, height=48, radius=12, size=14),
            btn("Act_Sell", "売決済", solid(SURFACE_ALT), TEXT_PRI, height=48, radius=12, border_color=BORDER_BRIGHT, size=14),
            btn("Act_Short", "空売り", solid(SURFACE_ALT), TEXT_PRI, height=48, radius=12, border_color=BORDER_BRIGHT, size=14),
            btn("Act_Doten", "ドテン", solid(VIOLET_DEEP), "#FFFFFF", height=48, radius=12, border_color=VIOLET_BORDER, size=14),
        ]),
    ])
    return screen_root("05_Market_Chart", "/market-chart", X_STEP * 4, 0, [android_status_bar(), top_app_bar("株式ETF 戦場", True, True, [pill("ChartDateChip", SIM["t42_date"], SURFACE, GOLD_SOFT, border_color=BORDER_BRIGHT)]), chip_rail, body, footer, android_gesture_bar(solid(SURFACE_DEEP))])


def build_06_order_sheet() -> dict[str, Any]:
    # Visible real chart background behind a lighter 0.56 scrim
    dim_bg = frame("DimmedChartLayer", W, H, "vertical", gap=0, x=0, y=0, opacity=0.65, children=[
        frame("DimStatusSpacer", W, 32, "horizontal"),
        top_app_bar("為替FX 戦場", True, True, [pill("BgFxD", SIM["t42_date"], SURFACE, GOLD_SOFT, border_color=BORDER_BRIGHT)]),
        frame("RealBgChartWrap", "fill_container", "fit_content", "vertical", gap=6, padding=[4, 14], children=[
            frame("RealBgChartCard", "fill_container", "fit_content", "vertical", padding=[6, 10], radius=16, fill=solid(SURFACE), border=stroke(BORDER, 1.2), children=[
                build_candlestick_chart_canvas("BgFxCanvas", 364, 240, True, "fx"),
            ]),
        ]),
    ])
    scrim_rect = rect("FullChartScrim", W, H, solid("rgba(4, 7, 15, 0.56)"), x=0, y=0)

    # Bottom sheet overflows bottom by 24px so screen_root(clip=True) clips bottom corner/stroke cleanly: seamless borders!
    sheet_h = 656
    sheet_y = H - sheet_h
    qty_row = frame("QtyControlRow", "fill_container", 50, "horizontal", gap=8, padding=[0, 8], align="center", justify="space_between", radius=12, fill=solid(SURFACE_DEEP), border=stroke(BORDER_BRIGHT, 1.2), children=[
        btn("QtyMinus", "－", solid(SURFACE), TEXT_PRI, width=48, height=48, radius=10, border_color=BORDER, size=18),
        frame("QtyValWrap", "fill_container", "fit_content", "horizontal", gap=6, align="center", justify="center", children=[
            num("QtyNum", "20,000", size=22, color="#FFFFFF", weight=800), txt("QtyUnit", "通貨 (新規売分)", size=12, color=TEXT_MUTED, weight=600),
        ]),
        btn("QtyPlus", "＋", solid(SURFACE), TEXT_PRI, width=48, height=48, radius=10, border_color=BORDER, size=18),
    ])
    # Exact 50% of Q2 pre-cash ¥579,600 = ¥289,800 -> Margin ¥288,600 (10x of ¥2,886,000) + Fee ¥1,200!
    ratio_row = frame("RatioPresetRow", "fill_container", 48, "horizontal", gap=8, children=[
        btn("R25", "余力25%", solid(SURFACE_ALT), TEXT_PRI, height=48, radius=10, border_color=BORDER, size=12),
        btn("R50", "余力50%", solid(TEAL_BG), TEAL, height=48, radius=10, border_color=TEAL, size=12, weight=700),
        btn("R75", "余力75%", solid(SURFACE_ALT), TEXT_PRI, height=48, radius=10, border_color=BORDER, size=12),
        btn("R100", "MAX", solid(SURFACE_ALT), TEXT_PRI, height=48, radius=10, border_color=BORDER, size=12),
    ])
    lev_card = frame("LeverageSection", "fill_container", "fit_content", "vertical", gap=6, padding=[10, 12], radius=14, fill=lin_grad(145, [(0.0, VIOLET_TOP), (1.0, VIOLET_DEEP)]), border=stroke(VIOLET_BORDER, 1.5), children=[
        frame("LevHdr", "fill_container", "fit_content", "horizontal", align="center", justify="space_between", children=[
            txt("LevHT", "証拠金倍率 (FX 最大25x)", size=13, color=VIOLET_SOFT, weight=700),
            pill("LevHPill", f"実効 {SIM['q2_eff_lev']}・維持 {SIM['q2_maint']}", GOLD_BG, GOLD_SOFT, glyph="zap", border_color=GOLD),
        ]),
        {"type": "slider", "id": "lev_slider", "name": "LevSlider", "width": "fill_container", "height": 26, "min": 1, "max": 25, "step": 1, "value": 10, "fill": solid(GOLD), "stroke": stroke("#4C468E", 1.0), "cornerRadius": 999},
        frame("LevChipsRow", "fill_container", 48, "horizontal", gap=8, children=[
            btn("L1x", "1x(現物)", solid("#141236"), TEXT_SEC, height=48, radius=10, border_color="#4C468E", size=12),
            btn("L5x", "5x", solid("#141236"), TEXT_SEC, height=48, radius=10, border_color="#4C468E", size=13),
            btn("L10x", "10x", solid(GOLD), ON_GOLD, height=48, radius=10, size=13, weight=800),
            btn("L25x", "25x", solid("#141236"), TEXT_SEC, height=48, radius=10, border_color="#4C468E", size=13),
        ]),
        num("LevSafetyReadout", f"ロスカット目安 {SIM['q2_sl']} (対4%維持100%) ｜ スワップ -¥180/日", size=12, color=TEXT_SEC, weight=600),
    ])
    calc_box = frame("OrderCostEstimate", "fill_container", "fit_content", "vertical", gap=4, padding=[10, 12], radius=12, fill=solid(SURFACE_DEEP), border=stroke(BORDER, 1.2), children=[
        frame("EstR1", "fill_container", "fit_content", "horizontal", justify="space_between", children=[
            txt("E1L", "概算約定(買10k決済+新規売20k計)", size=12, color=TEXT_MUTED), num("E1V", f"¥{SIM['q2_notional_total']:,}", size=13, color=TEXT_PRI, weight=700),
        ]),
        frame("EstR2", "fill_container", "fit_content", "horizontal", justify="space_between", children=[
            txt("E2L", "新規売 必要証拠金 (10x = 10%)", size=12, color=TEXT_MUTED), num("E2V", f"¥{SIM['q2_margin']:,}", size=13, color=GOLD_SOFT, weight=700),
        ]),
        frame("EstR3", "fill_container", "fit_content", "horizontal", justify="space_between", children=[
            txt("E3L", "スプレッド・取引手数料（概算）", size=12, color=TEXT_MUTED), num("E3V", f"-¥{SIM['q2_fee']:,}", size=13, color=ROSE, weight=700),
        ]),
        frame("EstR4", "fill_container", "fit_content", "horizontal", justify="space_between", children=[
            txt("E4L", f"注文後の残余力 (¥{SIM['q2_pre_cash']:,}→)", size=13, color=CYAN, weight=700), num("E4V", f"¥{SIM['t42_rem_cash']:,}", size=14, color=TEAL, weight=800),
        ]),
    ])
    sheet_content = frame("BottomSheetCard", W, sheet_h + 24, "vertical", gap=9, padding=[10, 16, 24, 16], radius=24, fill=solid(SURFACE), border=stroke(BORDER_BRIGHT, 1.5), x=0, y=sheet_y, children=[
        frame("SheetHandleWrap", "fill_container", "fit_content", "horizontal", justify="center", children=[rect("DragHandle", 44, 4, solid("#475569"), 2)]),
        frame("SheetHeader", "fill_container", 48, "horizontal", align="center", justify="space_between", children=[
            frame("ShTitleCol", "fill_container", "fit_content", "vertical", gap=1, children=[
                txt("ShTitle", "USD/JPY ドテン売（新規売建て）", size=16, color="#FFFFFF", weight=700, width="fill_container", growth="fixed-width"),
                txt("ShSub", f"買10,000決済→新規売20,000 ｜ 現在値 {SIM['q2_rate']}", size=12, color=TEXT_MUTED, width="fill_container", growth="fixed-width"),
            ]),
            icon_btn("ShCloseBtn", "x", solid(SURFACE_DEEP), BORDER, TEXT_SEC, size=48),
        ]),
        qty_row, ratio_row, lev_card, calc_box,
        btn("AddQueueBtn", "同時発注キューに追加してチャートへ", solid(TEAL_BTN), ON_DARK_BTN, glyph="plus", height=50, size=14),
    ])
    return screen_root("06_Chart_OrderSheet", "/order-sheet", 0, Y_STEP, [android_status_bar("rgba(8,14,28,0.85)", 0, 0), android_gesture_bar(solid("rgba(0,0,0,0)"), 0, H - 24), sheet_content, scrim_rect, dim_bg], layout="none")


def build_07_pause_menu() -> dict[str, Any]:
    dim_bg = frame("DimmedCmdBg", W, H, "vertical", x=0, y=0, opacity=0.35, children=[
        frame("DimCmdSt", W, 32, "horizontal"),
        top_app_bar(f"TURN {SIM['t42_turn']} ｜ {SIM['t42_date']}", False, True),
        frame("DimSilhouette", "fill_container", "fill_container", "vertical", gap=10, padding=[12, 16], children=[
            frame("DsEq", "fill_container", 96, "vertical", gap=4, padding=[12, 14], radius=14, fill=solid(SURFACE), border=stroke(BORDER, 1.0), children=[
                txt("DsEqL", "総資産評価額", size=12, color=TEXT_MUTED), num("DsEqV", f"¥{SIM['t42_equity']:,}", size=22, color=TEXT_PRI),
            ]),
            frame("DsTiles", "fill_container", 84, "horizontal", gap=8, children=[
                frame("DsT1", "fill_container", 84, "vertical", padding=[10, 12], radius=12, fill=solid(SURFACE), children=[txt("DsT1N", "株式ETF", size=13, color=TEXT_SEC)]),
                frame("DsT2", "fill_container", 84, "vertical", padding=[10, 12], radius=12, fill=solid(SURFACE), children=[txt("DsT2N", "為替FX", size=13, color=TEXT_SEC)]),
            ]),
        ]),
    ])
    scrim = rect("PauseScrim", W, H, solid("rgba(5, 9, 20, 0.80)"), x=0, y=0)

    def setting_row(rid: str, glyph: str, title: str, right_node: dict[str, Any], sub: str | None = None) -> dict[str, Any]:
        mid = frame(f"{rid}_Mid", "fill_container", "fit_content", "vertical", gap=2, children=[
            txt(f"{rid}_T", title, size=14, color=TEXT_PRI, weight=600, width="fill_container", growth="fixed-width"),
        ] + ([txt(f"{rid}_S", sub, size=12, color=TEXT_MUTED, width="fill_container", growth="fixed-width")] if sub else []))
        return frame(rid, "fill_container", 58 if sub else 52, "horizontal", gap=10, padding=[0, 12], align="center", justify="space_between", radius=12, fill=solid(SURFACE_DEEP), border=stroke(BORDER, 1.0), children=[icon(f"{rid}_Ic", glyph, 18, CYAN), mid, right_node])

    modal = frame("PauseModalCard", 364, "fit_content", "vertical", gap=12, padding=[18, 18], radius=20, fill=solid(SURFACE), border=stroke(BORDER_BRIGHT, 1.5), x=24, y=144, children=[
        frame("PauseHdr", "fill_container", "fit_content", "horizontal", align="center", justify="space_between", children=[
            frame("PHL", "fit_content", "fit_content", "horizontal", gap=8, align="center", children=[
                icon("PauseBadgeIc", "pause", 20, CYAN), txt("PauseTitle", "ポーズ・中断メニュー", size=18, color="#FFFFFF", weight=700),
            ]),
            pill("AutoSavePill", "自動保存済", TEAL_BG, TEAL, glyph="circle-check", border_color=TEAL),
        ]),
        txt("IronmanSub", f"TURN {SIM['t42_turn']} ({SIM['t42_date']}) ｜ 過去ターンへの巻き戻しはできません。", size=12, color=TEXT_SEC, width="fill_container", growth="fixed-width"),
        btn("ResumeBtn", "ゲームを再開する", solid(TEAL_BTN), ON_DARK_BTN, glyph="play", height=52, size=15),
        btn("SaveQuitBtn", "手動セーブしてタイトルへ中断", solid(GOLD), ON_GOLD, glyph="bookmark", height=52, size=15, weight=800),
        setting_row("RowSound", "volume-2", "効果音・バイブ演出", {"type": "switch", "id": "sw_snd", "name": "SoundSwitch", "width": 52, "height": 30, "checked": True, "fill": solid(TEAL), "stroke": stroke(BORDER_BRIGHT, 1.0), "cornerRadius": 999}),
        setting_row("RowColorMap", "trending-up", "相場・損益カラー設定", pill("ColorMapVal", "国際式 緑↑/赤↓", TEAL_BG, TEAL, border_color=TEAL), sub="ローソク足・騰落率バッジの配色を切替"),
        setting_row("RowRules", "sliders-vertical", "現在のルール・増額プラン確認", icon_btn("RuleViewBtn", "chevron-right", solid(SURFACE), BORDER, TEXT_SEC, size=48)),
        btn("RetirePdfBtn", "ここでリタイアして最終戦績・PDFへ", solid(ROSE_BG), ROSE, glyph="file", height=48, radius=12, border_color=ROSE, size=14),
    ])
    return screen_root("07_Pause_Save_Menu", "/pause", X_STEP, Y_STEP, [android_status_bar(x=0, y=0), android_gesture_bar(x=0, y=H - 24), modal, scrim, dim_bg], layout="none")


def build_08_turn_reveal() -> dict[str, Any]:
    topbar = top_app_bar("2023/06/30 → 09/29", False, True, [pill("RevStreak", "5期連続+", GOLD, ON_GOLD, glyph="zap")], title_color=GOLD_SOFT, subtitle=f"TURN {SIM['t43_turn']} 期間決済・新規チャート開示")
    asset_tabs = frame("RevealAssetTabs", "fill_container", 48, "horizontal", gap=8, padding=[0, 14], align="center", children=[
        btn("RevTab_SPY", "SPY (株)", solid(TEAL_BG), TEAL, width=90, height=48, radius=10, border_color=TEAL, size=12, weight=700),
        btn("RevTab_Bond", "米10Y国債", solid(SURFACE), TEXT_PRI, width=96, height=48, radius=10, border_color=BORDER, size=12),
        btn("RevTab_Fund", "オルカン", solid(SURFACE), TEXT_PRI, width=86, height=48, radius=10, border_color=BORDER, size=12),
        btn("RevTab_FX", "USD/JPY", solid(SURFACE), TEXT_PRI, width=88, height=48, radius=10, border_color=BORDER, size=12),
    ])
    chart_card = frame("RevealChartCard", "fill_container", "fit_content", "vertical", gap=6, padding=[8, 10, 8, 10], radius=16, fill=solid(SURFACE), border=stroke(TEAL, 1.5), children=[
        frame("RevChartHdr", "fill_container", "fit_content", "horizontal", align="center", justify="space_between", children=[
            txt("RevChT", "SPY 新規開示チャート（Q3値動き）", size=13, color=TEAL, weight=700),
            num("RevChRet", "$443 → $427 (-3.6%)", size=12, color=ROSE, weight=700),
        ]),
        build_candlestick_chart_canvas("RevealChartCanvas", width=364, height=286, show_future_curtain=False, mode="reveal"),
    ])
    pnl_card = frame("RevealPnlCard", "fill_container", "fit_content", "vertical", gap=5, padding=[10, 14], radius=16, fill=lin_grad(150, [(0.0, "#042F2E"), (1.0, SURFACE)]), border=stroke(TEAL, 1.5), children=[
        frame("PnlTopHdr", "fill_container", "fit_content", "horizontal", gap=8, align="center", justify="space_between", children=[
            txt("PureGainLbl", "今期の純運用損益（元本除く）", size=12, color=TEXT_SEC, weight=600),
            pill("AchUnlockPill", "既発債ハンター解除", GOLD_BG, GOLD_SOFT, glyph="star", border_color=GOLD),
        ]),
        num("PureGainVal", f"+¥{SIM['t43_pure_gain']:,}  ({SIM['t43_pure_pct']})", size=24, color=TEAL, weight=800),
        frame("LedgerReconStrip", "fill_container", "fit_content", "vertical", gap=2, padding=[8, 10], radius=10, fill=solid(SURFACE_DEEP), children=[
            frame("LdgLine1a", "fill_container", "fit_content", "horizontal", justify="space_between", children=[
                txt("Ldg1aL", "キャピタル+¥143,900 / 利払配当+¥24,000", size=12, color=TEXT_SEC), num("Ldg1aV", "税等 -¥42,100", size=12, color=ROSE, weight=700),
            ]),
            frame("LdgLine2Row", "fill_container", "fit_content", "horizontal", justify="space_between", children=[
                txt("DepTxtL", "余剰資金の追加投入（元本増）", size=12, color=CYAN, weight=700), num("DepValR", f"+¥{SIM['t43_deposit']:,}", size=12, color=CYAN, weight=700),
            ]),
            frame("LdgLine3Row", "fill_container", "fit_content", "horizontal", justify="space_between", children=[
                txt("EndAssetL", f"期末総資産 (¥{SIM['t42_equity']:,}→)", size=13, color=TEXT_PRI, weight=700), num("EndAssetR", f"¥{SIM['t43_equity']:,}", size=14, color=GOLD_SOFT, weight=800),
            ]),
        ]),
    ])
    analyst_card = frame("QuarterlyAnalystCard", "fill_container", "fit_content", "vertical", gap=4, padding=[10, 14], radius=14, fill=solid(SURFACE), border=stroke(BORDER_BRIGHT, 1.2), children=[
        frame("AnaHdr", "fill_container", "fit_content", "horizontal", gap=6, align="center", children=[
            icon("AnaIc", "file", 15, GOLD_SOFT), txt("AnaT", "四半期末アナリスト解説（2023 Q3末）", size=13, color=GOLD_SOFT, weight=700),
        ]),
        txt("AnaBody", "「米債格下げとインフレ粘着で長期金利が上昇し米国株は調整。高利回りの既発国債の仕込み場が意識される一方、円安が日本資産を下支え。」", size=12, color=TEXT_SEC, width="fill_container", growth="fixed-width"),
    ])
    body = frame("RevealBody", "fill_container", "fill_container", "vertical", gap=8, padding=[4, 14, 10, 14], children=[chart_card, pnl_card, analyst_card])
    footer = sticky_footer([btn("ProceedTurnBtn", f"{SIM['t43_date']} の司令室へ進む", solid(TEAL_BTN), ON_DARK_BTN, glyph="arrow-right", height=52, size=15)])
    return screen_root("08_Turn_Reveal_Chart", "/turn-reveal", X_STEP * 2, Y_STEP, [android_status_bar(), topbar, asset_tabs, body, footer, android_gesture_bar(solid(SURFACE_DEEP))])


def build_09_portfolio_stats() -> dict[str, Any]:
    """Screen 09 Tab 1 ONLY: Overview + Equal-Interval Equity Curve + P&L/Cost Breakdown + Asset Class Allocation Totals."""
    topbar = top_app_bar("戦績・保有詳細", True, True, [pill("StatsRank", "RANK S", GOLD, ON_GOLD, glyph="star")], subtitle=f"TURN {SIM['t43_turn']} ｜ {SIM['t43_date']}")
    subtabs = frame("PortfolioSubTabs", "fill_container", 48, "horizontal", gap=8, padding=[0, 14], children=[
        btn("Pt_Overview", "総評・内訳", solid(TEAL_BG), TEAL, height=48, radius=10, border_color=TEAL, size=12, weight=700),
        btn("Pt_Holdings", "保有銘柄別 (5)", solid(SURFACE), TEXT_PRI, height=48, radius=10, border_color=BORDER, size=12),
        btn("Pt_History", "売買履歴", solid(SURFACE), TEXT_PRI, width=96, height=48, radius=10, border_color=BORDER, size=12),
    ])
    curve_card = frame("BenchmarkCard", "fill_container", "fit_content", "vertical", gap=6, padding=[10, 14], radius=16, fill=solid(SURFACE), border=stroke(GOLD, 1.5), children=[
        frame("BcTop", "fill_container", "fit_content", "horizontal", align="center", justify="space_between", children=[
            frame("BcL", "fit_content", "fit_content", "vertical", gap=1, children=[
                txt("BcSub", "総評価額（対定額積立 +¥248,000 勝利）", size=12, color=GOLD_SOFT, weight=600),
                num("BcVal", f"¥{SIM['t43_equity']:,}", size=24, color="#FFFFFF", weight=800),
            ]),
            frame("BcR", "fit_content", "fit_content", "vertical", gap=1, align="end", children=[
                num("BcPrin", f"累計元本 ¥{SIM['t43_principal']:,}", size=12, color=TEXT_SEC, weight=600),
                num("BcPct", f"+¥{SIM['t43_cum_pnl']:,} ({SIM['t43_cum_pct']})", size=12, color=TEAL, weight=800),
            ]),
        ]),
        swatch_legend_row(),
        build_equity_curve_chart(principal_end_man=353.0, dca_end_man=424.3, player_end_man=449.1, y_max_man=500.0, y_min_man=100.0),
    ])

    def ldg(k: str, l: str, v: str, vc: str) -> dict[str, Any]:
        return frame(k, "fill_container", "fit_content", "horizontal", justify="space_between", children=[
            txt(f"{k}_L", l, size=12, color=TEXT_SEC), num(f"{k}_V", v, size=13, color=vc, weight=700),
        ])

    ledger_card = frame("CostTaxLedgerCard", "fill_container", "fit_content", "vertical", gap=5, padding=[10, 14], radius=14, fill=solid(SURFACE), border=stroke(BORDER, 1.2), children=[
        txt("LdgHdr", "累積コスト・インカム・税(20.315%) 完全内訳", size=13, color=TEXT_PRI, weight=700),
        ldg("LdCap", "キャピタルゲイン（確定+評価）", "+¥896,400", TEAL),
        ldg("LdInc", "配当・投信分配金・既発国債利払", "+¥272,600", TEAL),
        ldg("LdSwp", "FXスワップ金利", "+¥41,800", TEAL),
        ldg("LdFee", "売買手数料・為替スプレッド", "-¥68,400", ROSE),
        ldg("LdTax", "譲渡益・配当課税 (20.315%)", "-¥181,200", ROSE),
    ])

    alloc_card = frame("AllocationReconCard", "fill_container", "fit_content", "vertical", gap=6, padding=[10, 14], radius=14, fill=solid(SURFACE), border=stroke(BORDER_BRIGHT, 1.2), children=[
        frame("AlHdr", "fill_container", "fit_content", "horizontal", justify="space_between", align="center", children=[
            txt("AlT", "総評価額の内訳バランス（合計一致）", size=13, color=TEXT_PRI, weight=700),
            num("AlSum", f"¥{SIM['t43_equity']:,}", size=13, color=GOLD_SOFT, weight=800),
        ]),
        frame("AlBarTrack", "fill_container", 10, "horizontal", gap=2, radius=999, clip=True, children=[
            rect("BarEtf", 164, 10, solid(TEAL)),
            rect("BarFund", 108, 10, solid(GOLD)),
            rect("BarBond", 24, 10, solid(CYAN)),
            rect("BarFx", 24, 10, solid(VIOLET_BORDER)),
            rect("BarCash", 36, 10, solid("#64748B")),
        ]),
        ldg("Al1", "株式ETF (2銘柄) ＋ 投資信託", f"¥{SIM['t43_h_spy'] + SIM['t43_h_1625'] + SIM['t43_h_fund']:,}", TEXT_PRI),
        ldg("Al2", "既発国債 ＋ FX純資産(証拠金¥28.86万−評価損)", f"¥{SIM['t43_h_bond'] + SIM['t43_h_fx_net']:,}", VIOLET_SOFT),
        ldg("Al3", "日本円 現金残高（余力）", f"¥{SIM['t43_h_cash']:,}", CYAN),
    ])

    body = frame("PortfolioBody", "fill_container", "fill_container", "vertical", gap=8, padding=[6, 14, 10, 14], children=[curve_card, ledger_card, alloc_card])
    footer = sticky_footer([btn("MidPdfBtn", "中間戦績レポート (PDF) を保存", solid(TEAL_BTN), ON_DARK_BTN, glyph="download", height=52, size=14)])
    return screen_root("09_Portfolio_Stats", "/portfolio-stats", X_STEP * 3, Y_STEP, [android_status_bar(), topbar, subtabs, body, footer, android_gesture_bar(solid(SURFACE_DEEP))])


def build_10_final_result() -> dict[str, Any]:
    topbar = top_app_bar("最終戦績レポート（完結）", False, False, title_color=GOLD_SOFT, subtitle="全70ターン記録確定・過去再開不可")
    rank_hero = frame("FinalRankHero", "fill_container", "fit_content", "vertical", gap=8, padding=[12, 14], radius=18, fill=lin_grad(145, [(0.0, "#1E293B"), (0.5, "#0F172A"), (1.0, "#2D1E07")]), border=stroke(GOLD, 2.0), children=[
        frame("FinTop", "fill_container", "fit_content", "horizontal", align="center", justify="space_between", children=[
            frame("FinTitles", "fill_container", "fit_content", "vertical", gap=3, children=[
                pill("FinBadge", "全70ターン完走・1カ月・③レバあり", "#082F49", CYAN, glyph="circle-check", border_color=CYAN),
                txt("FinPeriod", "2020/03/02 〜 2025/12/30", size=12, color=TEXT_SEC, weight=600),
                txt("FinTitleBadge", "称号：鉄人の相場師・既発債ハンター", size=13, color=GOLD_SOFT, weight=700, width="fill_container", growth="fixed-width"),
            ]),
            frame("RankStamp", 76, 72, "vertical", gap=0, align="center", justify="center", radius=14, fill=solid(GOLD), children=[
                txt("RkLbl", "RANK", size=12, color=ON_GOLD, weight=800), num("RkChar", "S", size=28, color=ON_GOLD, weight=800),
            ]),
        ]),
        frame("FinEquityBox", "fill_container", "fit_content", "horizontal", padding=[8, 12], align="center", justify="space_between", radius=12, fill=solid(SURFACE_DEEP), children=[
            frame("FeL", "fit_content", "fit_content", "vertical", gap=1, children=[
                txt("FeLL", "最終総資産評価額", size=12, color=TEXT_MUTED), num("FeLV", "¥6,842,500", size=22, color="#FFFFFF", weight=800),
            ]),
            frame("FeR", "fit_content", "fit_content", "vertical", gap=1, align="end", children=[
                txt("FeRL", "累計元本 ¥4,210,000", size=12, color=TEXT_MUTED), num("FeRV", "+¥2,632,500 (+62.5%)", size=13, color=TEAL, weight=800),
            ]),
        ]),
        frame("BenchDuelRow", "fill_container", "fit_content", "horizontal", gap=8, children=[
            frame("Duel1", "fill_container", "fit_content", "vertical", gap=1, padding=[6, 10], radius=10, fill=solid(TEAL_BG), border=stroke(TEAL, 1.0), children=[
                txt("D1T", "対 一括投資", size=12, color=TEXT_SEC), num("D1V", "+¥412,000 勝利", size=13, color=TEAL, weight=800),
            ]),
            frame("Duel2", "fill_container", "fit_content", "vertical", gap=1, padding=[6, 10], radius=10, fill=solid(TEAL_BG), border=stroke(TEAL, 1.0), children=[
                txt("D2T", "対 定額積立", size=12, color=TEXT_SEC), num("D2V", "+¥589,000 勝利", size=13, color=TEAL, weight=800),
            ]),
        ]),
    ])

    fin_curve = frame("FinalCurveCard", "fill_container", "fit_content", "vertical", gap=4, padding=[10, 14], radius=14, fill=solid(SURFACE), border=stroke(BORDER, 1.2), children=[
        frame("FcHdrRow", "fill_container", "fit_content", "horizontal", justify="space_between", align="center", children=[
            txt("FcHdr", "全70ターン資産推移・対ベンチマーク", size=13, color=TEXT_PRI, weight=700),
            num("FcDd", "最大DD -11.4%", size=12, color=ROSE, weight=700),
        ]),
        swatch_legend_row(),
        build_equity_curve_chart(height=124, principal_end_man=421.0, dca_end_man=625.3, player_end_man=684.2, y_max_man=700.0, y_min_man=100.0, x_dates=["2020/03", "2023/01", "2025/12"]),
    ])

    fin_stats = frame("FinalMetricsSummary", "fill_container", "fit_content", "vertical", gap=4, padding=[10, 14], radius=14, fill=solid(SURFACE), border=stroke(CYAN, 1.2), children=[
        frame("FmRow1", "fill_container", "fit_content", "horizontal", justify="space_between", children=[
            txt("F1L", "通算ターン勝率", size=12, color=TEXT_SEC), num("F1V", "68.6% (48/70期) ｜ 5連勝", size=12, color=GOLD_SOFT, weight=700),
        ]),
        frame("FmRow2", "fill_container", "fit_content", "horizontal", justify="space_between", children=[
            txt("F2L", "手数料・スプレッド計", size=12, color=TEXT_SEC), num("F2V", "-¥142,400", size=13, color=ROSE, weight=700),
        ]),
        frame("FmRow3", "fill_container", "fit_content", "horizontal", justify="space_between", children=[
            txt("F3L", "譲渡益・配当課税 (20.315%)", size=12, color=TEXT_SEC), num("F3V", "-¥498,100", size=13, color=ROSE, weight=700),
        ]),
        txt("FmPdfNote", "PDF (A4全4ページ) に全70ターン約定・年別課税・アナリスト総括を収録", size=12, color=CYAN, width="fill_container", growth="fixed-width"),
    ])

    body = frame("FinalBody", "fill_container", "fill_container", "vertical", gap=8, padding=[6, 14, 8, 14], children=[rank_hero, fin_curve, fin_stats])
    footer = sticky_footer([
        btn("FinalDownloadPdf", "最終投資戦績レポート（PDF）をダウンロード", solid(GOLD), ON_GOLD, glyph="download", height=50, size=14, weight=800),
        frame("FinalNavRow", "fill_container", 48, "horizontal", gap=8, children=[
            btn("FinTitleBtn", "タイトルへ戻る", solid(SURFACE), TEXT_PRI, glyph="home", height=48, radius=12, border_color=BORDER_BRIGHT, size=13),
            btn("FinReplayBtn", "新データで再挑戦", solid(TEAL_BTN), ON_DARK_BTN, glyph="play", height=48, radius=12, size=13),
        ]),
    ])
    return screen_root("10_Final_Result_PDF", "/final-result", X_STEP * 4, Y_STEP, [android_status_bar(), topbar, body, footer, android_gesture_bar(solid(SURFACE_DEEP))])


EMOJI_RE = re.compile(r"[\U0001F300-\U0001FAFF\u2600-\u27BF]")


def verify_financial_truth() -> None:
    assert SIM["t42_equity"] - SIM["t42_principal"] == SIM["t42_pnl"]
    assert SIM["t42_pre_cash"] - SIM["q1_tot"] - SIM["q3_tot"] == SIM["q2_pre_cash"]
    assert SIM["q2_margin"] + SIM["q2_fee"] == SIM["q2_tot"]
    assert SIM["q1_tot"] + SIM["q2_tot"] + SIM["q3_tot"] == SIM["t42_q_sum"]
    assert SIM["t42_pre_cash"] - SIM["t42_q_sum"] == SIM["t42_rem_cash"]
    assert SIM["t42_principal"] + SIM["t43_deposit"] == SIM["t43_principal"]
    assert SIM["t42_equity"] + SIM["t43_pure_gain"] + SIM["t43_deposit"] == SIM["t43_equity"]
    assert SIM["t43_equity"] - SIM["t43_principal"] == SIM["t43_cum_pnl"]
    assert SIM["t43_h_fx_margin"] + SIM["t43_h_fx_unreal"] == SIM["t43_h_fx_net"]
    h_sum = SIM["t43_h_spy"] + SIM["t43_h_1625"] + SIM["t43_h_bond"] + SIM["t43_h_fund"] + SIM["t43_h_fx_net"] + SIM["t43_h_cash"]
    assert h_sum == SIM["t43_equity"], f"Holdings {h_sum} != {SIM['t43_equity']}"


def audit_doc(doc: dict[str, Any]) -> None:
    verify_financial_truth()
    issues = []
    screens = doc["children"]
    assert len(screens) == 21, f"Expected 21 screens, got {len(screens)}"
    interactive_re = re.compile(r"(Btn|Toggle|Preset|CP_|Iv|Sym_|Flt_|Act_|Tab|R\d+|L\d+x|RowSound|RowColorMap|RowRules|SaveSlot3|DateRangeBox|Scen|OwS\d)")

    def walk(n: dict[str, Any], root_name: str) -> None:
        t, nm = n.get("type"), n.get("name", "")
        if t == "text":
            fs, cnt = n.get("fontSize", 0), n.get("content", "")
            if fs < 12:
                issues.append(f"{root_name}/{nm}: fontSize {fs} < 12")
            if EMOJI_RE.search(cnt):
                issues.append(f"{root_name}/{nm}: emoji in '{cnt}'")
            if "※" in cnt or "例①" in cnt or "例②" in cnt:
                issues.append(f"{root_name}/{nm}: dev spec memo leak '{cnt}'")
        st = n.get("stroke")
        if isinstance(st, dict) and not isinstance(st.get("thickness"), (int, float)):
            issues.append(f"{root_name}/{nm}: non-uniform stroke")
        if t == "frame" and interactive_re.search(nm):
            h, w = n.get("height"), n.get("width")
            if isinstance(h, (int, float)) and h < 48:
                issues.append(f"{root_name}/{nm}: height {h} < 48")
            if isinstance(w, (int, float)) and w < 48:
                issues.append(f"{root_name}/{nm}: width {w} < 48")
        for c in n.get("children", []):
            walk(c, root_name)

    for s in screens:
        if s["width"] != W or s["height"] != H:
            issues.append(f"{s['name']}: size != {W}x{H}")
        walk(s, s["name"])

    if issues:
        raise AssertionError("Design audit failed:\n  - " + "\n  - ".join(issues))
    print(f"Python audit PASSED: 21 screens all {W}x{H}, 1-yen reconciled math, zero spec-note leaks, minFont>=12, touch>=48px.")


def main() -> None:
    hero_uri = hero_b64()
    screens = [
        build_01_title(hero_uri), build_02_setup_rules(), build_03_setup_capital(), build_04_command_room(), build_05_market_chart(),
        build_06_order_sheet(), build_07_pause_menu(), build_08_turn_reveal(), build_09_portfolio_stats(), build_10_final_result(),
        build_11_title_completed_full(), build_12_setup_realtime_custom(), build_13_setup_capital_bonus_modal(),
        build_14_pause_rules_and_commit_confirm(), build_15_final_retired_early(),
        build_16_market_bond(), build_17_market_fund(), build_18_market_fx(), build_19_portfolio_holdings_tab(), build_20_portfolio_history_tab(),
        build_21_cmd_idle_commit_confirm(),
    ]
    design_md = (
        "# 時限トレード (PeriodTrader) — Android Game UI Architecture (v3)\n\n"
        "- Canvas: Unitary `412x915` Android Edge-to-Edge viewport across 21 specification screens (`32px` status bar with `x=186..226` center punch-hole safe zone + `56px` TopAppBar + scrollable body + divider-backed pinned footer + `24px` gesture inset).\n"
        "- Small Device (`360x800`) & Font Scale Policy: `TopAppBar`, `AssetChips/SubTabs`, and `StickyFooter` remain pinned while `body` scrolls vertically inside bounded height.\n"
        "- Financial Truth Consistency: 100% 1-yen reconciled math across `01`, `04`, `06`, `08`, `09`, `19` (`¥4,285,400` T42 -> `¥4,491,200` T43; exact fee-inclusive queue `¥682,600`; uniform `10x` / `10.0x` FX leverage; equal-interval equity Y-axis `¥500万/¥300万/¥100万`).\n"
        "- Complete State Matrix (Screens `11..21`): Full-slot overwrite & completed/retired save states, realtime lock & custom date picker, bonus step editor + total principal forecast, rule overview modal, idle commit confirmation modal, bond/fund/FX battlefields, holdings & trade-history tabs.\n"
    )
    doc = {"version": "1.0.0", "name": "period_trader", "designMd": {"raw": design_md, "projectName": "時限トレード (PeriodTrader)", "visualTheme": design_md}, "children": screens}
    audit_doc(doc)
    with open(OUT_OP, "w", encoding="utf-8") as f:
        json.dump(doc, f, ensure_ascii=False, indent=2)
    print(f"Wrote {OUT_OP} ({os.path.getsize(OUT_OP):,} bytes)")


if __name__ == "__main__":
    main()
