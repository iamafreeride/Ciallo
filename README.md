# Ciallo～(∠・ω< )⌒★ 1.0

超輕量的 Android 文字／表情快速貼上工具。畫面不顯示文字標籤，操作按鈕與對話框只使用符號。

GitHub：https://github.com/iamafreeride/Ciallo

![App icon](icon-preview.png)

## 功能

- 僅兩個預設片段：
  - `༼⁠ ⁠つ⁠ ⁠◕⁠‿⁠◕⁠ ⁠༽⁠つ`
  - `Ciallo～(∠・ω< )⌒★`
- 三欄格狀清單，點片段即複製。
- 常駐通知，點通知開啟懸浮快速面板。
- 長按片段可拖曳排序；左下角 `＋` 新增片段。
- 主畫面右下有管理與面板大小兩個符號按鈕。
- 管理模式：每格右上角出現紅底白字 `−`，點擊即可刪除；刪除後底部出現 `↶`／`↷` 復原與重作。
- 面板大小可調整寬度（65%～100%）與高度（40%～80%）。
- 無 `INTERNET` 權限、片段只存在本機、不進最近使用清單。

## 介面符號

| 符號 | 功能 |
| --- | --- |
| `＋` | 新增片段 |
| `✎` | 進入管理模式；管理模式中變成 `✓` |
| `↶` / `↷` | 復原 / 重作（刪除後出現） |
| `⤢` | 調整懸浮面板大小 |
| `−` | 管理模式中刪除片段 |
| `↔` / `↕` | 面板寬度 / 高度滑桿 |
| `✕` / `✓` | 取消 / 儲存 |

管理模式中會隱藏新增與面板大小按鈕，並停用拖曳；按 `✓` 或返回鍵即可退出。

## 下載

- APK：`dist/Ciallo-v1.0.apk`
- 版本：`1.0`（versionCode 1）
- 支援：Android 6.0（API 23）以上
- SHA-256：`2EC49B8DFA9C746661E8A1254B4894C4D75D3FB89B5442E8051E52C6C52F7AC8`

> 舊版使用較高的 versionCode，覆蓋安裝會被 Android 拒絕。若手機已安裝舊版，請先解除安裝，再安裝此 1.0。Android 13 以上首次開啟時請允許通知。

## 從原始碼建置

需要 JDK 17、Android build-tools（`aapt2`、`d8`、`zipalign`、`apksigner`）、`android.jar` 與 Python 3。`build.ps1` 預設從上層 `tools/` 讀取工具。

```powershell
$env:CIALLO_KEYSTORE = "C:\path\to\release.jks"
$env:CIALLO_STOREPASS = "your-password"
# 選用：$env:CIALLO_KEY_ALIAS = "quickpaste"
powershell -ExecutionPolicy Bypass -File .\build.ps1
```

建置順序為 `aapt2` → `javac` → `d8` → 合併 DEX → `zipalign` → `apksigner`，輸出到 `dist/`。正式簽章金鑰不包含在倉庫中。

## 授權

本專案所有原始碼、資源與文件以 [MIT License](LICENSE) 開源。
