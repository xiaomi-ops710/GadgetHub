<div align="center">

<img src="app/src/main/res/mipmap-xxxhdpi/ic_launcher_round.png" alt="ガジェットハブ アイコン" width="96" />

<h1>ガジェットハブ</h1>

<p><strong>スマホ・タブレット・イヤホン・スマートウォッチ・PC のスペックやメモ、<br />最大3台の比較、持ち物履歴、統計、RSSニュースまでまとめて管理できる Android アプリ</strong></p>

<p>
  <a href="https://github.com/xiaomi-ops710/GadgetHub/releases/latest"><img src="https://img.shields.io/github/v/release/xiaomi-ops710/GadgetHub?style=for-the-badge&label=RELEASE&color=d3e3fd&labelColor=1d2a3a" alt="Latest Release" /></a>
  <img src="https://img.shields.io/badge/Android-7.0%2B%20(API%2024)-a8c7fa?style=for-the-badge&logo=android&logoColor=d3e3fd&labelColor=1d2a3a" alt="Android 7.0+" />
  <img src="https://img.shields.io/badge/Material%203-Expressive-c4d9f7?style=for-the-badge&logo=materialdesign&logoColor=d3e3fd&labelColor=1d2a3a" alt="Material 3 Expressive" />
  <img src="https://img.shields.io/badge/Jetpack%20Compose-Kotlin-304157?style=for-the-badge&logo=jetpackcompose&logoColor=d3e3fd&labelColor=1d2a3a" alt="Jetpack Compose" />
</p>

<p>
  <a href="#screenshots">スクリーンショット</a> ・
  <a href="#features">主な機能</a> ・
  <a href="#categories">対応カテゴリ</a> ・
  <a href="#install">インストール・はじめ方</a> ・
  <a href="#privacy">データとプライバシー</a>
</p>

</div>

---

<a id="screenshots"></a>
## スクリーンショット

<div align="center">

<table>
  <tr>
    <td align="center" valign="top" width="50%">
      <img src="docs/screenshots/125-portrait.png" width="250" alt="ホーム画面" />
      <br />
      <strong>ホーム</strong>
      <br />
      <sub>返却カウントダウン・円形アクション<br />マイデバイス・ニュース</sub>
    </td>
    <td align="center" valign="top" width="50%">
      <img src="docs/screenshots/127-portrait.png" width="250" alt="一覧画面" />
      <br />
      <strong>一覧</strong>
      <br />
      <sub>検索・ステータス／5カテゴリ絞り込み<br />モーフィング FAB</sub>
    </td>
  </tr>
  <tr>
    <td align="center" valign="top" width="50%">
      <img src="docs/screenshots/128-portrait.png" width="250" alt="比較画面" />
      <br />
      <strong>比較</strong>
      <br />
      <sub>最大3台の横並び比較・差分ハイライト<br />SNS画像書き出し</sub>
    </td>
    <td align="center" valign="top" width="50%">
      <img src="docs/screenshots/129-portrait.png" width="250" alt="AIに質問" />
      <br />
      <strong>AIに質問（任意）</strong>
      <br />
      <sub>手持ち端末を参照した買い替え相談<br />思考プロセスの折りたたみ表示</sub>
    </td>
  </tr>
</table>

</div>

---

<a id="features"></a>
## 主な機能

<table>
  <tr>
    <td width="50%" valign="top">
      <h3>管理・比較・履歴・統計</h3>
      <ul>
        <li><strong>ホーム</strong>：返却予定日カウントダウン（未設定時は目標日を設定可・表示トグル対応）、クイックアクション（AIに質問※ / 持ち物履歴 / ニュース / 統計）、マイデバイス横スクロール、カテゴリ別最新ニュース</li>
        <li><strong>一覧・詳細管理</strong>：「持ってる」「ほしい」「持ってた」「すべて」の分類、検索、特徴タグ絞り込み、実質コスト計算（購入額・売却/下取り額・使用月数からの月額目安）</li>
        <li><strong>最大3台の比較</strong>：登録済み端末や手入力／AI取得からの比較、差分ハイライト、重視度調整による総合スコア算出、結果のテキストコピー（異カテゴリ混在時は共通項目で安全比較）</li>
        <li><strong>持ち物履歴（年表）＆統計</strong>：累計台数・平均使用期間の集計、時系列タイムライン、一括取り込み・手動追加・編集、メーカー別／モバイル SoC・PC CPU 別／年別支出ダッシュボード</li>
      </ul>
    </td>
    <td width="50%" valign="top">
      <h3>見た目・カスタマイズ・書き出し</h3>
      <ul>
        <li><strong>4つのデバイス詳細スタイル</strong>（全体設定・端末ごとの個別設定に対応）
          <ul>
            <li>標準（Material 3 Expressive）</li>
            <li>Nothing OS 風（ドットマトリクス＆モノクログリッド）</li>
            <li>ColorOS 風（流体カード＆カスタム背景画像対応）</li>
            <li>HyperOS 風（グラデーション＆ガラス質感リスト）</li>
          </ul>
        </li>
        <li><strong>端末画像・イラストプリセット</strong>：写真アップロード＋白背景の自動切り抜き（閉じた隙間・タップ透過対応）に加え、全5カテゴリ対応のカスタムイラストを作成可能</li>
        <li><strong>SNSシェア用画像書き出し</strong>：端末カード・比較表を高解像度 PNG で共有／保存（金額・メモの含有切替付き）</li>
      </ul>
    </td>
  </tr>
  <tr>
    <td width="50%" valign="top">
      <h3>AI連携（任意・初期状態はOFF）</h3>
      <ul>
        <li><strong>自動入力・補完</strong>：機種名・型番からカテゴリとスペックを自動整理（構成違いが多い PC では候補選択にも対応）、不足項目の補完</li>
        <li><strong>チャット「AIに質問」</strong>：画像添付・音声入力・Google Search 連携・思考プロセス折りたたみ表示・手持ち端末を参照した買い替え相談</li>
      </ul>
    </td>
    <td width="50%" valign="top">
      <h3>ニュース・ウィジェット・更新</h3>
      <ul>
        <li><strong>ガジェットニュース（RSS）</strong>：RSS 1.0 / 2.0 / Atom 対応（初期登録：ケータイ Watch / ITmedia Mobile、自由に追加・削除可）、検索、カテゴリ／ソース絞り込み、ブックマーク、NGワード除外、アプリ内リーダー＆WebView表示</li>
        <li><strong>ウィジェット（3種）＆App Shortcuts</strong>：返却カウントダウン／選んだ機種のミニスペックカード／所持スマホ一覧、アイコン長押しショートカット（ニュース・比較・追加・AI※）</li>
        <li><strong>バックアップ＆アプリ内更新</strong>：画像込みの ZIP / 軽量 JSON バックアップ＆復元（追加マージ・上書き）、GitHub Releases からの自動ダウンロード更新</li>
      </ul>
    </td>
  </tr>
</table>

> ※ AI関連のボタン・「AIに質問」・App Shortcuts の「AI」は、設定画面で「AI機能を使う」をONにした場合のみ表示されます。

---

<a id="categories"></a>
## 対応カテゴリ

| カテゴリ | 主な管理スペック | カスタムイラスト |
| :--- | :--- | :--- |
| **スマホ・<br />タブレット** | SoC・RAM/ROM・ディスプレイ・カメラ・バッテリー・充電・FeliCa・SIM/eSIM・重量 | 縦/横・カメラ形状（パンチホール/しずく型/Dynamic Island）・フレーム・縁の色 |
| **イヤホン** | サブタイプ・ドライバー・Bluetooth・対応コーデック・ANC/外音・再生時間・急速/Qi充電・防水・重量 | TWSスティック/ビーン・ヘッドホン・オープンイヤー・有線IEM・カラー・質感 |
| **スマートウォッチ** | 形状/素材・画面/輝度/AOD・OS・GPS・FeliCa・センサー・Bluetooth通話・電池持ち・防水 | ラウンド/スクエア/縦長/クッション・ベゼル・クラウン・バンド素材・文字盤・色 |
| **パソコン** | 型番/SKU・CPU/NPU/GPU・メモリ/増設・ストレージ・画面・Wi-Fi/LAN・USB4/OCuLink・OS・電源・冷却 | ノートPC・デスクトップ（ガラス/メッシュ/一体型）・ミニPC（縦置き/eGPUドック） |

---

<a id="install"></a>
## インストール・はじめ方

<div align="center">

<a href="https://github.com/xiaomi-ops710/GadgetHub/releases/latest"><img src="https://img.shields.io/badge/Releases%20から最新%20APK%20をダウンロード-d3e3fd?style=for-the-badge&logo=github&logoColor=d3e3fd&labelColor=1d2a3a" alt="Download APK" /></a>

</div>

- **対応OS**：Android 7.0（API 24）以降
- [Releases](https://github.com/xiaomi-ops710/GadgetHub/releases/latest) から最新の APK（`GadgetHub-v*.apk`）をダウンロードしてインストールしてください。
- 2回目以降は、設定の **「アップデートを確認」** からそのまま上書き更新できます。
- 初回のアプリ内更新時には、Android の設定で **「この提供元のアプリを許可」** をオンにする必要があります。

<details>
<summary><strong>AI機能を使う場合（任意・手順を開く）</strong></summary>

<br />

API キーは同梱していません。使いたい場合はアプリ起動後に以下の手順で設定してください。

1. 右上の歯車アイコンから **設定** を開きます。
2. **AI連携 → AI機能を使う** を ON にします。
3. **APIキー** をタップし、ご自身の Gemini API キーを入力して保存します。
4. 必要に応じてモデル選択や Google Search 連携の ON/OFF、接続テストができます。

</details>

---

<a id="privacy"></a>
## データとプライバシー

<details>
<summary><strong>ローカル保存・バックアップ・通信範囲の詳細を開く</strong></summary>

<br />

- **端末内保存**：登録した端末情報・メモ・履歴・設定・AIチャット履歴はすべて端末内に保存され、開発者サーバーへは送信されません。
- **APIキーの保護**：入力した Gemini API キーは端末内に暗号化保存され、クラウドバックアップや端末間移行の対象外です。
- **バックアップの範囲**：
  - **まるごとバックアップ（ZIP）**：端末データ・履歴・比較状態・設定に加え、登録画像・カスタム背景・AIチャット添付画像までまとめて保存／復元できます（追加マージまたは上書き復元）。
  - **軽量バックアップ（JSON）**：テキストデータのみを手軽に書き出しできます（端末画像ファイルは含まれません）。
  - **Gemini API キーは ZIP / JSON どちらのバックアップにも一切含まれません。**
- **外部通信**：RSS・記事・サムネイル取得、アプリの更新確認（GitHub Releases）、および AI 機能を有効化して実行した場合の Gemini API 通信時のみ通信を行います。
- **アプリ内 WebView 表示**：ニュースの Web ページ表示は `http` / `https` のみに制限し、ファイルアクセス無効・SSL エラー遮断を行います。

</details>

---

## 不具合報告・要望

不具合や機能のリクエストがあれば、[Issues](https://github.com/xiaomi-ops710/GadgetHub/issues) からお気軽にお知らせください。

---

## 免責事項・ライセンス表記

- デバイス詳細画面の **Nothing OS / ColorOS / HyperOS スタイル**は、UI 表現に着想を得た**非公式のデザインオマージュ**であり、Nothing Technology Limited・OPPO・Xiaomi Corporation および関連各社とは一切関係ありません。各社の公式ブランドロゴ画像やプロプライエタリなアセットは同梱していません。
- アプリ内 UI アイコンの一部には、Google が提供する **Material Symbols Rounded**（Apache License 2.0）のベクターパスを使用しています。
