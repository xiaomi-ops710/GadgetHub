package com.amiami.gadgethub.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.amiami.gadgethub.BuildConfig
import com.amiami.gadgethub.R
import com.amiami.gadgethub.data.AppUpdateService
import com.amiami.gadgethub.data.AppVersionComparator
import com.amiami.gadgethub.data.UpdateChannel
import com.amiami.gadgethub.ui.components.ExpressiveSectionLabel
import com.amiami.gadgethub.ui.components.ExpressiveSettingsRow
import com.amiami.gadgethub.ui.components.ExpressiveTopBarIconButton
import com.amiami.gadgethub.ui.components.rememberPredictiveBackModifier
import com.amiami.gadgethub.ui.components.expressiveScallopShape
import com.amiami.gadgethub.ui.components.segmentedItemShape
import com.amiami.gadgethub.ui.haptics.rememberAppHaptics
import com.amiami.gadgethub.ui.icons.AppIcons

private const val GITHUB_REPO_URL = "https://github.com/${AppUpdateService.UPDATE_REPO}"
private const val GITHUB_RELEASES_URL = "$GITHUB_REPO_URL/releases"
private const val GITHUB_ISSUES_URL = "$GITHUB_REPO_URL/issues"

private data class OpenSourceLibraryNotice(
    val name: String,
    val license: String,
    val detail: String,
)

private val OpenSourceNotices = listOf(
    OpenSourceLibraryNotice(
        name = "Material Symbols Rounded",
        license = "Apache License 2.0",
        detail = "Google Fonts 公式アイコンセット",
    ),
    OpenSourceLibraryNotice(
        name = "Jetpack Compose & Material Design 3",
        license = "Apache License 2.0",
        detail = "UIフレームワーク・Material 3 Expressive コンポーネント",
    ),
    OpenSourceLibraryNotice(
        name = "Jetpack Glance",
        license = "Apache License 2.0",
        detail = "Material 3 Expressive ホーム画面ウィジェット描画",
    ),
    OpenSourceLibraryNotice(
        name = "AndroidX Room / DataStore / WorkManager",
        license = "Apache License 2.0",
        detail = "端末内データベース・設定永続化・バックグラウンド定期通知",
    ),
    OpenSourceLibraryNotice(
        name = "AndroidX AppFunctions",
        license = "Apache License 2.0",
        detail = "Android 16以降のオンデバイス連携インターフェース",
    ),
    OpenSourceLibraryNotice(
        name = "Kotlin & Kotlinx Coroutines",
        license = "Apache License 2.0",
        detail = "言語ランタイム・非同期処理",
    ),
    OpenSourceLibraryNotice(
        name = "AndroidX Core / Lifecycle / Activity",
        license = "Apache License 2.0",
        detail = "Android 基盤ライブラリ・FileProvider",
    ),
    OpenSourceLibraryNotice(
        name = "JUnit 4 & Robolectric",
        license = "EPL 1.0 / MIT License",
        detail = "ローカルユニットテスト実行基盤",
    ),
)

data class ChangelogReleaseEntry(
    val versionTag: String,
    val title: String,
    val highlights: List<String>,
    val isPrerelease: Boolean = AppVersionComparator.isPrereleaseVersion(versionTag),
    val isLatest: Boolean = false,
)

object AboutChangelogCatalog {
    val allEntries: List<ChangelogReleaseEntry> = listOf(
        ChangelogReleaseEntry(
            versionTag = "v2.2",
            title = "正式版リリース：AIチャット＆設定画面刷新・共有URL解析・通知＆Bluetooth連携・予測型戻る＆ウィジェットプレビュー対応",
            isPrerelease = false,
            highlights = listOf(
                "予測型戻るジェスチャー（Android 14+）の描画をグラフィックスレイヤー専任＋オフスクリーン合成へ刷新し、スワイプ中の文字震えやモーダルシートとの二重アニメーションを根本解消",
                "ホーム画面ウィジェット全3種（返却カウントダウン・ミニスペックカード・所持スマホ一覧）にライト／ダーク対応のプレビュー表示と自然な説明文を追加（Android 12+ previewLayout＆Android 7.0〜11 フォールバック両対応）",
                "AIチャットをモデル・思考レベル（自動／軽量／標準／熟考）・Web検索のワンタップ切替、検索＆ピン留め対応の履歴ドロワー、スタータープロンプト付きのモダンUIへ刷新",
                "設定画面をAndroid 16 / Pixel風の検索・カテゴリ別サブページ構成へ整理し、M3Eヒーローイラスト・通知一括マスタースイッチ・フルスクリーンアプリ更新画面を新設",
                "ブラウザ等からの共有シート（ACTION_SEND）受信に対応し、日本語文字コード自動判別・構造化スペック抽出と全5カテゴリAI解析、検索上限時の1回自動フォールバックを実装",
                "更新チャンネル2択UI（正式版 / ベータ版）・3種のローカル通知（アプリ更新／返却リマインダー／Bluetooth接続＆低バッテリー）・更新DL＆ZIPバックアップの進捗通知・クイック設定タイル3種を追加",
                "イヤホン・スマートウォッチのBluetooth機器紐づけ＆接続ログ・電池残量キャッシュ、AndroidX AppFunctions 1.0.0 連携、Compose Material 3 1.5.0 コンポーネント採用、使用月数ピッカー修正＆個人情報伏せ字付きクラッシュレポートを追加",
            ),
        ),
        ChangelogReleaseEntry(
            versionTag = "v2.2-beta4",
            title = "クラッシュレポート・URLスペック解析強化・AIチャット＆設定刷新・フルスクリーン更新画面",
            isPrerelease = true,
            highlights = listOf(
                "端末編集画面の「使用月数」ホイールを開いた際のクラッシュとラベル見切れを根本修正し、スナップスクロール＋±ボタン対応ピッカーへ刷新",
                "予期せぬ終了時にAPIキーや個人情報を自動伏せ字化したクラッシュレポートを保存し、次回起動時にコピー・GitHub Issue投稿ができるダイアログを追加",
                "共有URLのHTML取得を日本語文字コード自動判別（UTF-8 / Shift_JIS / EUC-JP）と構造化スペック抽出（JSON-LD・table・dl・li）に対応させ、5カテゴリすべてのAIマッピング精度を向上",
                "Bluetooth連携UIのアイコン重複を4スタイルすべてで解消し、接続状態・機器タイプ表示付きの4ブロック構成ピッカーへ刷新",
                "AIチャットをモデル／思考レベル（自動・軽量・標準・熟考）／Web検索のワンタップ切替、検索＆ピン留め対応履歴ドロワー、スタータープロンプト付きのモダンUIへ刷新",
                "設定画面をAndroid 16 / Pixel風の検索・カテゴリ別サブページ構成へ整理し、M3Eヒーローイラスト・通知一括マスタースイッチ・フルスクリーン更新画面を新設",
            ),
        ),
        ChangelogReleaseEntry(
            versionTag = "v2.2-beta3",
            title = "共有取り込み専用UI・検索上限フォールバック・編集復帰修正・M3 1.5.0＆AppFunctions対応",
            isPrerelease = true,
            highlights = listOf(
                "共有シート受信時の「共有ページの情報を確認しています…」が終わらない不具合を修正し、タイムアウト制御・スキップボタン・専用プレビュー付きの取り込みUIを新設",
                "AI機能のGoogle検索グラウンディングで上限（HTTP 429 / RESOURCE_EXHAUSTED）や非対応エラーが出た際に検索なしで1回だけ自動フォールバックし、エラー案内と「検索なしで再試行」を追加",
                "編集画面で破棄確認ダイアログから「編集を続ける」を選んだ際に編集画面が消えてしまう不具合を根本修正",
                "更新履歴を現在の更新チャンネル（正式版 / ベータ版）に合わせて自動フィルタリング表示（ベータ項目にはBetaバッジを表示）",
                "Compose Material 3 1.5.0 の最新コンポーネント（ScrollField・SplitButtonLayout・ChipShapes・接続型入力スタイル）と AndroidX AppFunctions 1.0.0 連携に対応",
            ),
        ),
        ChangelogReleaseEntry(
            versionTag = "v2.2-beta2",
            title = "更新チャンネル2択UI・ローカル通知3種・ライブ更新進捗・Bluetooth接続ログ対応",
            isPrerelease = true,
            highlights = listOf(
                "更新チャンネルを「正式版 / ベータ版」の2択UIへ刷新し、ベータ版から正式版へ切り替えた際の仕様案内とまるごとZIPバックアップ導線を追加",
                "設定に「通知」セクションを新設し、アプリ更新通知（WorkManager定期確認）・返却予定日リマインダー（30日前／7日前／前日）・イヤホン＆ウォッチ接続／低バッテリー（20%以下）通知を追加",
                "更新APKのダウンロードおよびまるごとZIPバックアップ・復元の進行状況をステータスバー通知へ表示し、Android 16以降の Live Updates（ProgressStyle）と Android 7.0〜15 フォールバックの両方に対応",
                "イヤホン・スマートウォッチ限定のBluetooth機器紐づけ（CompanionDeviceManager対応）を追加し、端末内ローカルの接続ログ・全体の電池残量キャッシュ・よく使う機器の統計表示に対応",
            ),
        ),
        ChangelogReleaseEntry(
            versionTag = "v2.2-beta1",
            title = "Betaチャンネル配信・共有シート追加・クイック設定タイル・予測型戻るジェスチャー対応",
            isPrerelease = true,
            highlights = listOf(
                "設定のアプリ更新セクションに「ベータ版アップデートを受け取る」トグルを追加し、安定版／ベータ版の配布チャンネル切替と SemVer プレリリース比較（alpha / beta / rc）に対応",
                "Chrome・Amazon・X などの共有シートからURLやテキストを受け取り、AI自動解析プレビューまたは手動下書きへスムーズに端末登録できる機能を追加",
                "Android クイック設定パネルに「ニュース」「比較」「AIに質問」の3種類のタイルを追加し、Android 13以降では設定画面からワンタップ追加に対応",
                "Android 14以降の予測型戻るジェスチャー（Predictive Back）に対応し、画面端スワイプに連動した滑らかな戻るプレビューと省モーション配慮を実装",
            ),
        ),
        ChangelogReleaseEntry(
            versionTag = "v2.1",
            title = "UI・アニメーション・AIモデル管理・SNS画像書き出しの全面ブラッシュアップ",
            isPrerelease = false,
            highlights = listOf(
                "RSS配信元の管理を専用シート（追加・編集・カテゴリ・並び替え・初期リセット）へ集約し、ニュース画面の右上にも配信元ボタンを追加",
                "AIチャットの思考中ドットアニメーションを滑らかな60fps連続描画へ刷新し、架空のダミー思考文言を廃止して実際のAPI応答のみを表示",
                "Geminiモデル一覧を ListModels API から動的取得・ランク付け・キャッシュする方式へ刷新し、混雑・上限・404時に自動で 3.5 Flash-Lite へ1回だけフォールバックする機能を追加",
                "SNSシェア用画像書き出しを4スタイル（標準 / Nothing OS / ColorOS 17 / HyperOS）それぞれ専用レイアウトへ完全再現し、ColorOSカスタム背景にも対応",
                "デバイス詳細4スタイルで切り抜き写真・イラストの背後に薄い四角い枠が出る不具合を修正",
                "全画面のAIロゴ重複を解消し、比較画面の「AIで追加」シートをプレビュー確認・PC構成候補選択・詳細エラー案内付きのM3Eデザインへ刷新",
                "端末追加・編集画面のAI入力を上部折りたたみバーへ整理し、「基本情報」をすっきり見やすく刷新（型番・役割・カラーは折りたたみへ整理）",
                "スカロップ変形プルリフレッシュやクイックアクションの押下シェイプ変形など、Android 7.0+・省モーション対応のM3Eマイクロインタラクションを全画面へ導入",
            ),
        ),
        ChangelogReleaseEntry(
            versionTag = "v2.0",
            title = "イヤホン・スマートウォッチ・パソコン対応＆全画面アイコン・UI総仕上げ",
            isPrerelease = false,
            highlights = listOf(
                "スマートフォン・タブレットに加えて「イヤホン／ヘッドホン」「スマートウォッチ」「パソコン（ノート・デスクトップ・ミニPC）」の3カテゴリを本格サポート",
                "カテゴリ専用のスペック表示・比較表・AIスペック取得・カスタム端末イラスト（イヤホン・ウォッチ・PC各タイプ）を全面追加",
                "全画面のアイコンを公式 Material Symbols Rounded（52種補完・差し替え・重複整理）へ統一し、AIスパークル装飾の重複を解消",
                "4種のデバイス詳細スタイル（標準 / Nothing OS / ColorOS 17 / HyperOS）のトップバー・操作導線・アイコン付きスペック行・画像タップメニューを洗練",
                "「不足項目をAIで補完」が補完後に消えない不具合をカテゴリ別の必須項目判定と補完済み記録で根本修正し、控えめなチップUIへ刷新",
                "AI追加シートの閉じるボタン表示を修正し、HTTP 503/429/401/403/404 等の分かりやすい日本語エラーガイドとAI設定ショートカットを追加",
                "背景切り抜きエディタを透過チェッカー初期表示・オフホワイト検出強化・白縁除去・「閉じた白い隙間も透過」・「タップして透過（Undo対応）」へ高精度化",
            ),
        ),
        ChangelogReleaseEntry(
            versionTag = "v1.4",
            title = "ウィジェット完全修正＆M3E刷新・ニュース内Web表示・M3E UI統一",
            isPrerelease = false,
            highlights = listOf(
                "ウィジェットのサイズ変更時に中身が消える不具合・＋ボタンの見切れ・「持ってるデバイス」選択が反映されない不具合を根本修正",
                "3種類のホーム画面ウィジェットを Material 3 Expressive 二層トーナル Bento デザインへ全面刷新し、未入力項目を自動非表示に最適化",
                "アプリアイコン長押しショートカット（4種）とウィジェット内アイコンをすべて公式 Material Symbols Rounded に統一",
                "ニュース記事をアプリ内でそのまま読める安全な WebView 表示を追加（リーダー表示⇔Web表示のワンタップ切替・ページ内戻る対応）",
                "全画面の上部バーアイコンをAndroid設定風の円形背景付きボタンに統一し、一覧タブの＋ボタンを角丸四角形⇔円のモーフィングFABへ刷新",
                "ホーム画面の右上統計ボタンを4連クイックアクションへ統合し、すっきりとしたヘッダー構成に整理",
            ),
        ),
        ChangelogReleaseEntry(
            versionTag = "v1.3",
            title = "SNS画像書き出し・ウィジェット・統計・ショートカット・ZIP復元",
            isPrerelease = false,
            highlights = listOf(
                "4種類の詳細スタイル・比較表を高解像度PNGで保存＆共有できる「SNSシェア用画像書き出し」を追加（プライバシー項目は初期OFF）",
                "Material 3 Expressive デザインのホーム画面ウィジェットを3種追加（返却カウントダウン／端末ミニスペック／スクロール対応 所持スマホ一覧）",
                "メーカー別ドーナツグラフ・SoC勢力図・年別購入/回収グラフ・最長相棒ランキングをまとめた「ガジェット統計ダッシュボード」を新設",
                "アプリアイコン長押しの動的ショートカットに対応（ニュース・比較・追加・AI、AI機能OFF時は即時非表示）",
                "端末写真・背景・チャット画像も含めて1ファイルに保存できる「まるごとZIPバックアップ＆安全な復元」を追加（APIキーは常に除外）",
            ),
        ),
        ChangelogReleaseEntry(
            versionTag = "v1.2",
            title = "Android 7.0最適化・端末イラスト・エディタ刷新",
            isPrerelease = false,
            highlights = listOf(
                "ランチャーアイコン（通常・モノクロ）のサイズと余白を最適化し、丸型マスクでの見切れを解消",
                "Android 7.0（API 24）および低スペック端末向けの画像キャッシュ・描画・非同期処理を最適化",
                "軽量ベクター描画の「端末イラストプリセット」作成・カスタマイズ機能を追加（JSONバックアップ対応）",
                "端末追加・編集画面を Material 3 Expressive 準拠のカード構成・固定ヘッダーへ刷新",
                "端末一覧の＋メニューを整理し、「このアプリについて」に更新履歴を追加",
            ),
        ),
        ChangelogReleaseEntry(
            versionTag = "v1.1",
            title = "返却カウントダウン設定・About画面新設",
            isPrerelease = false,
            highlights = listOf(
                "ホーム画面の返却予定日カウントダウン表示をON/OFF切り替え可能に改善",
                "「このアプリについて」画面を新設し、プライバシー・免責事項・ライセンス情報を整理",
                "リリースビルド向けのアイコン精度と自動アップデート安定性を向上",
            ),
        ),
        ChangelogReleaseEntry(
            versionTag = "v1.0",
            title = "初回リリース",
            isPrerelease = false,
            highlights = listOf(
                "端末管理・4種のデバイス詳細スタイル・比較・持ち物履歴・RSSニュース・AI質問/スペック補完・JSONバックアップ・GitHub Releases 自動アップデートを搭載",
            ),
        ),
    )

    fun filterForChannel(channel: UpdateChannel): List<ChangelogReleaseEntry> {
        val visible = when (channel) {
            UpdateChannel.STABLE -> allEntries.filterNot { it.isPrerelease }
            UpdateChannel.BETA -> allEntries
        }
        return visible.mapIndexed { index, entry ->
            entry.copy(isLatest = index == 0)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AboutScreen(
    updateChannel: UpdateChannel = UpdateChannel.STABLE,
    onBack: () -> Unit,
    onNotifyMessage: (String) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val predictiveBackModifier = rememberPredictiveBackModifier(onBack = onBack)

    val context = LocalContext.current
    val haptics = rememberAppHaptics()
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val appName = stringResource(id = R.string.app_name)
    val versionDisplay = AppVersionComparator.formatDisplayVersion(BuildConfig.VERSION_NAME)
    val buildNumber = BuildConfig.VERSION_CODE
    val visibleChangelogEntries = remember(updateChannel) {
        AboutChangelogCatalog.filterForChannel(updateChannel)
    }

    val openExternalUrl: (String) -> Unit = { url ->
        haptics.selectionTick()
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }.onFailure {
            onNotifyMessage("外部ブラウザを開けませんでした")
        }
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .then(predictiveBackModifier)
            .nestedScroll(scrollBehavior.nestedScrollConnection)
            .testTag("about_screen"),
        contentWindowInsets = WindowInsets.statusBars,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            LargeFlexibleTopAppBar(
                navigationIcon = {
                    ExpressiveTopBarIconButton(
                        icon = AppIcons.ArrowBack,
                        contentDescription = "設定へ戻る",
                        onClick = onBack,
                        modifier = Modifier.testTag("about_back_button"),
                    )
                },
                title = {
                    Text(
                        text = "このアプリについて",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                ),
                scrollBehavior = scrollBehavior,
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 640.dp)
                    .windowInsetsPadding(WindowInsets.navigationBars),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 8.dp,
                    bottom = 36.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                // 1. Material 3 Expressive Hero Card
                item(key = "about_hero", contentType = "hero") {
                    AboutHeroCard(
                        appName = appName,
                        versionDisplay = versionDisplay,
                        buildNumber = buildNumber,
                    )
                }

                // 1.5 更新履歴 (Changelog - filtered by current UpdateChannel)
                item(key = "about_changelog", contentType = "changelog") {
                    AboutChangelogSection(
                        entries = visibleChangelogEntries,
                        updateChannel = updateChannel,
                        onToggleHaptic = { haptics.selectionTick() },
                    )
                }

                // 2. リンク (GitHub Repo / Releases / Issues)
                item(key = "about_links", contentType = "links") {
                    Column {
                        ExpressiveSectionLabel("リンク")
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            ExpressiveSettingsRow(
                                title = "GitHub リポジトリ",
                                subtitle = AppUpdateService.UPDATE_REPO,
                                leadingIcon = AppIcons.Code,
                                iconContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                iconTint = MaterialTheme.colorScheme.onPrimaryContainer,
                                shape = segmentedItemShape(index = 0, count = 3),
                                onClick = { openExternalUrl(GITHUB_REPO_URL) },
                                trailing = {
                                    Icon(
                                        imageVector = AppIcons.OpenInNew,
                                        contentDescription = "GitHubリポジトリを開く",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp),
                                    )
                                },
                                modifier = Modifier.testTag("about_link_github_repo"),
                            )
                            ExpressiveSettingsRow(
                                title = "リリース一覧",
                                subtitle = "更新履歴と配布APKを確認",
                                leadingIcon = AppIcons.NewReleases,
                                iconContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                iconTint = MaterialTheme.colorScheme.onSecondaryContainer,
                                shape = segmentedItemShape(index = 1, count = 3),
                                onClick = { openExternalUrl(GITHUB_RELEASES_URL) },
                                trailing = {
                                    Icon(
                                        imageVector = AppIcons.OpenInNew,
                                        contentDescription = "リリース一覧を開く",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp),
                                    )
                                },
                                modifier = Modifier.testTag("about_link_releases"),
                            )
                            ExpressiveSettingsRow(
                                title = "不具合報告・要望（Issues）",
                                subtitle = "バグ報告や機能リクエストを投稿",
                                leadingIcon = AppIcons.BugReport,
                                iconContainerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                iconTint = MaterialTheme.colorScheme.onTertiaryContainer,
                                shape = segmentedItemShape(index = 2, count = 3),
                                onClick = { openExternalUrl(GITHUB_ISSUES_URL) },
                                trailing = {
                                    Icon(
                                        imageVector = AppIcons.OpenInNew,
                                        contentDescription = "Issuesを開く",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp),
                                    )
                                },
                                modifier = Modifier.testTag("about_link_issues"),
                            )
                        }
                    }
                }

                // 3. プライバシーとデータ保存
                item(key = "about_privacy") {
                    Column {
                        ExpressiveSectionLabel("プライバシーとデータ保存")
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            AboutInfoSegmentCard(
                                icon = AppIcons.CloudOff,
                                iconContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                iconTint = MaterialTheme.colorScheme.onSecondaryContainer,
                                title = "端末内ローカル保存",
                                body = "登録した端末・比較リスト・持ち物履歴・設定はすべて端末内（Room / DataStore）に保存され、外部サーバーへ自動送信されません。",
                                shape = segmentedItemShape(index = 0, count = 3),
                            )
                            AboutInfoSegmentCard(
                                icon = AppIcons.Key,
                                iconContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                iconTint = MaterialTheme.colorScheme.onPrimaryContainer,
                                title = "APIキーの暗号化保護",
                                body = "AI機能で登録した Gemini APIキーは Android Keystore（AES-GCM）を用いて暗号化して保管されます。AI機能を使用しない限り通信は発生しません。",
                                shape = segmentedItemShape(index = 1, count = 3),
                            )
                            AboutInfoSegmentCard(
                                icon = AppIcons.Backup,
                                iconContainerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                iconTint = MaterialTheme.colorScheme.onTertiaryContainer,
                                title = "バックアップ（ZIP / JSON）のセキュリティ",
                                body = "まるごとZIPには端末データ・画像・履歴が含まれ、軽量JSONにはテキスト情報のみが含まれます。いずれの形式でも Gemini APIキーは一切書き出されず、復元時も安全に検証されます。",
                                shape = segmentedItemShape(index = 2, count = 3),
                            )
                        }
                    }
                }

                // 4. 免責事項
                item(key = "about_disclaimer") {
                    Column {
                        ExpressiveSectionLabel("免責事項")
                        Surface(
                            shape = segmentedItemShape(index = 0, count = 1),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 15.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = "デバイス詳細の「Nothing OS」「ColorOS」「HyperOS」等の表示スタイルは、各OSのUI意匠から着想を得た非公式のオマージュ表現であり、各メーカーおよび関連企業とは一切関係ありません。",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = "各社の公式ブランドロゴ・商標画像アセットはアプリ内に同梱していません。記載されている製品名・OS名等は各社の商標または登録商標です。",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }

                // 5. ライセンス表記・オープンソース
                item(key = "about_licenses") {
                    Column {
                        ExpressiveSectionLabel("ライセンス表記・オープンソース")
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            OpenSourceNotices.forEachIndexed { index, notice ->
                                Surface(
                                    shape = segmentedItemShape(index = index, count = OpenSourceNotices.size),
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 13.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(2.dp),
                                        ) {
                                            Text(
                                                text = notice.name,
                                                style = MaterialTheme.typography.titleSmall.copy(
                                                    fontWeight = FontWeight.Medium,
                                                ),
                                                color = MaterialTheme.colorScheme.onSurface,
                                            )
                                            Text(
                                                text = notice.detail,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        Box(
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                                .padding(horizontal = 9.dp, vertical = 4.dp),
                                        ) {
                                            Text(
                                                text = notice.license,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = FontWeight.Medium,
                                                ),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AboutHeroCard(
    appName: String,
    versionDisplay: String,
    buildNumber: Int,
) {
    val scheme = MaterialTheme.colorScheme
    val scallopShape = expressiveScallopShape(lobes = 10, depthFraction = 0.056f)

    Surface(
        shape = RoundedCornerShape(28.dp),
        color = scheme.surfaceContainerLow,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("about_hero_card"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Expressive scalloped tonal halo framing the crisp vector launcher icon
            Box(
                modifier = Modifier
                    .size(104.dp)
                    .clip(scallopShape)
                    .background(scheme.primaryContainer.copy(alpha = 0.65f)),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(RoundedCornerShape(20.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_launcher_background),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Image(
                        painter = painterResource(id = R.drawable.ic_launcher_foreground),
                        contentDescription = appName,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }

            Text(
                text = appName,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontWeight = FontWeight.Bold,
                ),
                color = scheme.onSurface,
                textAlign = TextAlign.Center,
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(scheme.primaryContainer)
                        .padding(horizontal = 12.dp, vertical = 5.dp)
                        .testTag("about_version_badge"),
                ) {
                    Text(
                        text = versionDisplay,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontFeatureSettings = "tnum",
                        ),
                        color = scheme.onPrimaryContainer,
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(scheme.surfaceContainerHigh)
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                        .testTag("about_build_badge"),
                ) {
                    Text(
                        text = "Build $buildNumber",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFeatureSettings = "tnum",
                        ),
                        color = scheme.onSurfaceVariant,
                    )
                }
            }

            Text(
                text = "手持ち・気になるガジェットのスペック管理、端末比較、持ち物履歴、最新ニュースをひとつの端末内で整理できるガジェット管理アプリです。",
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 8.dp),
            )
        }
    }
}

@Composable
private fun AboutInfoSegmentCard(
    icon: ImageVector,
    iconContainerColor: Color,
    iconTint: Color,
    title: String,
    body: String,
    shape: androidx.compose.ui.graphics.Shape,
) {
    Surface(
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(iconContainerColor),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(20.dp),
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.Medium,
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun AboutChangelogSection(
    entries: List<ChangelogReleaseEntry>,
    updateChannel: UpdateChannel,
    onToggleHaptic: () -> Unit,
) {
    var expandedVersions by remember(updateChannel) {
        mutableStateOf(entries.filter { it.isLatest }.map { it.versionTag }.toSet())
    }

    Column(modifier = Modifier.testTag("about_changelog_section")) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            ExpressiveSectionLabel("更新履歴")
            Surface(
                shape = CircleShape,
                color = if (updateChannel == UpdateChannel.BETA) {
                    MaterialTheme.colorScheme.tertiaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHigh
                },
                modifier = Modifier
                    .padding(end = 4.dp, bottom = 6.dp)
                    .testTag("about_changelog_channel_pill"),
            ) {
                Text(
                    text = if (updateChannel == UpdateChannel.BETA) "ベータ版含む" else "正式版のみ",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                    color = if (updateChannel == UpdateChannel.BETA) {
                        MaterialTheme.colorScheme.onTertiaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                )
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            entries.forEachIndexed { index, entry ->
                val isExpanded = entry.versionTag in expandedVersions
                Surface(
                    shape = segmentedItemShape(index = index, count = entries.size),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    onClick = {
                        onToggleHaptic()
                        expandedVersions = if (isExpanded) {
                            expandedVersions - entry.versionTag
                        } else {
                            expandedVersions + entry.versionTag
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("about_changelog_${entry.versionTag.replace('.', '_').replace('-', '_')}"),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(
                                        if (entry.isLatest) {
                                            MaterialTheme.colorScheme.primaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.surfaceContainerHigh
                                        },
                                    )
                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                            ) {
                                Text(
                                    text = entry.versionTag,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontFeatureSettings = "tnum",
                                    ),
                                    color = if (entry.isLatest) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                )
                            }
                            if (entry.isPrerelease) {
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.secondaryContainer)
                                        .padding(horizontal = 7.dp, vertical = 3.dp)
                                        .testTag("about_changelog_beta_badge_${entry.versionTag.replace('.', '_').replace('-', '_')}"),
                                ) {
                                    Text(
                                        text = "Beta",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.SemiBold,
                                        ),
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    )
                                }
                            }
                            if (entry.isLatest) {
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.tertiaryContainer)
                                        .padding(horizontal = 8.dp, vertical = 3.dp)
                                        .testTag("about_changelog_latest_badge"),
                                ) {
                                    Text(
                                        text = "最新",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.SemiBold,
                                        ),
                                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                                    )
                                }
                            }
                            Text(
                                text = entry.title,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = FontWeight.Medium,
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Icon(
                                imageVector = AppIcons.ExpandMore,
                                contentDescription = if (isExpanded) "折りたたむ" else "展開する",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .size(20.dp)
                                    .then(
                                        if (isExpanded) {
                                            Modifier.graphicsLayer { rotationZ = 180f }
                                        } else {
                                            Modifier
                                        },
                                    ),
                            )
                        }

                        AnimatedVisibility(
                            visible = isExpanded,
                            enter = fadeIn() + expandVertically(),
                            exit = fadeOut() + shrinkVertically(),
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(top = 2.dp),
                            ) {
                                entry.highlights.forEach { bullet ->
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.Top,
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .padding(top = 7.dp)
                                                .size(5.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    if (entry.isLatest) {
                                                        MaterialTheme.colorScheme.primary
                                                    } else {
                                                        MaterialTheme.colorScheme.outline
                                                    },
                                                ),
                                        )
                                        Text(
                                            text = bullet,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
