# OshiBox

同人アイテム・書籍コレクション管理アプリ（Android / Jetpack Compose）

推し関連のグッズ・同人誌・書籍をまとめて記録・整理するためのローカルファーストなコレクション管理アプリです。

## 主な機能

- **アイテム管理**: 同人誌・書籍・グッズ（アクリルスタンド、缶バッジ、キーホルダー、ぬいぐるみ、タペストリー、カード、フィギュアなど）の登録・編集
- **タグ管理**: 推し・作品・サークルの3種類のタグでアイテムを分類、詳細画面のタグタップでホーム画面に戻りそのタグで絞り込み
- **ISBNスキャン / 手入力補完**: バーコードスキャンまたは手入力したISBNから書誌情報（タイトル・著者・書影）を自動補完（確認ダイアログ付き、openBD / NDL / Google Books を使用）
- **ウィッシュリスト**: 所持前アイテムの管理
- **エクスポート / インポート**: CSV出力、写真込みのZIPバックアップ・復元

## 技術スタック

- Kotlin / Jetpack Compose (Material 3)
- Room（ローカルDB）
- Retrofit + kotlinx.serialization + OkHttp（外部書誌API連携）
- Coil（画像読み込み）
- CameraX / ML Kit バーコードスキャン（`play-services-code-scanner`）

## ビルド

```
./gradlew assembleDebug
```

- `minSdk` 30 / `targetSdk` 36
- Windows環境でのビルドには `JAVA_HOME` を Android Studio 同梱JBRに設定する必要があります（例: `Android Studio\jbr`）

## ライセンス

個人開発プロジェクトです。
