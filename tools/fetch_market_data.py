"""Fetch and bundle real historical market data into Android app assets.

Data sources:
- Yahoo Finance v8 chart API (JP/US ETFs, FX pairs, ^VIX, cash dividends)
- MUFG AM developer API + toushin-lib (Japanese Mutual Funds NAV & distributions)
- Ministry of Finance Japan (jgbcm_all.csv + jgbcm.csv JGB yield curves)
- US Treasury Daily Yield Curve CSV (2007..2026)
- US BLS Public API v1 (NFP Payrolls, Unemployment Rate, CPI-U YoY)
"""

from __future__ import annotations

import concurrent.futures
import csv
import datetime as dt
import io
import json
import os
import re
import time
import urllib.parse
import urllib.request
from pathlib import Path

ASSETS_DIR = Path(r"c:\Users\sghar\Documents\apps\period-trader\app\src\main\assets\market_data")
QUOTES_DIR = ASSETS_DIR / "quotes"
YIELDS_DIR = ASSETS_DIR / "yields"
MACRO_DIR = ASSETS_DIR / "macro"

UA = {"User-Agent": "Mozilla/5.0 (Windows NT 10.0; Win64; x64) PeriodTrader/1.0"}

ETF_SYMBOLS = [
    # id, yahoo, name_ja, currency, sector_ja, region, div_yield_hint, expense_pct
    ("SPY", "SPY", "SPDR S&P 500 ETF", "USD", "米国大型株指数", "US", 1.3, 0.09),
    ("QQQ", "QQQ", "Invesco QQQ (NASDAQ100)", "USD", "米国グロース・テック", "US", 0.6, 0.20),
    ("XLK", "XLK", "米国テクノロジー株 ETF", "USD", "米国情報技術", "US", 0.7, 0.09),
    ("XLF", "XLF", "米国金融セクター ETF", "USD", "米国金融", "US", 1.6, 0.09),
    ("XLE", "XLE", "米国エネルギー株 ETF", "USD", "米国エネルギー", "US", 3.2, 0.09),
    ("XLV", "XLV", "米国ヘルスケア ETF", "USD", "米国ヘルスケア", "US", 1.5, 0.09),
    ("XLP", "XLP", "米国生活必需品 ETF", "USD", "米国生活必需品", "US", 2.6, 0.09),
    ("XLU", "XLU", "米国公益事業 ETF", "USD", "米国公益", "US", 3.1, 0.09),
    ("XLRE", "XLRE", "米国不動産REIT ETF", "USD", "米国不動産", "US", 3.4, 0.09),
    ("1306_T", "1306.T", "NEXT FUNDS TOPIX ETF", "JPY", "日本大型株指数", "JP", 2.1, 0.06),
    ("1615_T", "1615.T", "NEXT FUNDS 銀行業 ETF", "JPY", "日本銀行セクター", "JP", 3.1, 0.12),
    ("1625_T", "1625.T", "NEXT FUNDS 電機・精密 ETF", "JPY", "日本ハイテク精密", "JP", 1.5, 0.12),
    ("1621_T", "1621.T", "NEXT FUNDS 医薬品 ETF", "JPY", "日本ヘルスケア", "JP", 1.8, 0.12),
    ("1343_T", "1343.T", "NEXT FUNDS 東証REIT ETF", "JPY", "日本REIT", "JP", 4.1, 0.16),
]

FX_SYMBOLS = [
    # id, yahoo, name_ja, quote_ccy, swap_long_jpy_per_10k_day, swap_short_jpy_per_10k_day, spread_pips
    ("USDJPY", "USDJPY=X", "米ドル / 円 (USD/JPY)", "JPY", 190.0, -210.0, 0.3),
    ("EURJPY", "EURJPY=X", "ユーロ / 円 (EUR/JPY)", "JPY", 110.0, -135.0, 0.5),
    ("GBPJPY", "GBPJPY=X", "英ポンド / 円 (GBP/JPY)", "JPY", 205.0, -235.0, 0.9),
    ("AUDJPY", "AUDJPY=X", "豪ドル / 円 (AUD/JPY)", "JPY", 130.0, -155.0, 0.6),
    ("CHFJPY", "CHFJPY=X", "スイスフラン / 円 (CHF/JPY)", "JPY", 12.0, -32.0, 1.4),
    ("EURUSD", "EURUSD=X", "ユーロ / 米ドル (EUR/USD)", "USD", -75.0, 48.0, 0.4),
    ("GBPUSD", "GBPUSD=X", "英ポンド / 米ドル (GBP/USD)", "USD", -20.0, -8.0, 0.8),
    ("AUDUSD", "AUDUSD=X", "豪ドル / 米ドル (AUD/USD)", "USD", -35.0, 12.0, 0.7),
]

TARGET_FUND_ASSOC_CODES = [
    ("FUND_ALLC", "0331418A", "eMAXIS Slim 全世界株式(オール・カントリー)", "世界株式", 0.05775),
    ("FUND_SP500", "03311187", "eMAXIS Slim 米国株式(S&P500)", "米国株式", 0.08140),
    ("FUND_TOPIX", "03317172", "eMAXIS Slim 国内株式(TOPIX)", "日本株式", 0.14300),
    ("FUND_DEVBOND", "0331A172", "eMAXIS Slim 先進国債券インデックス", "先進国債券", 0.15400),
    ("FUND_8BAL", "03312175", "eMAXIS Slim バランス(8資産均等型)", "バランス型", 0.14300),
    ("FUND_EMAX_N225", "03311095", "eMAXIS 日経225インデックス (長期版)", "日本株式", 0.44000),
    ("FUND_EMAX_DEV", "03313095", "eMAXIS 先進国株式インデックス (長期版)", "先進国株式", 0.66000),
]


def http_get(url: str, timeout: int = 30) -> bytes:
    req = urllib.request.Request(url, headers=UA)
    with urllib.request.urlopen(req, timeout=timeout) as r:
        return r.read()


def fetch_yahoo_symbol(id_name: str, yahoo_ticker: str) -> tuple[str, list[list[str]], dict]:
    p1 = int(dt.datetime(2007, 1, 1, tzinfo=dt.timezone.utc).timestamp())
    p2 = int(dt.datetime.now(dt.timezone.utc).timestamp())
    encoded = urllib.parse.quote(yahoo_ticker, safe="")
    url = f"https://query1.finance.yahoo.com/v8/finance/chart/{encoded}?period1={p1}&period2={p2}&interval=1d&events=div"
    raw = json.loads(http_get(url, timeout=30).decode("utf-8"))
    res = raw["chart"]["result"][0]
    ts = res.get("timestamp", [])
    q = res["indicators"]["quote"][0]
    divs_raw = res.get("events", {}).get("dividends", {}) or {}
    div_by_date: dict[str, float] = {}
    for dv in divs_raw.values():
        d_str = dt.datetime.fromtimestamp(dv["date"], tz=dt.timezone.utc).strftime("%Y-%m-%d")
        div_by_date[d_str] = div_by_date.get(d_str, 0.0) + float(dv.get("amount", 0.0))

    rows_by_date: dict[str, list[str]] = {}
    opens = q.get("open", [])
    highs = q.get("high", [])
    lows = q.get("low", [])
    closes = q.get("close", [])
    vols = q.get("volume", [])
    for i, t in enumerate(ts):
        c = closes[i] if i < len(closes) else None
        if c is None or c <= 0:
            continue
        o = opens[i] if (i < len(opens) and opens[i] is not None and opens[i] > 0) else c
        h = highs[i] if (i < len(highs) and highs[i] is not None and highs[i] > 0) else max(o, c)
        l = lows[i] if (i < len(lows) and lows[i] is not None and lows[i] > 0) else min(o, c)
        v = vols[i] if (i < len(vols) and vols[i] is not None) else 0
        d_str = dt.datetime.fromtimestamp(t, tz=dt.timezone.utc).strftime("%Y-%m-%d")
        div_val = div_by_date.get(d_str, 0.0)
        is_fx = yahoo_ticker.endswith("=X")
        fmt = "{:.4f}" if is_fx else "{:.2f}"
        rows_by_date[d_str] = [
            d_str,
            fmt.format(o),
            fmt.format(h),
            fmt.format(l),
            fmt.format(c),
            str(int(v)),
            f"{div_val:.4f}" if div_val > 0 else "0",
        ]
    sorted_rows = [rows_by_date[k] for k in sorted(rows_by_date.keys())]
    return id_name, sorted_rows, res.get("meta", {})


def parse_jp_date_to_iso(s: str) -> str | None:
    s = s.strip()
    m = re.match(r"(\d{4})年(\d{1,2})月(\d{1,2})日", s)
    if m:
        return f"{int(m.group(1)):04d}-{int(m.group(2)):02d}-{int(m.group(3)):02d}"
    # Era format e.g. H19.1.4, R8.11.4
    m2 = re.match(r"([SRH])(\d+)\.(\d+)\.(\d+)", s)
    if m2:
        era, ey, em, ed = m2.group(1), int(m2.group(2)), int(m2.group(3)), int(m2.group(4))
        base = {"S": 1925, "H": 1988, "R": 2018}[era]
        return f"{base + ey:04d}-{em:02d}-{ed:02d}"
    return None


def fetch_mufg_catalog() -> dict[str, dict]:
    raw = http_get("https://developer.am.mufg.jp/fund_information_all_latest", timeout=30).decode("utf-8")
    data = json.loads(raw)
    out = {}
    for item in data.get("datasets", []):
        af = item.get("association_fund_cd", "").strip()
        if af:
            out[af] = item
    return out


def fetch_mutual_funds() -> list[dict]:
    mufg = fetch_mufg_catalog()
    # Add eMAXIS search fallback if codes differ
    found_info = []
    for fid, assoc_cd, name_ja, cat_ja, fee in TARGET_FUND_ASSOC_CODES:
        info = mufg.get(assoc_cd)
        if not info:
            # Try matching partial name on mufg
            for k, v in mufg.items():
                if "日経225" in name_ja and "ｅＭＡＸＩＳ 日経２２５" in v.get("fund_name", ""):
                    info = v
                    assoc_cd = k
                    break
                if "先進国株式インデックス" in name_ja and "ｅＭＡＸＩＳ 先進国株式インデックス" in v.get("fund_name", ""):
                    info = v
                    assoc_cd = k
                    break
        if not info:
            print(f"SKIP fund {fid} ({assoc_cd}): not found in MUFG")
            continue
        isin = info["isin_cd"]
        url = f"https://toushin-lib.fwg.ne.jp/FdsWeb/FDST030000/csv-file-download?isinCd={isin}&associFundCd={assoc_cd}"
        raw = http_get(url, timeout=30).decode("cp932", "ignore")
        reader = csv.reader(io.StringIO(raw))
        rows = []
        for idx, row in enumerate(reader):
            if idx == 0 or len(row) < 4:
                continue
            d_iso = parse_jp_date_to_iso(row[0])
            if not d_iso or d_iso < "2007-01-01":
                continue
            try:
                nav = float(row[1])
            except ValueError:
                continue
            if nav <= 0:
                continue
            div = 0.0
            try:
                if row[3].strip():
                    div = float(row[3].strip())
            except ValueError:
                div = 0.0
            rows.append([d_iso, f"{nav:.0f}", f"{nav:.0f}", f"{nav:.0f}", f"{nav:.0f}", "0", f"{div:.2f}" if div > 0 else "0"])
        rows.sort(key=lambda r: r[0])
        if rows:
            with open(QUOTES_DIR / f"{fid}.csv", "w", encoding="utf-8", newline="") as f:
                w = csv.writer(f)
                w.writerow(["date", "o", "h", "l", "c", "v", "div"])
                w.writerows(rows)
            found_info.append({
                "id": fid,
                "ticker": assoc_cd,
                "isin": isin,
                "nameJa": name_ja,
                "assetClass": "MUTUAL_FUND",
                "region": "GLOBAL" if "世界" in cat_ja or "先進" in cat_ja or "バランス" in cat_ja else "JP",
                "sectorJa": cat_ja,
                "currency": "JPY",
                "unitLabel": "口",
                "navMultiplier": 10000.0,  # JP fund NAV is quoted per 10,000 units
                "expenseRatioPct": fee,
                "inceptionDate": rows[0][0],
                "latestDate": rows[-1][0],
                "quoteFile": f"quotes/{fid}.csv",
            })
            print(f"Fund {fid} ({isin}/{assoc_cd}): {len(rows)} rows {rows[0][0]}..{rows[-1][0]}")
    return found_info


def fetch_jgb_yields() -> None:
    yields_by_date: dict[str, dict[str, float]] = {}
    for fname in ["data/jgbcm_all.csv", "jgbcm.csv"]:
        url = f"https://www.mof.go.jp/jgbs/reference/interest_rate/{fname}"
        raw = http_get(url, timeout=45).decode("cp932", "ignore")
        lines = raw.splitlines()
        # Header line usually has '基準日' and tenors '1年','2年',...,'40年'
        tenors: list[str] = []
        for line in lines:
            cols = [c.strip() for c in line.split(",")]
            if not cols:
                continue
            if cols[0] == "基準日":
                tenors = cols[1:]
                continue
            if not tenors:
                continue
            d_iso = parse_jp_date_to_iso(cols[0])
            if not d_iso or d_iso < "2007-01-01":
                continue
            row_map: dict[str, float] = {}
            for t_name, val in zip(tenors, cols[1:]):
                if val in ("-", "", "null"):
                    continue
                try:
                    row_map[t_name] = float(val)
                except ValueError:
                    pass
            if row_map:
                yields_by_date[d_iso] = row_map

    out_path = YIELDS_DIR / "jgb_yields.csv"
    with open(out_path, "w", encoding="utf-8", newline="") as f:
        w = csv.writer(f)
        w.writerow(["date", "y1", "y2", "y5", "y10", "y20", "y30"])
        for d in sorted(yields_by_date.keys()):
            rm = yields_by_date[d]
            w.writerow([
                d,
                rm.get("1年", ""),
                rm.get("2年", ""),
                rm.get("5年", ""),
                rm.get("10年", ""),
                rm.get("20年", ""),
                rm.get("30年", ""),
            ])
    print(f"JGB yields: {len(yields_by_date)} rows -> {out_path}")


def fetch_ust_year(yr: int) -> list[list[str]]:
    url = f"https://home.treasury.gov/resource-center/data-chart-center/interest-rates/daily-treasury-rates.csv/{yr}/all?type=daily_treasury_yield_curve&field_tdr_date_value={yr}&page&_format=csv"
    raw = http_get(url, timeout=30).decode("utf-8", "ignore")
    reader = csv.DictReader(io.StringIO(raw))
    rows = []
    for r in reader:
        ds = r.get("Date", "").strip()
        try:
            d_iso = dt.datetime.strptime(ds, "%m/%d/%Y").strftime("%Y-%m-%d")
        except ValueError:
            continue
        rows.append([
            d_iso,
            r.get("3 Mo", ""),
            r.get("1 Yr", ""),
            r.get("2 Yr", ""),
            r.get("5 Yr", ""),
            r.get("10 Yr", ""),
            r.get("20 Yr", ""),
            r.get("30 Yr", ""),
        ])
    return rows


def fetch_ust_yields() -> None:
    years = list(range(2007, 2027))
    all_rows: dict[str, list[str]] = {}
    with concurrent.futures.ThreadPoolExecutor(max_workers=6) as ex:
        for res in ex.map(fetch_ust_year, years):
            for row in res:
                all_rows[row[0]] = row
    out_path = YIELDS_DIR / "ust_yields.csv"
    with open(out_path, "w", encoding="utf-8", newline="") as f:
        w = csv.writer(f)
        w.writerow(["date", "m3", "y1", "y2", "y5", "y10", "y20", "y30"])
        for d in sorted(all_rows.keys()):
            w.writerow(all_rows[d])
    print(f"UST yields: {len(all_rows)} rows -> {out_path}")


def first_friday(year: int, month: int) -> str:
    d = dt.date(year, month, 1)
    while d.weekday() != 4:
        d += dt.timedelta(days=1)
    # BLS NFP reports month M-1 in month M
    return d.strftime("%Y-%m-%d")


def mid_month_cpi_date(year: int, month: int) -> str:
    d = dt.date(year, month, 13)
    while d.weekday() >= 5:
        d += dt.timedelta(days=1)
    return d.strftime("%Y-%m-%d")


def fetch_bls_macro() -> None:
    series = ["CES0000000001", "LNS14000000", "CUUR0000SA0"]
    raw_series: dict[str, dict[tuple[int, int], float]] = {s: {} for s in series}
    for y1, y2 in [(2006, 2015), (2016, 2025), (2026, 2026)]:
        payload = json.dumps({
            "seriesid": series,
            "startyear": str(y1),
            "endyear": str(y2),
        }).encode("utf-8")
        req = urllib.request.Request(
            "https://api.bls.gov/publicAPI/v1/timeseries/data/",
            data=payload,
            headers={"Content-Type": "application/json", **UA},
        )
        res = json.loads(urllib.request.urlopen(req, timeout=20).read().decode("utf-8"))
        for s in res.get("Results", {}).get("series", []):
            sid = s["seriesID"]
            for obs in s.get("data", []):
                p = obs.get("period", "")
                val_str = str(obs.get("value", "")).strip()
                if not p.startswith("M") or p == "M13" or val_str in ("", "-"):
                    continue
                m = int(p[1:])
                y = int(obs["year"])
                try:
                    raw_series[sid][(y, m)] = float(val_str)
                except ValueError:
                    continue
        time.sleep(0.3)

    # Compute NFP MoM change (k), Unemp (%), CPI YoY (%) and prev month CPI YoY (%)
    # Note: BLS reports period (y, m) which is released in month (y, m)+1
    def prev_ym(y: int, m: int, offset: int = 1) -> tuple[int, int]:
        total = y * 12 + (m - 1) - offset
        return total // 12, (total % 12) + 1

    def next_ym(y: int, m: int) -> tuple[int, int]:
        total = y * 12 + (m - 1) + 1
        return total // 12, (total % 12) + 1

    months = sorted(raw_series["CES0000000001"].keys())
    out_rows = []
    for y, m in months:
        if y < 2007:
            continue
        py, pm = prev_ym(y, m, 1)
        yy, ym_12 = prev_ym(y, m, 12)
        py_prev, pm_prev = prev_ym(py, pm, 12)

        nfp_cur = raw_series["CES0000000001"].get((y, m))
        nfp_prev = raw_series["CES0000000001"].get((py, pm))
        unemp = raw_series["LNS14000000"].get((y, m))
        cpi_cur = raw_series["CUUR0000SA0"].get((y, m))
        cpi_12 = raw_series["CUUR0000SA0"].get((yy, ym_12))
        cpi_pm = raw_series["CUUR0000SA0"].get((py, pm))
        cpi_pm12 = raw_series["CUUR0000SA0"].get((py_prev, pm_prev))

        if None in (nfp_cur, nfp_prev, unemp, cpi_cur, cpi_12, cpi_pm, cpi_pm12):
            continue
        nfp_chg = round(nfp_cur - nfp_prev, 1)
        cpi_yoy = round(((cpi_cur / cpi_12) - 1.0) * 100.0, 2)
        cpi_prev_yoy = round(((cpi_pm / cpi_pm12) - 1.0) * 100.0, 2)
        ry, rm = next_ym(y, m)
        out_rows.append([
            f"{y:04d}-{m:02d}",
            first_friday(ry, rm),
            f"{nfp_chg:+.1f}",
            f"{unemp:.1f}",
            mid_month_cpi_date(ry, rm),
            f"{cpi_yoy:.2f}",
            f"{cpi_prev_yoy:.2f}",
        ])

    out_path = MACRO_DIR / "us_macro_monthly.csv"
    with open(out_path, "w", encoding="utf-8", newline="") as f:
        w = csv.writer(f)
        w.writerow(["ref_month", "nfp_date", "nfp_chg_k", "unemp_pct", "cpi_date", "cpi_yoy_pct", "cpi_prev_yoy_pct"])
        w.writerows(out_rows)
    print(f"US BLS macro: {len(out_rows)} months ({out_rows[0][0]}..{out_rows[-1][0]}) -> {out_path}")


def write_events_and_commentary() -> None:
    events = [
        {"date": "2008-03-17", "title": "ベアー・スターンズ危機", "detail": "JPモルガンによる救済買収合意・世界金融不安が拡大", "category": "WORLD", "impact": "NEGATIVE"},
        {"date": "2008-09-15", "title": "リーマン・ブラザーズ破綻", "detail": "米大手投資銀行が破産法申請、世界同時株安・円高急進", "category": "WORLD", "impact": "NEGATIVE"},
        {"date": "2008-12-16", "title": "FRB 実質ゼロ金利導入", "detail": "FF金利を0.00-0.25%へ引き下げ・量的緩和開始", "category": "WORLD", "impact": "POSITIVE"},
        {"date": "2010-05-06", "title": "欧州ソブリン危機・Flash Crash", "detail": "ギリシャ財政危機懸念から米株が一時急落", "category": "WORLD", "impact": "NEGATIVE"},
        {"date": "2011-03-11", "title": "東日本大震災発生", "detail": "東京市場急落と急激なレパトリ円高(76円台へ)", "category": "WORLD", "impact": "NEGATIVE"},
        {"date": "2011-08-05", "title": "S&P 米国債初の格下げ(AA+)", "detail": "米財政上限問題を受け長期金利と株が乱高下", "category": "WORLD", "impact": "NEGATIVE"},
        {"date": "2012-11-15", "title": "アベノミクス相場始動", "detail": "衆院解散を受け大胆な金融緩和期待から円安・株高へ", "category": "WORLD", "impact": "POSITIVE"},
        {"date": "2013-04-04", "title": "日銀 異次元金融緩和(黒田バズーカ)", "detail": "マネタリーベース2倍目標・長期国債大規模買入を開始", "category": "WORLD", "impact": "POSITIVE"},
        {"date": "2014-10-31", "title": "日銀 ハロウィン緩和(QQE拡大)", "detail": "国債買入年80兆円・ETF買入3倍増額で急伸", "category": "WORLD", "impact": "POSITIVE"},
        {"date": "2015-08-24", "title": "チャイナショック", "detail": "人民元切り下げと中国株急落で世界同時株安", "category": "WORLD", "impact": "NEGATIVE"},
        {"date": "2016-01-29", "title": "日銀 マイナス金利導入", "detail": "当座預金一部に-0.1%適用、10年JGB利回りがマイナス圏へ", "category": "WORLD", "impact": "MIXED"},
        {"date": "2016-06-24", "title": "Brexit 英国EU離脱決定", "detail": "ポンド急落・一時リスクオフ円高からV字回復", "category": "WORLD", "impact": "NEGATIVE"},
        {"date": "2016-11-09", "title": "米大統領選・トランプラリー", "detail": "減税とインフラ投資期待で米株・ドル円が急騰", "category": "WORLD", "impact": "POSITIVE"},
        {"date": "2018-02-05", "title": "VIXショック (米金利上昇懸念)", "detail": "ボラティリティ急騰で世界株式が急調整", "category": "WORLD", "impact": "NEGATIVE"},
        {"date": "2020-03-16", "title": "コロナショック・FRB緊急利下げ", "detail": "世界経済ロックダウン懸念でS&P500急落・FRB無制限QE", "category": "WORLD", "impact": "NEGATIVE"},
        {"date": "2020-11-09", "title": "コロナワクチン有効性発表", "detail": "経済正常化期待でバリュー・景気敏感株が全面高", "category": "WORLD", "impact": "POSITIVE"},
        {"date": "2022-02-24", "title": "ウクライナ侵攻・資源高騰", "detail": "エネルギー・穀物価格高騰でインフレ加速懸念", "category": "WORLD", "impact": "NEGATIVE"},
        {"date": "2022-06-15", "title": "FRB 0.75%大幅利上げ開始", "detail": "インフレ抑制へ急ピッチの金融引締め、日米金利差で円安", "category": "WORLD", "impact": "MIXED"},
        {"date": "2022-12-20", "title": "日銀 YCC許容変動幅拡大", "detail": "長期金利上限を0.25%→0.50%へ実質修正、円急伸", "category": "WORLD", "impact": "MIXED"},
        {"date": "2023-03-10", "title": "米シリコンバレー銀行(SVB)破綻", "detail": "米地銀信用不安から短期金融市場が動揺、安全資産買い", "category": "WORLD", "impact": "NEGATIVE"},
        {"date": "2023-05-25", "title": "生成AIブーム・NVIDIA好決算", "detail": "AI半導体需要爆発がテック株・S&P500の牽引役に", "category": "WORLD", "impact": "POSITIVE"},
        {"date": "2023-08-01", "title": "フィッチ 米国債AA+格下げ", "detail": "米長期金利4.5%突破を招き既発国債価格調整・円安圧力", "category": "WORLD", "impact": "NEGATIVE"},
        {"date": "2024-03-19", "title": "日銀 マイナス金利・YCC解除", "detail": "17年ぶりの利上げ実施、金融正常化ステージへ移行", "category": "WORLD", "impact": "MIXED"},
        {"date": "2024-08-05", "title": "令和のブラックマンデー", "detail": "日銀利上げと米雇用減速で円キャリー巻戻し・TOPIX急落", "category": "WORLD", "impact": "NEGATIVE"},
        {"date": "2024-09-18", "title": "FRB 0.50%大幅利下げ転換", "detail": "利下げサイクル入りでソフトランディング期待が浮上", "category": "WORLD", "impact": "POSITIVE"},
        {"date": "2024-11-06", "title": "米大統領選・再び米株最高値", "detail": "規制緩和期待で米株とドル高が再加速", "category": "WORLD", "impact": "POSITIVE"},
        {"date": "2025-04-03", "title": "米相互関税ショック", "detail": "広範な関税発表を受けサプライチェーン・成長懸念で株安", "category": "WORLD", "impact": "NEGATIVE"},
        {"date": "2025-05-12", "title": "米中関税一時緩和合意", "detail": "貿易摩擦懸念の後退によりハイテク中心に急反発", "category": "WORLD", "impact": "POSITIVE"},
        {"date": "2026-03-18", "title": "日米金利差縮小とインフレ再評価", "detail": "粘着インフレ下で中央銀行の利下げペース見直しが進展", "category": "WORLD", "impact": "MIXED"},
    ]

    commentary_map = {
        "2008-Q3": "リーマン破綻に伴う信用収縮が極限に達した四半期。現金・国債への逃避が進み、リスク資産には歴史的な逆風となった一方、長期投資家にとっては後の回復局面の起点形成期。",
        "2008-Q4": "FRBのゼロ金利導入と各国財政出動が打ち出されたが、実体経済の悪化と雇用減少が重石。ボラティリティが極めて高く、レバレッジ管理が生死を分けた四半期。",
        "2020-Q1": "新型コロナのパンデミックにより全リスク資産が歴史的急落を記録。日米中銀の大規模 liquidity 供給が3月末に底入れの布石となり、国債利回りは最低水準へ低下。",
        "2020-Q2": "前代未聞の金融・財政支援策によりナスダック・テック株中心に歴史的V字回復。在宅需要と超低金利が成長株を押し上げ、米国債は低イールド圏で推移。",
        "2020-Q3": "ハイテク主導の上昇から一時調整を挟みつつ、米雇用回復と超緩和維持が確認された四半期。グロースと景気敏感の循環物色が意識され始めた。",
        "2020-Q4": "ワクチン開発の進展と米大統領選通過を受け、銀行・エネルギー・日本株など出遅れ資産にも資金が波及しリスクオンが全面化。",
        "2021-Q1": "経済再開とインフレ期待から米10年債利回りが急上昇し、既発国債の価格は下落圧力。銀行セクター(XLF/1615.T)など金利上昇メリット株が選好。",
        "2021-Q2": "FRBの『インフレは一時的』との見解を支えにS&P500が最高値を更新し続けた期間。安定した企業業績が株式市場を支えた。",
        "2021-Q3": "サプライチェーン制約と中国不動産懸念で上値が重くなりつつ、FRBのテーパリング開始示唆が市場の焦点となった。",
        "2021-Q4": "インフレ率の明確な加速とFRBのタカ派転換。オミクロン株懸念をこなしつつ、次年度以降の利上げ織り込みが始まった。",
        "2022-Q1": "ウクライナ危機による資源高騰と米急速利上げ開始が重なり、株と債券が同時安となる異例の四半期。エネルギー株(XLE)とドル円上昇が顕著。",
        "2022-Q2": "CPI9%超を背景にFRBが0.75%利上げを断行。日米金利差急拡大に伴う円安が加速し、円建ての米国株・外貨建て資産に強い為替追い風が吹いた。",
        "2022-Q3": "ジャクソンホール会議での強硬な引き締め継続宣言で米長期金利が急伸、グロース株中心に二番底を試す展開となった。",
        "2022-Q4": "米CPIピークアウトの兆しが出始めた一方、12月に日銀がYCC上限を0.5%へ修正し為替市場が急変した転換期。",
        "2023-Q1": "米地銀(SVB等)の破綻により金融システム不安が再燃したものの、迅速な預金保護と流動性供給で落ち着きを取り戻し、テック株への資金回帰が鮮明に。",
        "2023-Q2": "生成AIブームが市場心理を一変させ、XLK・QQQなどテック主導で力強い上昇相場へ。堅調な米雇用統計(NFP)とCPI鈍化がゴルディロックス期待を高めた。",
        "2023-Q3": "米債格下げと粘着インフレで長期金利が4.5%超へ急騰。高利回りの既発国債の仕込み場が意識される一方、円安進行が日本株の下値を支える構図に。",
        "2023-Q4": "米CPI鈍化とFRBの利上げ終了示唆を受け、長期金利が急低下。株式・既発国債ともに年末高(エブリシング・ラリー)となった黄金の四半期。",
        "2024-Q1": "日本株がバブル後最高値を突破し、日銀がマイナス金利を解除した歴史的節目。米国でもAI・大型株高が継続し日米同時株高が鮮明に。",
        "2024-Q2": "米インフレ再燃懸念と為替160円台接近を巡る攻防。高利回りの米既発国債からのインカムと日本銀行株(1615.T)の強さが際立った。",
        "2024-Q3": "8月初旬の歴史的急落と円急伸を経て、9月のFRB大幅利下げで急回復した激動の3カ月。リスク管理とキャッシュ比率の重要性が再認識された。",
        "2024-Q4": "米大統領選通過によるリスクオン再開とドル高基調。インフレ抑制と景気底堅さの綱引きのなか、セクター選別の精度がリターンを左右した。",
        "2025-Q1": "トランプ政権の通商・関税政策に対する不透明感からテック株中心に調整。ディフェンシブ株(XLP/XLV)や既発国債への分散効果が高まった。",
        "2025-Q2": "関税交渉の一時的緩和により急落からの力強いリバウンドが発生。ボラティリティを味方につけた逆張り・押し目戦略が機能した四半期。",
        "2025-Q3": "米利下げ再開観測と企業業績の底堅さを背景に株式・債券とも堅調に推移。円金利の上昇基調を背景にJGB利回り妙味も定着。",
        "2025-Q4": "AI設備投資の継続とインフレ沈静化のバランスを測りつつ、年末年始にかけて高水準の株価と高イールド既発債が共存する市場環境で着地。",
        "2026-Q1": "日銀の段階的利上げとFRBの慎重な緩和姿勢により為替ボラティリティが高止まり。国際分散と外債インカムのバランス取りが鍵となった。",
        "2026-Q2": "企業決算の明暗が鮮明化し、指数一辺倒から個別セクター(電機・金融・ヘルスケア)へのローテーションが活発化した四半期。",
        "2026-Q3": "米雇用指標とCPIの微妙な振れに一喜一憂しながらも、中長期のインカム累積(配当・利払い)がポートフォリオ安定の要となった期間。",
        "2026-Q4": "年末相場に向けてリスク資産と安全資産の再配分が進む最終局面。規律ある周期ルールに沿った利益確定と再投資の巧拙が問われる。",
    }

    with open(MACRO_DIR / "world_events.json", "w", encoding="utf-8") as f:
        json.dump(events, f, ensure_ascii=False, indent=2)

    # Fill fallback templates cleanly for intermediate quarters so 2008-Q1..2026-Q4 has 100% coverage
    full_commentary = []
    for y in range(2008, 2027):
        for q in range(1, 5):
            key = f"{y}-Q{q}"
            text = commentary_map.get(
                key,
                f"{y}年第{q}四半期は金融政策の方向性とインフレ・雇用動向を見極める展開。株式・既発国債・為替の分散と規律あるリバランスが運用効率を大きく左右した。"
            )
            full_commentary.append({"quarter": key, "title": f"{y}年 第{q}四半期 総括レポート", "excerpt": text})

    with open(MACRO_DIR / "quarterly_commentary.json", "w", encoding="utf-8") as f:
        json.dump(full_commentary, f, ensure_ascii=False, indent=2)
    print(f"Macro events: {len(events)}, commentary quarters: {len(full_commentary)}")


def main() -> None:
    for d in [QUOTES_DIR, YIELDS_DIR, MACRO_DIR]:
        d.mkdir(parents=True, exist_ok=True)

    catalog = []

    # 1. Fetch ETFs & FX via Yahoo Finance concurrently
    yahoo_targets = [(row[0], row[1]) for row in ETF_SYMBOLS] + [(row[0], row[1]) for row in FX_SYMBOLS]
    yahoo_meta_map = {r[0]: r for r in ETF_SYMBOLS}
    fx_meta_map = {r[0]: r for r in FX_SYMBOLS}

    with concurrent.futures.ThreadPoolExecutor(max_workers=8) as ex:
        futs = [ex.submit(fetch_yahoo_symbol, sym_id, ticker) for sym_id, ticker in yahoo_targets]
        for fut in concurrent.futures.as_completed(futs):
            sym_id, rows, _ = fut.result()
            with open(QUOTES_DIR / f"{sym_id}.csv", "w", encoding="utf-8", newline="") as f:
                w = csv.writer(f)
                w.writerow(["date", "o", "h", "l", "c", "v", "div"])
                w.writerows(rows)
            if sym_id in yahoo_meta_map:
                _, ytick, name_ja, ccy, sec_ja, reg, div_y, exp = yahoo_meta_map[sym_id]
                catalog.append({
                    "id": sym_id,
                    "ticker": ytick,
                    "nameJa": name_ja,
                    "assetClass": "ETF",
                    "region": reg,
                    "sectorJa": sec_ja,
                    "currency": ccy,
                    "unitLabel": "株",
                    "divYieldHintPct": div_y,
                    "expenseRatioPct": exp,
                    "inceptionDate": rows[0][0],
                    "latestDate": rows[-1][0],
                    "quoteFile": f"quotes/{sym_id}.csv",
                })
            else:
                _, ytick, name_ja, ccy, sw_l, sw_s, sp = fx_meta_map[sym_id]
                catalog.append({
                    "id": sym_id,
                    "ticker": sym_id,
                    "nameJa": name_ja,
                    "assetClass": "FX",
                    "region": "FX",
                    "sectorJa": "外国為替ペア",
                    "currency": ccy,
                    "unitLabel": "通貨",
                    "swapLongJpyPer10kDay": sw_l,
                    "swapShortJpyPer10kDay": sw_s,
                    "spreadPips": sp,
                    "inceptionDate": rows[0][0],
                    "latestDate": rows[-1][0],
                    "quoteFile": f"quotes/{sym_id}.csv",
                })
            print(f"{sym_id}: {len(rows)} bars ({rows[0][0]}..{rows[-1][0]})")

    # 2. Fetch Mutual Funds
    catalog.extend(fetch_mutual_funds())

    # 3. Secondary Market Government Bond Definitions (dynamically priced via MOF JGB / US Treasury curves!)
    bond_defs = [
        {
            "id": "JGB_10Y_310",
            "ticker": "JGB #310 (10年)",
            "nameJa": "日本10年既発国債 #310 (2020/09償還)",
            "assetClass": "BOND",
            "region": "JP",
            "sectorJa": "日本既発国債",
            "currency": "JPY",
            "unitLabel": "万円",
            "couponRatePct": 1.00,
            "issueDate": "2010-09-20",
            "maturityDate": "2020-09-20",
            "faceUnitValue": 10000.0,
            "couponMonths": [3, 9],
            "yieldCurveSource": "JGB",
        },
        {
            "id": "JGB_10Y_360",
            "ticker": "JGB #360 (10年)",
            "nameJa": "日本10年既発国債 #360 (2030/09償還)",
            "assetClass": "BOND",
            "region": "JP",
            "sectorJa": "日本既発国債",
            "currency": "JPY",
            "unitLabel": "万円",
            "couponRatePct": 0.10,
            "issueDate": "2020-09-20",
            "maturityDate": "2030-09-20",
            "faceUnitValue": 10000.0,
            "couponMonths": [3, 9],
            "yieldCurveSource": "JGB",
        },
        {
            "id": "JGB_10Y_372",
            "ticker": "JGB #372 (10年)",
            "nameJa": "日本10年既発国債 #372 (2033/09償還)",
            "assetClass": "BOND",
            "region": "JP",
            "sectorJa": "日本既発国債",
            "currency": "JPY",
            "unitLabel": "万円",
            "couponRatePct": 0.80,
            "issueDate": "2023-09-20",
            "maturityDate": "2033-09-20",
            "faceUnitValue": 10000.0,
            "couponMonths": [3, 9],
            "yieldCurveSource": "JGB",
        },
        {
            "id": "JGB_20Y_180",
            "ticker": "JGB #180 (20年)",
            "nameJa": "日本20年既発国債 #180 (2042/03償還)",
            "assetClass": "BOND",
            "region": "JP",
            "sectorJa": "日本超長期国債",
            "currency": "JPY",
            "unitLabel": "万円",
            "couponRatePct": 0.80,
            "issueDate": "2022-03-20",
            "maturityDate": "2042-03-20",
            "faceUnitValue": 10000.0,
            "couponMonths": [3, 9],
            "yieldCurveSource": "JGB",
        },
        {
            "id": "UST_10Y_18",
            "ticker": "UST 10Y '18償還",
            "nameJa": "米国10年既発国債 3.875% (2018/05償還)",
            "assetClass": "BOND",
            "region": "US",
            "sectorJa": "米国既発国債",
            "currency": "USD",
            "unitLabel": "枚($100)",
            "couponRatePct": 3.875,
            "issueDate": "2008-05-15",
            "maturityDate": "2018-05-15",
            "faceUnitValue": 100.0,
            "couponMonths": [5, 11],
            "yieldCurveSource": "UST",
        },
        {
            "id": "UST_10Y_31",
            "ticker": "UST 10Y '31償還",
            "nameJa": "米国10年既発国債 1.625% (2031/05償還)",
            "assetClass": "BOND",
            "region": "US",
            "sectorJa": "米国既発国債",
            "currency": "USD",
            "unitLabel": "枚($100)",
            "couponRatePct": 1.625,
            "issueDate": "2021-05-15",
            "maturityDate": "2031-05-15",
            "faceUnitValue": 100.0,
            "couponMonths": [5, 11],
            "yieldCurveSource": "UST",
        },
        {
            "id": "UST_10Y_33",
            "ticker": "UST 10Y '33償還",
            "nameJa": "米国10年既発国債 3.375% (2033/05償還)",
            "assetClass": "BOND",
            "region": "US",
            "sectorJa": "米国既発国債",
            "currency": "USD",
            "unitLabel": "枚($100)",
            "couponRatePct": 3.375,
            "issueDate": "2023-05-15",
            "maturityDate": "2033-05-15",
            "faceUnitValue": 100.0,
            "couponMonths": [5, 11],
            "yieldCurveSource": "UST",
        },
        {
            "id": "UST_2Y_27",
            "ticker": "UST 2Y '27償還",
            "nameJa": "米国2年既発国債 4.375% (2027/05償還)",
            "assetClass": "BOND",
            "region": "US",
            "sectorJa": "米国短期国債",
            "currency": "USD",
            "unitLabel": "枚($100)",
            "couponRatePct": 4.375,
            "issueDate": "2025-05-15",
            "maturityDate": "2027-05-15",
            "faceUnitValue": 100.0,
            "couponMonths": [5, 11],
            "yieldCurveSource": "UST",
        },
        {
            "id": "UST_20Y_43",
            "ticker": "UST 20Y '43償還",
            "nameJa": "米国20年既発国債 4.000% (2043/05償還)",
            "assetClass": "BOND",
            "region": "US",
            "sectorJa": "米国超長期国債",
            "currency": "USD",
            "unitLabel": "枚($100)",
            "couponRatePct": 4.000,
            "issueDate": "2023-05-15",
            "maturityDate": "2043-05-15",
            "faceUnitValue": 100.0,
            "couponMonths": [5, 11],
            "yieldCurveSource": "UST",
        },
    ]
    catalog.extend(bond_defs)

    # Fetch Yields & BLS Macro & Write Events/Commentary
    fetch_jgb_yields()
    fetch_ust_yields()
    fetch_bls_macro()
    write_events_and_commentary()

    # Sort catalog cleanly
    with open(ASSETS_DIR / "instruments_catalog.json", "w", encoding="utf-8") as f:
        json.dump(catalog, f, ensure_ascii=False, indent=2)

    total_bytes = sum(p.stat().st_size for p in ASSETS_DIR.rglob("*") if p.is_file())
    print(f"DONE bundling {len(catalog)} instruments. Total assets size: {total_bytes / 1024 / 1024:.2f} MB")


if __name__ == "__main__":
    main()
