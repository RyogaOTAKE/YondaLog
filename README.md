# よみメモ — メモを束ねて読書が見える

よみメモは、読書中の気づきや引用を短文メモとして蓄積できる Android 読書ログアプリです。  
本は「索引」、メモは「資産」として管理でき、1つのメモを複数の本に紐づけられます。

## 主な特徴

- 本とメモの多対多管理（1メモを複数本に関連付け）
- メモタグ管理（タグなしも可 / デフォルト: 引用・感想・嫌いな点 / 設定から追加）
- メモ全文検索と本による絞り込み
- 本のステータス管理（購入検討中 / 未読 / 読書中 / 読了）
- 本の追加方法が豊富（手入力 / ISBNスキャン / 共有URL）
- ISBN / ASIN / URLから本のメタデータ取得
- JSONエクスポート / インポートによるバックアップ
- Google Drive連携による同期（手動同期 / 自動同期）
- 読了冊数の統計表示（月別 / 年別）
  - 月別は年跨ぎを判別できるラベル表示（年切替月に年表示）
  - 月別グラフ上部に表示期間（例: `2024/01〜2025/03`）を表示
  - 棒グラフ / 折れ線グラフのタップで該当期間の読了本一覧を表示

## 画面構成

- 本一覧（ホーム）
- 本詳細
- 本追加 / 本編集
- メモ追加 / メモ編集 / メモ一覧
- メモ検索
- 統計
- 設定（バックアップ・同期・Kindle インポート・シリーズ統合・メモタグ追加）

## 技術スタック

- Kotlin / Jetpack Compose / Material 3
- Android Architecture Components（ViewModel, Navigation）
- Hilt（DI）
- Room（ローカルDB）
- DataStore（設定保存）
- WorkManager（同期処理）
- CameraX + ML Kit（バーコード読み取り）
- Kotlinx Serialization / OkHttp

## 開発環境

- Android Studio (推奨: 最新安定版)
- JDK 17
- Android SDK
  - `minSdk 24`
  - `targetSdk 34`

## ビルド

```bash
./gradlew assembleDebug
```
