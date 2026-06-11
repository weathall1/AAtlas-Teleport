# DonutTPA 核心邏輯規範 (Foundational Mandates)

本文檔定義了插件最核心的行為邏輯，所有代碼修改必須嚴格遵守以下準則：

## 1. 冷卻系統 (Cooldown System) - "1B, 2B, 3A, 4A, 5B"
- **觸發時機 (Trigger)**: 冷卻時間僅在「傳送成功」後才開始計算。
- **退還機制 (Refund)**: 若傳送失敗（被拒絕、超時、移動取消、受傷取消），則不進入冷卻或立即退還冷卻。
- **並發限制 (Concurrency)**: 當玩家處於冷卻狀態時，禁止發送任何新的 TPA 或 TPAHere 請求。
- **身份組優先級 (Hierarchy)**: 
    - 插件必須檢查玩家擁有的所有 `fancytpa.cooldown.<name>` 權限。
    - **最短優先 (Shortest Priority)**: 自動選取玩家所擁有的權限中，數值最小（冷卻時間最長/短，依設定而定，此處定義為：取最有利於玩家的最短時間）的冷卻時間。
- **作用域 (Scope)**: `/tpa` 與 `/tpahere` 共享同一個冷卻計時器。

## 2. 權限節點規範
- `fancytpa.bypass.cooldown`: 繞過所有冷卻限制。
- `fancytpa.cooldown.default`: 默認冷卻權限。
- `fancytpa.cooldown.<group>`: 自定義組權限（在 config.yml 中定義）。

## 3. 開發要求
- **嚴禁**在 `TPACommand` 中直接設置冷卻起點。
- **必須**在 `TeleportManager` 確認傳送完成（瞬移發生後）才調用 `CooldownUtil.setCooldown`。
- **必須**在 `TPACommand` 發送請求前調用 `CooldownUtil.checkCooldown`。
