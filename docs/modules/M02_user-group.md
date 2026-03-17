# M02 使用者與群組管理

> 優先權：P0
> 最後更新：2026-02-28

---

[QUESTION] 是否需要有管理員?
[ANS] 有兩種做法：

  方案 A：isAdmin boolean（簡單旗標）
  t_user: id, username, ..., is_admin BOOLEAN
  - ✅ 實作簡單，開發快
  - ✅ 適合「只有一種超級管理員」的場景
  - ❌ 未來無法細分「系統管理員 vs 群組管理員」

  方案 B：系統層 Role（跟 Issue 角色分開）
  t_user_system_role: user_id, system_role (SUPERUSER / USER)
  - ✅ 符合你正在學的 RBAC 架構
  - ✅ 未來可擴充（加 GROUP_ADMIN 等）
  - ✅ 與 Issue 層角色邏輯一致，好理解
  - ❌ 多一張 table

---

## 一、模組職責

| 子模組 | 說明 |
|--------|------|
| 使用者管理 | 建立帳號、查詢、啟用/停用；系統身份（USER / SUPERUSER）管理 |
| 群組管理 | 建立群組、設定可見性、管理群組成員與預設角色 |

---

## 二、系統身份設計（SystemRole）

所有使用者都有一個**系統層身份**，與 Issue 角色完全分開：

```java
public enum SystemRole {
    USER,        // 一般公司員工（預設）
    SUPERUSER    // 系統超級管理員，略過所有權限驗證
}
```

### SUPERUSER 的用途

- 看所有群組（含 PRIVATE 群組）的所有 Issue
- 略過所有 Issue 角色驗證（@RequiresIssueRole 不攔截）
- 管理所有使用者帳號
- 主要用於開發 / 維運人員

### 設計選擇：欄位而非獨立 Table

`system_role` 直接存在 `t_user`，不另開 Table：

```
優點：查詢簡單，不需 JOIN
缺點：無法支援一人多個系統角色

→ 目前設計只有 USER / SUPERUSER 兩種，欄位足夠
→ 未來若需要 GROUP_ADMIN（P3），再評估是否拆表
```

---

## 三、群組設計（Group）

### 群組可見性（Visibility）

```java
public enum GroupVisibility {
    GENERAL,   // 公開群組：所有登入的公司員工都能看到此群組的 Issue
    PRIVATE    // 私有群組：只有群組成員才能看到
}
```

**規則說明：**
- `GENERAL` 群組 → `general`（所有登入者）都有 VIEWER 權限
- `PRIVATE` 群組 → 只有 `t_group_member` 裡有記錄的人才能看到
- `SUPERUSER` → 無論哪種 Visibility 都能看到

### 群組成員預設角色（DefaultRole）

```java
public enum GroupDefaultRole {
    OPENER,  // 加入此群組的成員，預設可在群組內建立 Issue
    VIEWER   // 加入此群組的成員，預設只能瀏覽 Issue
}
```

**範例情境：**
```
「Bug 回報群組」→ visibility: GENERAL, defaultRole: OPENER
  → 任何人都可以看到，且都可以開 Bug Issue

「VIP 客戶群組」→ visibility: PRIVATE, defaultRole: VIEWER
  → 只有被加入的成員能看到，成員預設只讀

「研發部門群組」→ visibility: PRIVATE, defaultRole: OPENER
  → 只有研發部門成員才能看到，且可以開 Issue
```

---

## 四、資料模型

### t_user

| 欄位 | 類型 | 說明 |
|------|------|------|
| id | BIGSERIAL | 主鍵 |
| username | VARCHAR(50) UNIQUE | 登入帳號 |
| email | VARCHAR(100) UNIQUE | Email |
| password_hash | VARCHAR(255) | BCrypt 加密 |
| display_name | VARCHAR(100) | 顯示名稱 |
| system_role | VARCHAR(20) | USER / SUPERUSER（預設 USER） |
| is_active | BOOLEAN | 帳號是否啟用（預設 true） |
| created_at / updated_at / created_by / updated_by | — | Auditing（BaseVo） |

### t_group

| 欄位 | 類型 | 說明 |
|------|------|------|
| id | BIGSERIAL | 主鍵 |
| name | VARCHAR(100) | 群組名稱 |
| description | TEXT | 群組說明 |
| visibility | VARCHAR(20) | GENERAL / PRIVATE |
| default_role | VARCHAR(20) | 群組成員預設角色（OPENER / VIEWER） |
| is_active | BOOLEAN | 是否啟用 |
| created_at / updated_at / created_by / updated_by | — | Auditing |

### t_group_member

| 欄位 | 類型 | 說明 |
|------|------|------|
| id | BIGSERIAL | 主鍵 |
| group_id | FK → t_group | 所屬群組 |
| user_id | FK → t_user | 成員 |
| override_role | VARCHAR(20) | 覆寫角色（NULL = 使用群組 default_role） |
| created_at / created_by | — | Auditing |

**UNIQUE(group_id, user_id)** — 同一人在同一群組只有一筆記錄

> `override_role` 設計說明：
> - NULL → 使用群組的 `default_role`
> - 非 NULL → 覆寫，此成員有獨立的角色（例如群組預設是 VIEWER，但某人是 OPENER）

---

## 五、API 端點

```
# 使用者
POST   /users                    → 建立使用者（SUPERUSER）
GET    /users/{id}               → 查詢使用者
PATCH  /users/{id}/activate      → 啟用帳號（SUPERUSER）
PATCH  /users/{id}/deactivate    → 停用帳號（SUPERUSER）

# 群組
POST   /groups                   → 建立群組（SUPERUSER）
GET    /groups                   → 查詢我有權限的群組清單
GET    /groups/{id}              → 查詢群組詳情
PATCH  /groups/{id}              → 修改群組設定（SUPERUSER）

# 群組成員
POST   /groups/{id}/members      → 加入成員（SUPERUSER）
DELETE /groups/{id}/members/{userId}  → 移除成員（SUPERUSER）
PATCH  /groups/{id}/members/{userId}  → 修改成員角色（SUPERUSER）
```

---

## 六、Service 層邏輯重點

### 查詢「我有權限的群組」

```java
// UserService / GroupService
List<Group> findAccessibleGroups(Long userId) {
    // 1. 所有 visibility = GENERAL 的群組
    // 2. 所有 userId 在 t_group_member 裡有記錄的群組
    // 3. SUPERUSER → 所有群組
}
```

### 加入成員時的角色判斷

```java
// 加入成員時：
// - override_role 有值 → 用 override_role
// - override_role 為 null → 從 t_group.default_role 取
String effectiveRole = member.getOverrideRole() != null
    ? member.getOverrideRole()
    : group.getDefaultRole();
```
