# AIモデルから外部のAndroidアプリを使用するサンプル

AIのFunction Calling(Tools)で別アプリが提供する関数を呼び出せるようにしたサンプルプロジェクト。

## プロジェクト概要

Server AppでTODOデータを管理し、Client AppからAIDL経由でアクセスします。Client AppにはAIチャット機能があり、自然言語でTODO操作が可能です。

## 主な機能

### Server App（データ管理）
- TODO項目のCRUD操作（作成・読み取り・更新・削除）
- リアルタイムの統計表示（総数、完了数、未完了数）
- 別プロセスで動作するTodoServiceの提供

### Client App（クライアント）
- **TODO Viewer**: Server AppのTODOを読み取り専用で表示
- **AIチャット**: 自然言語でTODO操作を実行
  - 「週次報告書を追加して」
  - 「運動のタスクを完了にして」  
  - 「TODO一覧を見せて」
  - 「買い物関連のタスクを削除」

## AIチャット機能の特徴

- **OpenAI互換API対応**: OpenAI形式のAPIサーバーと通信
- **Function Calling**: 自然言語をTODO操作に自動変換
- **会話履歴管理**: コンテキストを保持した連続的な対話
- **日本語対応**: 自然な日本語での操作が可能

## セットアップ

### 1. API設定
`local.properties`ファイルにOpenAI互換APIの設定を追加：

```properties
# OpenAI互換APIの設定
openai.api.key=your-api-key-here
openai.api.url=https://your-api-server.com/v1
```

### 2. 実行手順
1. **Server App**を起動（TODOデータの管理）
2. **Client App**を起動
3. 「Connect」でServer Appに接続
4. タブでTODO ViewerとAIチャットを切り替え

## プロジェクト構成

```
android-mcp/
├── common-aidl/          # AIDL定義（共通）
│   └── ITodoService.aidl  # TODO操作インターフェース
│   └── TodoItem.aidl      # TODOデータモデル
├── server-app/           # TODOデータ管理
│   └── TodoService       # AIDL実装
├── client-app/           # クライアントアプリ
│   ├── TODO Viewer       # 読み取り専用表示
│   └── AI Chat          # 自然言語操作
└── gradle/               # ビルド設定
```

## 使用技術

- **プロセス間通信**: Android AIDL
- **UI**: Jetpack Compose with Material Design 3
- **AI連携**: OpenAI互換API、Function Calling
- **非同期処理**: Kotlin Coroutines
- **状態管理**: ViewModel、StateFlow
- **JSON処理**: Kotlinx Serialization
- **HTTP通信**: OkHttp

## トラブルシューティング

### APIキーエラーが出る場合
`local.properties`にAPIキーが正しく設定されているか確認

### Server Appに接続できない場合
1. Server Appが起動していることを確認
2. 両アプリが同じデバイスにインストールされているか確認

### AIチャットが応答しない場合
1. インターネット接続を確認
2. APIサーバーのURLが正しいか確認
3. Server Appとの接続状態を確認
