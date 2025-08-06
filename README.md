# Android AIDL プロセス間通信サンプル

このプロジェクトは、Android AIDL（Android Interface Definition Language）を使用したプロセス間通信（IPC）のサンプル実装です。3つのモジュールで構成され、異なるプロセス間でのメソッド呼び出しを実演します。

## プロジェクト構成

### 1. common-aidl モジュール
**役割**: AIDL（Android Interface Definition Language）インターフェースを共通で定義  
**パッケージ**: `com.example.common`

#### 含まれるファイル:
- **IRemoteService.aidl**: プロセス間通信用のインターフェース定義
  - `add(int a, int b)`: 2つの整数の加算
  - `processText(String input)`: 文字列を大文字化して処理
  - `getPid()`: サーバープロセスのPIDを取得
  - `basicTypes(...)`: 基本データ型のテスト用メソッド

#### 特徴:
- Androidライブラリモジュール
- AIDLファイルのビルド設定が有効
- client-app、server-app両方から参照される

### 2. server-app モジュール
**役割**: AIDLサービスを提供するサーバーアプリ  
**パッケージ**: `com.example.server`  
**アプリ名**: "Server App"

#### 主要コンポーネント:

##### RemoteService.kt
- AIDLインターフェース `IRemoteService.Stub` を実装
- **別プロセス（`:remote`）**で実行される
- 各メソッドでログ出力とPID情報を提供
- `android:exported="true"` でクライアントからアクセス可能

##### MainActivity.kt（Compose UI）
- **サーバー情報表示**: プロセスID、パッケージ名、サービス詳細
- **ローカル接続機能**: 同じアプリ内でRemoteServiceに接続してテスト
- **AIDLメソッドテスト**: add、processText、getPidメソッドの実行
- **リアルタイムログ**: 接続状況とメソッド実行結果を表示

##### AndroidManifest.xml設定:
- Service: `android:process=":remote"` で別プロセス実行
- IntentFilter: `com.example.server.RemoteService` でクライアントから発見可能

### 3. client-app モジュール
**役割**: サーバーアプリのAIDLサービスを呼び出すクライアント  
**パッケージ**: `com.example.client`  
**アプリ名**: "Client App"

#### MainActivity.kt（Compose UI）

##### 接続機能:
- **ServiceConnection**: server-appのRemoteServiceに接続
- **接続状態管理**: 接続/切断状態をUIに反映
- **エラーハンドリング**: サーバーアプリ未インストール時の適切な表示

##### UI構成:
- **接続状態カード**: 現在の接続状況を色分けで表示
- **接続/切断ボタン**: サービスへの接続制御
- **AIDLメソッド呼び出しボタン**:
  - `add(5, 3)`: 加算テスト
  - `processText("Hello AIDL")`: 文字列処理テスト  
  - `Get Process IDs`: クライアント・サーバー両方のPID表示
- **結果表示カード**: メソッド実行結果をリアルタイム表示

## プロセス間通信の仕組み

1. **server-app**: RemoteServiceが`:remote`プロセスで起動
2. **client-app**: Intent経由でserver-appのServiceにbind
3. **AIDL**: common-aidlで定義されたインターフェース経由で通信
4. **結果**: 異なるプロセス間でのメソッド呼び出しが実現

## 使用方法

### 1. ビルドとインストール
```bash
# Android Studioでプロジェクトを開く
# または Gradle コマンドでビルド
./gradlew build
```

### 2. アプリの起動順序
1. **server-app**をデバイスにインストール・起動
   - RemoteServiceが自動で別プロセス（`:remote`）で起動
2. **client-app**をデバイスにインストール・起動

### 3. 通信テスト
1. client-appで「**Connect**」ボタンをタップしてサーバーに接続
2. 接続状態カードが緑色に変わることを確認
3. 各種AIDLメソッドボタンでプロセス間通信をテスト：
   - **Call add(5, 3)**: 加算結果「8」が表示
   - **Call processText("Hello AIDL")**: 「PROCESSED: HELLO AIDL」が表示
   - **Get Process IDs**: 異なるPIDでプロセス間通信を確認
4. 結果カードにリアルタイムで実行結果が表示

### 4. ログ確認
- **client-app**: 結果カードで通信結果を確認
- **server-app**: ログカードでサービス呼び出し履歴を確認
- **Android Studio**: LogcatでRemoteServiceのログを確認

## 技術仕様

- **対象SDK**: Android API 24以上
- **コンパイルSDK**: 36
- **言語**: Kotlin
- **UI**: Jetpack Compose
- **アーキテクチャ**: AIDL + Service binding
- **プロセス**: クライアント・サーバー別プロセス実行

## 学習ポイント

このサンプルでは以下の技術を学習できます：

1. **AIDL定義**: インターフェースの作成とビルド設定
2. **Serviceの実装**: AIDLスタブの実装と別プロセス実行
3. **ServiceConnection**: クライアント側でのサービス接続
4. **プロセス間通信**: 異なるアプリ間でのメソッド呼び出し
5. **エラーハンドリング**: 接続失敗やRemoteExceptionの処理
6. **Compose UI**: モダンなAndroid UI実装

## ファイル構成

```
android-mcp/
├── common-aidl/                 # AIDL共通モジュール
│   ├── src/main/aidl/
│   │   └── com/example/common/
│   │       └── IRemoteService.aidl
│   └── build.gradle.kts
├── server-app/                  # サーバーアプリ
│   ├── src/main/java/com/example/server/
│   │   ├── MainActivity.kt
│   │   ├── RemoteService.kt
│   │   └── ui/theme/
│   ├── src/main/AndroidManifest.xml
│   └── build.gradle.kts
├── client-app/                  # クライアントアプリ
│   ├── src/main/java/com/example/client/
│   │   ├── MainActivity.kt
│   │   └── ui/theme/
│   ├── src/main/AndroidManifest.xml
│   └── build.gradle.kts
└── settings.gradle.kts
```

## トラブルシューティング

### Q: client-appで「Failed to bind service」エラーが発生
**A**: server-appがインストール・起動されていることを確認してください

### Q: 接続はできるがメソッド呼び出しでエラーが発生
**A**: 両アプリが同じAIDLインターフェース定義（common-aidl）を使用していることを確認

### Q: PIDが同じになってしまう
**A**: server-appのAndroidManifest.xmlで`android:process=":remote"`が設定されていることを確認

## ライセンス

このプロジェクトはサンプル・学習目的で提供されています。