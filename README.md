# ガジェットハブ

所持しているスマートフォン・タブレット・周辺機器のスペックや運用メモをローカルで整理し、最大3台の比較・持ち物履歴の年表管理・RSSニュース収集まで完結できる Android アプリです。

---

## 主な機能

- **ホーム**
  - 返却予定日のカウントダウンカード（未設定時はタップして目標日を設定可能）
  - クイックアクション（AIに質問※ / 持ち物履歴 / ニュース / 比較）
  - 所持端末の横スクロール一覧とカテゴリ別最新ニュース
- **端末一覧・詳細管理**
  - 「持ってる」「ほしい」「持ってた」「すべて」の分類、検索、特徴タグ絞り込み
  - 端末画像の登録と白背景の自動切り抜き
  - 実質コスト計算（購入額・売却/下取り額・使用月数からの月額目安）
  - **4種類のデバイス詳細UIスタイル**（アプリ全体設定・端末ごとの個別上書きに対応）
    - `STANDARD`（標準 / Material 3 Expressive）
    - `NOTHING_OS`（ドットマトリクス＆モノクログリッド風）
    - `COLOR_OS_17`（流体カード＆カスタムヒーロー背景画像対応）
    - `HYPER_OS`（深みのあるグラデーション＆ガラス質感リスト風）
- **最大3台の端末比較**
  - 登録済み端末や機種名手入力／AI取得からの最大3台比較
  - 差分ハイライト表示、8軸の重視度カスタマイズによる総合スコア算出、比較結果のテキストコピー
- **持ち物履歴（年表）**
  - 累計台数・平均使用期間の集計と時系列タイムライン表示
  - 登録済み端末からの一括取り込み・手動追加・編集
- **ガジェットニュース（RSS）＆記事リーダー**
  - RSS 1.0 / 2.0 / Atom フィード対応（初期設定は `ケータイ Watch` / `ITmedia Mobile`、設定画面で自由に編集可能）
  - 検索、カテゴリ／ソース絞り込み、ブックマーク保存、NGワード除外、アプリ内記事リーダー
- **AI連携（任意・初期状態はOFF）**
  - 端末スペックのAI自動入力・不足項目補完
  - マルチモーダル対応チャット「AIに質問」（画像添付・音声入力・Google Search Grounding・思考プロセス折りたたみ表示）
- **ローカルバックアップ＆復元**
  - 端末データ・履歴・比較状態・設定を JSON 形式で書き出し、追加マージまたは上書き復元
- **アプリの更新（GitHub Releases 直接配布）**
  - 設定画面から GitHub Releases（`xiaomi-ops710/GadgetHub`）の最新バージョンを確認し、新バージョン検出時は APK を自動ダウンロードしてシステムインストーラーから更新できます

> ※ AI関連のボタンや「AIに質問」は、設定画面で「AI機能を使う」をONにした場合のみ表示されます。

---

## ビルド方法・使い方

### 必要環境
- Android Studio（Ladybug / Meerkat 以降推奨）
- JDK 17
- Android SDK（`compileSdk = 37`, `minSdk = 24`, `targetSdk = 37`）

### ビルド手順
1. リポジトリをクローンし、Android Studio でプロジェクトを開きます。
2. Gradle Sync 完了後、エミュレータまたは実機を選択して **Run** するか、ターミナルで以下を実行します。
   ```bash
   ./gradlew assembleDebug
   ```
3. ユニットテストの実行：
   ```bash
   ./gradlew :app:testDebugUnitTest
   ```

### AI機能のセットアップ（任意）
本アプリには API キーを同梱していません。AI機能（スペック自動入力・AIに質問）を利用する場合は、アプリ起動後に以下の手順で設定してください。

1. アプリ右上の歯車アイコンから **設定** を開きます。
2. **AI連携 → AI機能を使う** を ON にします。
3. **APIキー** をタップし、ご自身の Gemini API キーを入力して保存します。
4. 必要に応じてモデル ID の選択や Google Search Grounding の ON/OFF、接続テストを行えます。

---

## 技術スタック

- **言語**: Kotlin
- **UI**: Jetpack Compose / Material Design 3（Material 3 Expressive 含む）
- **アーキテクチャ**: MVVM（`ViewModel` + `StateFlow` / `collectAsStateWithLifecycle`）
- **ローカルDB**: Room（端末・持ち物履歴・ニュースキャッシュ・AIチャット履歴）
- **設定永続化**: Jetpack DataStore Preferences
- **非同期処理**: Kotlin Coroutines & Flow
- **暗号化**: Android Keystore（AES-GCM による API キー暗号化保存）
- **ネットワーク・画像処理**: `HttpURLConnection`（Gemini REST API / RSS・OGP 取得）、Android `BitmapFactory` ＋ メモリ／ディスクキャッシュ、白背景切り抜き処理
- **テスト**: JUnit 4 / Robolectric / Coroutines Test

---

## データとプライバシー

- **ローカルファースト**: 登録した端末情報・メモ・履歴・設定・AIチャット履歴はすべて端末内の Room / DataStore に保存され、開発者サーバーへ送信されません。
- **APIキーの保護**: 入力された Gemini API キーは Android Keystore を用いて端末内に暗号化保存され、Android のクラウドバックアップおよび端末間データ移行（`backup_rules.xml` / `data_extraction_rules.xml`）の対象から除外されています。
- **JSONバックアップの範囲**: 設定画面から書き出す JSON バックアップには、**Gemini API キーおよび端末画像ファイルは含まれません**。
- **外部通信**: 通信が発生するのは、RSS フィード・記事・サムネイル画像の取得時、およびユーザーが AI 機能を有効化して実行した場合の Gemini API 通信時のみです。

---

## 免責事項・ライセンス表記

- デバイス詳細画面に含まれる **Nothing OS / ColorOS / HyperOS スタイル**は、UI 表現のインスピレーションに基づいた**非公式のデザインオマージュ**であり、Nothing Technology Limited・OPPO・Xiaomi Corporation および関連各社とは一切関係ありません。また、各社の公式ブランドロゴ画像やプロプライエタリなアセットは同梱していません。
- アプリ内 UI アイコンの一部には、Google が提供する **Material Symbols Rounded**（Apache License 2.0）のベクターパスを使用しています。
