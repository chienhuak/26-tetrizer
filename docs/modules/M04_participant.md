# M04 Issue 角色分配（Participant）

> 優先權：P0
> 最後更新：2026-02-28
> 相依：M02（使用者與群組）、M03（Issue）

---

## 一、模組職責

管理「一個 Issue 上，每個人扮演什麼角色」。

這是整個權限系統的**任務層核心**，決定：
- 誰可以編輯這個 Issue
- 誰收到異動通知
- 誰被指派處理

---

## 二、角色定義（IssueRole）

```java
public enum IssueRole {
    OPENER,    // Issue 建立者，可編輯 Issue 內容
    REPORTER,  // 追蹤者，Issue 有任何異動自動收通知
    ASSIGNEE,  // 負責人，可更新 Issue 狀態 + 留言
    VIEWER,    // 明確授予的只讀者（不會收通知）
    NOTIFIER   // 訂閱者，自願訂閱通知，只讀
}
```

### 角色對應權限

| 操作 | OPENER | REPORTER | ASSIGNEE | VIEWER | NOTIFIER |
|------|:------:|:--------:|:--------:|:------:|:--------:|
| 瀏覽 Issue | ✅ | ✅ | ✅ | ✅ | ✅ |
| 建立 Issue | ✅ | ✅ | ❌ | ❌ | ❌ |
| 編輯 Issue 內容 | ✅ | ❌ | ❌ | ❌ | ❌ |
| 更新 Issue 狀態 | ❌ | ❌ | ✅ | ❌ | ❌ |
| 留言 | ✅ | ✅ | ✅ | ❌ | ❌ |
| **自動收異動通知** | ❌ | ✅ | ✅ | ❌ | ✅ |
| 手動訂閱（成為 NOTIFIER）| — | — | — | — | ✅ |

> **注意**：VIEWER 是明確授予的，不會主動收通知。
> 若想收通知，需另外訂閱成為 NOTIFIER。

---

## 三、設計重點：一人可有多個角色

`t_issue_participant` 的主鍵設計為 `(issue_id, user_id, role)` 三欄聯合唯一，
允許同一個人在同一個 Issue 上同時持有多個角色。

**常見組合：**
```
opener 建立 Issue 時 → 自動新增 OPENER + REPORTER 兩筆
assignee 被指派時   → 自動新增 ASSIGNEE 一筆
                      （通常也會收到通知，因此 ASSIGNEE 本身有通知權）
使用者手動訂閱時   → 新增 NOTIFIER 一筆
```

---

## 四、資料模型

### t_issue_participant

| 欄位 | 類型 | 說明 |
|------|------|------|
| id | BIGSERIAL | 主鍵 |
| issue_id | FK → t_issue | 所屬 Issue |
| user_id | FK → t_user | 參與者 |
| role | VARCHAR(20) | IssueRole Enum |
| created_at / created_by | — | Auditing |

**UNIQUE(issue_id, user_id, role)** — 同一人在同一 Issue 的同一角色只有一筆

### 關係圖

```
t_issue (1)
  └──── (N) t_issue_participant
                ├── user_id → t_user
                └── role (OPENER / REPORTER / ASSIGNEE / VIEWER / NOTIFIER)

同一個 issue_id + user_id，可以有多筆不同 role：
  issue_id=1, user_id=5, role=OPENER
  issue_id=1, user_id=5, role=REPORTER   ← opener 自動取得
  issue_id=1, user_id=7, role=ASSIGNEE
  issue_id=1, user_id=9, role=NOTIFIER   ← 自願訂閱
```

---

## 五、自動角色分配規則

### Rule 1：建立 Issue 時

```
建立者（opener）自動取得：
  → OPENER（可編輯內容）
  → REPORTER（自動追蹤通知）
```

### Rule 2：指派 Issue 時

```
被指派的人（assignee）自動取得：
  → ASSIGNEE（可改狀態 + 留言）
  ASSIGNEE 本身具備通知接收資格（不需額外 NOTIFIER）

重新指派時（換人）：
  → 舊 ASSIGNEE 移除
  → 新 ASSIGNEE 新增
  → 舊 ASSIGNEE 不自動移除 REPORTER（如果有的話）
```

### Rule 3：群組成員的預設存取

```
群組成員不會自動出現在 t_issue_participant。
群組層級只決定「能不能看到這個群組的 Issue 列表」，
若要在 Issue 上有特定角色（如留言），需明確分配。

例外：若群組的 default_role = OPENER，
  → 群組成員在建立該群組內的 Issue 時才取得 OPENER 角色
  → 並非對群組所有 Issue 都有 OPENER
```

### Rule 4：SUPERUSER

```
SUPERUSER 不需要出現在 t_issue_participant，
直接在 Service / Aspect 層略過所有 IssueRole 驗證。
```

---

## 六、API 端點

```
# 查詢 Issue 的所有參與者
GET    /issues/{issueId}/participants

# 指派負責人（SUPERUSER 或 OPENER）
POST   /issues/{issueId}/participants/assign
  Body: { userId, role: "ASSIGNEE" }

# 明確授予 VIEWER 角色
POST   /issues/{issueId}/participants/grant
  Body: { userId, role: "VIEWER" }

# 訂閱通知（當前登入者訂閱）
POST   /issues/{issueId}/subscribe

# 取消訂閱
DELETE /issues/{issueId}/subscribe

# 移除角色（SUPERUSER 或 OPENER）
DELETE /issues/{issueId}/participants/{userId}/roles/{role}
```

---

## 七、Service 層邏輯重點

### 建立 Issue 時（IssueService）

```java
// 建立 Issue 後自動分配 OPENER + REPORTER
void onCreate(Issue issue, Long creatorId) {
    participantService.assign(issue.getId(), creatorId, IssueRole.OPENER);
    participantService.assign(issue.getId(), creatorId, IssueRole.REPORTER);
}
```

### 查詢使用者對某 Issue 的有效角色

```java
// 在 @RequiresIssueRole AOP 中使用
Set<IssueRole> getRolesOf(Long issueId, Long userId) {
    // 1. SUPERUSER → 回傳所有角色（直接放行）
    // 2. 查 t_issue_participant WHERE issue_id=? AND user_id=?
    // 3. 若為 GENERAL 群組的 Issue → 加上 VIEWER（即使不在 participant 表）
}
```

### 通知對象查詢（供 M05 使用）

```java
// 查詢需要收通知的人
List<Long> getNotifyTargets(Long issueId) {
    // t_issue_participant WHERE issue_id=?
    // AND role IN (REPORTER, ASSIGNEE, NOTIFIER)
    // → 回傳 user_id 清單
}
```

---

## 八、@RequiresIssueRole（預計 AOP 設計）

```java
// 未來對照 @RequiresProjectRole 的設計
@RequiresIssueRole({IssueRole.OPENER})
public ResponseEntity<?> editIssue(@PathVariable Long issueId, ...) { ... }

// AOP 邏輯：
// 1. 取得目前使用者 ID
// 2. 若 SUPERUSER → 直接放行
// 3. 查 t_issue_participant 確認有指定角色
// 4. 無角色 → ForbiddenException
```
