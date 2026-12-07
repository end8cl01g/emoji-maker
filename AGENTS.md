# AGENTS.md — EmojiMaker（dummy 原型 → GitHub 公開 release）

> 對象：任何接手此 repo 的 coding agent。**先讀完本檔再改任何檔案。**
> 本檔係由 6 張設計圖（`Discord Maker.zip`）逆向推導出來的流程；每一節都係可執行指令或可驗收條件，唔係口號。

## 0. 專案一句話

一個 **靜態 UI 原型**：6 個「VIDEO → GIF」Discord emoji 製作畫面，以原設計圖 1:1 顯示（已去品牌化），
上面疊透明互動熱區；**冇真實剪片／轉 GIF／上傳功能**。

- package：`com.emojimaker`
- 技術：Kotlin 2.2.10、Jetpack Compose 1.7.5、AGP 8.7.3、compileSdk 35、minSdk 24
- 截圖測試：Roborazzi 1.79 + Robolectric 4.18（JVM，毋須模擬器）

## 1. 5W1H（由設計圖反推，唔係憑空作）

| | 反推內容 | 圖上證據 |
|---|---|---|
| **What** | 手機「影片 → Discord emoji」工具：Trim → 1:1 Crop → 背景去除＋白邊 → 128×128/<256KB 壓縮 → 批量 6 個 → 32px 聊天室預覽 | 6 個畫面各自的標題與按鈕 |
| **Who** | 實況主、meme 剪輯玩家、Discord 伺服器管理員（非專業剪輯） | 「Drop Every 2nd Frame」「Export 6 GIFs」等批次操作 |
| **Why** | Discord 規格極嚴（128×128、<256KB）＋ 32px 聊天室可讀性；免 AI、免桌機 | 「218 KB / 256 KB · Safe」「Discord Chat 32px Preview」 |
| **When** | 剪好片段、上傳到伺服器表情庫**之前** | 「128x128 Ready」「Upload to Discord」 |
| **Where** | Android 手機、單手拇指操作；成品去 Discord 聊天室 | 頂部導覽＋底部雙按鈕、home indicator |
| **How** | 時長 → 取景 → 去背／描邊 → 壓縮 → 批量 → 預覽 → 上傳 | Trim 軸、1:1 棋盤格、滑桿、FPS 膠囊 |

> 注意：`Spec.md` 寫 Material 3 且色票 `#1E1F22/#2B2D31/#5865F2`；實圖量到卡片係 `#27282C`。
> 以**圖**為準（成品係貼圖），Spec 只用來核對功能。

## 2. 反推出的開發流程（6 道 gate）

每一步都要「輸入 → 動作 → 驗收 → 失敗點」。**Gate 未過，唔准入下一步。**

### G0 — 規格化
- 輸入：6 張圖（768×1376）＋ `Spec.md`
- 動作：量度每個畫面嘅座標、色票、字級、按鈕尺寸；寫入 `docs/DESIGN_SPEC.md`
- 驗收：文件內每個數字都可由圖重新量到；Spec 與圖衝突處有記錄
- 失敗點：靠肉眼估座標 → 之後每個 hotspot 都錯位

### G1 — 素材與品牌
- 輸入：原圖
- 動作：`python3 tools/debrand_assets.py`（去 Discord 字樣／Clyde 圖示）、原圖存 `docs/mockups/`
- 驗收：`screen_*.jpg` 內**冇** "Discord" 字樣、冇 Clyde 標誌；原圖仍可追溯
- 失敗點：直接發原圖 → 違反 Discord Brand Guidelines（禁止模仿 look & feel、禁用其標誌）
- **唔准**把 `docs/mockups/` 的原圖放回 `res/`（除非你同時更新品牌決策）

### G2 — 畫面
- 輸入：`res/drawable-nodpi/screen_*.jpg`
- 動作：`MainActivity` 隱藏系統 bar；`EmojiMakerApp` 以 `widthPx/768` 覆寫 density，1:1 顯示
- 驗收：真機／golden 見到完整設計（含頂部 10:42 假的狀態列）
- 失敗點：用 fillMaxSize + contentScale 拉伸 → 比例走樣

### G3 — 互動
- 輸入：`docs/DESIGN_SPEC.md` 的按鈕座標
- 動作：`AppState.hotspots()` 加透明熱區（`x,y,w,h,label,onClick`），每個都要有 `contentDescription`
- 驗收：每個可見按鈕都有一個 hotspot；`adb shell input tap` 或測試可觸發
- 失敗點：hotspot 重叠／漏 → 用戶覺得「撳唔到」

### G4 — 截圖契約（最重要）
- 動作：`./gradlew :app:recordRoborazziDebug` 產生 golden；`verifyRoborazziDebug` 做回歸
- 驗收：6 張 golden 都係 768×1376；`verify` 綠；`python3 tools/compare_goldens.py` SSIM 1.0000
- **鐵律**：改 UI 可以，但必須 **record → 人眼 review diff → commit golden**；**唔准**為咗令 verify 過而改 PNG
- **唔好**同一次 Gradle invocation 跑 `recordRoborazziDebug` 同 `verifyRoborazziDebug`（會互相打架，verify 會報 changed）；分開兩次跑
- 失敗點：測試劇場（golden 跟住 bug 一齊改）→ 之後任何視覺回歸都捉唔到

### G5 — 簽名與打包
- 動作：`keystore.properties`（gitignored）＋ `assembleRelease`；`apksigner verify`；`sha256sum`
- 驗收：release APK 用 `release.keystore` 簽（SHA-256 `3D:30:79:…:65:E1`）、可安裝、checksum 記錄
- 失敗點：用 debug key 出 release（無法更新＋不安全）；commit keystore
- **Stop**：keystore／密碼唔在你手 → 停，唔准用 debug key 代替

### G6 — GitHub 發佈
- 動作：`git tag -a v0.1.0`、`gh release create`、上載 APK + `sha256.txt` + notes
- 驗收：release 頁有 APK／checksum／免責聲明；陌生裝置下載可安裝；CI 綠
- 失敗點：冇 tag／checksum／notes → 無法追溯；公開頁冇免責聲明 → 誤導

## 3. 指令（照抄）

```bash
# build
./gradlew :app:assembleDebug

# screenshot contract
./gradlew :app:recordRoborazziDebug      # 重新錄 golden（要 review diff！）
./gradlew :app:verifyRoborazziDebug      # 必須綠
python3 tools/compare_goldens.py         # SSIM vs 出貨圖（應為 1.0000）
python3 tools/compare_goldens.py --originals  # 去品牌前後差異

# release
./gradlew :app:assembleRelease
$ANDROID_HOME/build-tools/35.0.0/apksigner verify --print-certs app/build/outputs/apk/release/app-release.apk
sha256sum app/build/outputs/apk/release/app-release.apk

# device smoke
adb install -r app/build/outputs/apk/release/app-release.apk
adb shell am start -n com.emojimaker/.MainActivity
```

## 4. 硬性規則（違反即係「流沙」）

1. **只改本 repo**。不得讀寫 `/root` 下其他專案（`discord-emoji`、`xianxia-*` 等）。
2. **永不 commit**：`keystore.properties`、`release.keystore`、任何密碼／token；`.gitignore` 已擋。
3. **公開 release 只用 release keystore 簽名**；debug APK 只可本地測試。
4. **Goldens 係契約**：record 之後一定要睇 diff 先 commit；唔准手改 PNG。
5. **品牌**：出貨圖唔可以有 "Discord" 字樣、Clyde／Discord 標誌或暗示官方關係。
6. **誠實**：README／release notes 必須寫明「UI prototype／dummy，非真實剪片工具，非 Discord 出品」。
7. **範圍**：唔加登入、後端、analytics、Play Store；本專案目標只係 GitHub 分享。
8. **依賴**：加新 dependency 要 pin 版本；CI 的 third-party actions 要 pin commit SHA。
9. **隱私**：app 唔收集任何資料、唔上網。

## 5. 發佈 checklist

- [ ] `verifyRoborazziDebug` 綠、`compare_goldens.py` SSIM 1.0
- [ ] `assembleRelease` 用 release keystore、`apksigner verify` 通過
- [ ] `sha256sum` 寫入 `dist/`
- [ ] `CHANGELOG.md` 更新、versionCode/versionName 同步
- [ ] README／release notes 有免責聲明
- [ ] `docs/mockups/` 原圖未被放回 `res/`
- [ ] tag 與 commit 對得上（`git tag --points-at HEAD`）

## 6. 已知限制

- 畫面係靜態圖，但 `ui/Overlays.kt` 會喺上面重畫 filter／FPS／server／抽幀／slider／swatch／play／chat switch／揀片／loop 模式；只有 Browse Files、Save、Export 係 toast。
- 20:9 手機會以闊度縮放，底部留背景色。
- 冇真實媒體處理、冇儲存、冇上傳。
- 圖由 AI 生成 mockup 裁剪／修改而來；素材權利見 `NOTICE`。

## 7. 檔案地圖

```
app/src/main/java/com/emojimaker/MainActivity.kt    全螢幕 + 隱藏系統 bar
app/src/main/java/com/emojimaker/EmojiMakerApp.kt   1:1 畫布、設定 dialog、toast
app/src/main/java/com/emojimaker/AppState.kt        Screen enum + hotspot 表
app/src/main/res/drawable-nodpi/screen_*.jpg        出貨畫面（已去品牌）
app/src/test/java/com/emojimaker/ScreenScreenshotTest.kt  Roborazzi 測試
app/src/test/screenshots/*.png                      goldens（commit）
tools/debrand_assets.py                             去品牌化（文字／Clyde）
tools/compare_goldens.py                            對比報告
docs/mockups/                                       原圖（只作參考，勿入 res）
docs/DESIGN_SPEC.md                                 量度數據
docs/ARCHITECTURE.md                                架構取捨／pipeline
docs/HANDOVER.md                                    交接
docs/RELEASE.md                                     簽名／secrets／release 步驟
```

## 8. 已定決策（2026-12-07）

1. 公開 release **去 Discord 化**（改字、換 icon、主色 violet `#8B5CF6`、chat 改成中性 messenger 版面；保留深色風格）。
2. Code **MIT**；設計圖素材 **All rights reserved**（見 `NOTICE`）。
3. **本地 keystore** 簽名（唔入 CI secrets，除非另有決定）。
4. CI：PR/push **build + verify**；tag 只做 verify＋unsigned artifact，正式簽名由 `scripts/release.sh` 本地做。
5. **冇 Discord 直傳**：成品只「儲存／分享」，由用家自己上傳；唔需要 OAuth／bot／後端。

更改以上任何一項，先更新本節再改 code。
