# EmojiMaker — 1:1 UI prototype (靜態貼圖 + 互動熱區)

由 6 張設計圖 1:1 還原嘅 Android UI 原型：每個畫面都係原設計圖（已去品牌化），
上面疊透明互動熱區，同埋一層**會真正變嘅控制項**（filter、FPS、slider、switch、swatch、play）。
**設計預覽唔會剪片**；但按「Select Video」會入真編輯器：揀片 → trim → 1:1 →（可選）色度鍵去背＋白邊 → 128×128 GIF（<256KB，透明）→ 存相簿／分享。

> ⚠️ 非官方、非 Discord 出品。公開版本已移除 "Discord" 字樣同 Clyde 標誌。
> 素材權利見 [`NOTICE`](NOTICE)；程式碼用 MIT。

## 畫面

| Trim | Picker | Size optimizer | Chat preview |
|---|---|---|---|
| ![](docs/screenshots/trim.png) | ![](docs/screenshots/picker.png) | ![](docs/screenshots/size.png) | ![](docs/screenshots/chat.png) |

| Screen | 內容 |
|---|---|
| Trim | 1:1 取景、黃色修剪軸、工具 chip、Select Video / Convert GIF |
| Clip picker | 來源 filter、4 格縮圖、選中藍框＋勾 |
| Background & Border | 色度鍵／白邊滑桿、10 色票、Pick Color / Apply Cutout |
| Size optimizer | 218/256 KB 進度、12/15/24 FPS、檔名、Preview in Chat / Save & Share |
| Trimmed Clips | 3×2 六個表情、速度滑桿、抽幀開關、Export |
| Chat preview | 32px 聊天室預覽、Dark/Light、Ping-Pong / Normal Loop |

## 建置

```bash
./gradlew :app:assembleDebug     # -> app/build/outputs/apk/debug/app-debug.apk
./gradlew :app:assembleRelease   # 用 keystore.properties 簽名
```

需要 Android SDK（`local.properties` 或 `ANDROID_HOME`）。AGP 8.7.3、Kotlin 2.2.10、
Compose 1.7.5、compileSdk 35、minSdk 24。

## 截圖契約（Roborazzi）

```bash
./gradlew :app:recordRoborazziDebug   # 重新錄 golden（review diff 後才 commit）
./gradlew :app:verifyRoborazziDebug   # 必須綠
python3 tools/compare_goldens.py      # SSIM vs 出貨圖（1.0000）
python3 tools/compare_goldens.py --originals  # 去品牌前後差異
```

測試用 `w768dp-h1376dp-mdpi`，密度 1、原圖 1:1 繪製，所以 golden 同出貨圖逐像素一致。

## 去品牌化

```bash
python3 tools/debrand_assets.py
```

會由 `Discord Maker.zip` 重新產生 `res/drawable-nodpi/screen_*.jpg`：
“Discord Chat 32px Preview” → “Chat 32px Preview”、“Discord Size Optimizer” →
“Emoji Size Optimizer”、“Upload to Discord” → “Upload to Server”、Clyde 圖示換成中性笑臉；
未修改嘅畫面保持 byte-identical。原圖存 `docs/mockups/` 只作參考。

## 發佈

```bash
./scripts/release.sh 0.1.0            # build + checksum
./scripts/release.sh 0.1.0 --publish  # 加 tag、push、gh release create
```

簽名、CI、checklist 詳見 [`docs/RELEASE.md`](docs/RELEASE.md)；
架構取捨（點解用貼圖、golden 契約、去品牌 pipeline）見 [`docs/ARCHITECTURE.md`](docs/ARCHITECTURE.md)；
開發流程／gate／agent 規則見 [`AGENTS.md`](AGENTS.md)。

## 結構

```
app/src/main/java/com/emojimaker/   MainActivity, EmojiMakerApp, AppState(hotspots)
app/src/main/res/drawable-nodpi/    screen_*.jpg（出貨畫面）
app/src/test/screenshots/           goldens（768×1376）
tools/                              debrand + golden 對比
docs/                               DESIGN_SPEC / HANDOVER / RELEASE / mockups
```

## License

Code: MIT. 設計圖素材: All rights reserved（見 NOTICE）。
