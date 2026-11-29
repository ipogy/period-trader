# 時限トレード (Period Trader)

決められた売買周期（2週間 / 1カ月 / 3カ月）まで次の取引ができない「ロック制約」と「巻き戻し不可の鉄人セーブ」のもと、実在マーケットデータ（2007/01〜2026/11）で戦うマルチアセット・トレードシミュレーション Android アプリです。

## 主な特徴

- **4 戦場（マルチアセット）**:
  - **株式 ETF**（日米インデックス・セクター ETF、日足ローソク・SMA25・出来高、配当・信用 3.3x/空売り対応）
  - **既発国債**（日米イールドカーブに基づくセカンダリー評価・経過利子・半年利払・満期償還）
  - **投資信託**（公募インデックス／バランスファンドの基準価額折れ線推移・分配金）
  - **為替 FX**（クロス円・ドルストレート、スプレッド・日次スワップ・最大 25x・維持率 100% ロスカット・ドテン）
- **2 つの時間進行モード**:
  - **歴史リプレイ**: リーマンショック / コロナ〜AI 相場 / 自由カレンダー指定で検証・実戦
  - **リアルタイム実戦**: 現在相場での約定後に設定周期ぶん実時間で待機し、解禁予定日時にアラーム通知＋毎日 20:00 リマインダー通知
- **分析・レポート・フィードバック**:
  - 一括／定額積立ベンチマーク比較、最大 DD・税（20.315%）・手数料・インカム内訳、構成ヒートマップ（ツリーマップ）
  - 全戦績・保有/取引履歴の PDF レポート生成（通知タップで即ビューア起動）
  - `SoundPool` + PCM 合成音とバイブレーションによるリアルタイム演出
  - 日本式（赤↑/緑↓）と国際式（緑↑/赤↓）のカラー切替

## 技術スタック

- Kotlin `2.3.20` / Jetpack Compose Material 3 / Navigation 3 (`1.0.1`)
- Android Gradle Plugin `9.0.1` / `compileSdk = 36` / `targetSdk = 36` / `minSdk = 26`
- `kotlinx-serialization-json` / Robolectric / JUnit 4 / ktlint / Detekt

## ビルド・テスト

```powershell
# フォーマット・静的解析・単体テスト（Robolectric 含む）・Debug APK ビルド
.\gradlew.bat ktlintFormat
.\gradlew.bat ktlintCheck detekt lintDevDebug testDevDebugUnitTest assembleDevDebug
```

## リポジトリ構成

- `app/` — Android アプリ本体ソース・テスト・実在市場データアセット（`app/src/main/assets/market_data/`）
- `config/detekt/` — Detekt 静的解析ルール設定
- `design/` — UI モックアップ定義スクリプト（OpenPencil）およびデザインプレビュー画像
- `tools/` — マーケットデータ収集・整形スクリプト（`fetch_market_data.py`）
- `.github/workflows/android-ci.yml` — CI ワークフロー（ktlint / Detekt / Lint / Unit Test / Build）
