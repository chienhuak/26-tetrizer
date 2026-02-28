# 04 資料模型設計 — Tetrizer

> 建立日期：2026-02-28

---

## 一、Entity 總覽

| Entity（Java） | Table（DB） | 說明 |
|---------------|------------|------|
| `BaseVo` | — | 抽象父類，共用 createdAt / updatedAt / createdBy / updatedBy |
| `UserVo` | `t_user` | 使用者 |
| `RoleVo` | `t_role` | 系統角色 |
| `PermissionVo` | `t_permission` | 細粒度權限（P3+ 使用） |
| `ProjectVo` | `t_project` | 專案 |
| `ProjectMemberVo` | `t_project_member` | 使用者在專案的角色（核心） |
| `TaskVo` | `t_task` | 任務 |
| `OperationLogVo` | `t_operation_log` | 操作日誌（由 AOP 自動寫入） |

---

## 二、Entity 欄位設計

### BaseVo（抽象父類）

```java
@MappedSuperclass
@EntityListeners(AuditingEntityListener.class)
public abstract class BaseVo {
    @CreatedDate  LocalDateTime createdAt;   // 建立時間（JPA Auditing 自動填入）
    @LastModifiedDate  LocalDateTime updatedAt;   // 最後修改時間
    @CreatedBy    String createdBy;           // 建立者（從 SecurityContext 取）
    @LastModifiedBy String updatedBy;         // 最後修改者
}
```

### UserVo → t_user

| 欄位 | 類型 | 說明 |
|------|------|------|
| id | BIGSERIAL | 主鍵 |
| username | VARCHAR(50) UNIQUE | 登入帳號 |
| email | VARCHAR(100) UNIQUE | Email |
| passwordHash | VARCHAR(255) | BCrypt 加密密碼 |
| displayName | VARCHAR(100) | 顯示名稱 |
| isActive | BOOLEAN DEFAULT TRUE | 帳號狀態 |
| （繼承）| — | createdAt, updatedAt, createdBy, updatedBy |

關聯：
- ManyToMany → `t_role`（透過 `t_user_role`）

### RoleVo → t_role

| 欄位 | 類型 | 說明 |
|------|------|------|
| id | BIGSERIAL | 主鍵 |
| code | VARCHAR(30) UNIQUE | RoleType Enum（ADMIN/PM/DEV/VIEWER） |
| name | VARCHAR(50) | 顯示名稱 |

關聯：
- ManyToMany → `t_permission`（透過 `t_role_permission`）

### PermissionVo → t_permission

| 欄位 | 類型 | 說明 |
|------|------|------|
| id | BIGSERIAL | 主鍵 |
| code | VARCHAR(50) UNIQUE | 如 CREATE_PROJECT / ASSIGN_TASK |
| description | VARCHAR(200) | 說明 |

### ProjectVo → t_project

| 欄位 | 類型 | 說明 |
|------|------|------|
| id | BIGSERIAL | 主鍵 |
| name | VARCHAR(100) | 專案名稱 |
| description | TEXT | 專案說明 |
| isActive | BOOLEAN DEFAULT TRUE | 是否啟用 |
| （繼承）| — | createdAt, updatedAt, createdBy, updatedBy |

### ProjectMemberVo → t_project_member（核心 Entity）

| 欄位 | 類型 | 說明 |
|------|------|------|
| id | BIGSERIAL | 主鍵 |
| project_id | FK → t_project | 所屬專案 |
| user_id | FK → t_user | 成員 |
| roleInProject | VARCHAR(30) | RoleType Enum（PM/DEV/VIEWER） |
| （繼承）| — | createdAt, updatedAt, createdBy, updatedBy |

約束：UNIQUE(project_id, user_id) — 同一人在同一專案只有一個角色

### TaskVo → t_task

| 欄位 | 類型 | 說明 |
|------|------|------|
| id | BIGSERIAL | 主鍵 |
| project_id | FK → t_project | 所屬專案 |
| title | VARCHAR(200) | 任務標題 |
| description | TEXT | 任務詳細說明 |
| status | VARCHAR(30) | TaskStatus Enum（含狀態機） |
| priority | VARCHAR(20) | Priority Enum（HIGH/MEDIUM/LOW） |
| assignee_id | FK → t_user | 指派對象（可為 null） |
| （繼承）| — | createdAt, updatedAt, createdBy, updatedBy |

### OperationLogVo → t_operation_log

| 欄位 | 類型 | 說明 |
|------|------|------|
| id | BIGSERIAL | 主鍵 |
| jobName | VARCHAR(100) | 作業名稱（from @LogAnnotation） |
| operation | VARCHAR(50) | 新增 / 修改 / 刪除 / 查詢 |
| operatorId | BIGINT | 操作者 ID |
| operatorName | VARCHAR(50) | 操作者名稱 |
| result | VARCHAR(20) | SUCCESS / FAILED |
| errorMessage | TEXT | 失敗時的錯誤訊息 |
| operatedAt | TIMESTAMP | 操作時間 |

---

## 三、DTO 設計原則

### Req（輸入）— 有驗證

```java
// 必填欄位用 @NotBlank / @NotNull
// 格式驗證用 @Email / @Pattern
// 範圍驗證用 @Min / @Max / @Size

class CreateTaskReq {
    @NotBlank(message = "任務標題不可為空")
    String title;

    String description;                              // 非必填
    Priority priority = Priority.MEDIUM;             // 有預設值
    Long assigneeId;                                 // 非必填，指派對象
}
```

### Res（輸出）— 精選欄位

```java
// 用 @Builder 方便建構
// 不含 passwordHash 等敏感欄位
// 對 Enum 同時提供 code 和 label（方便前端顯示）

class TaskRes {
    Long id;
    String title;
    TaskStatus status;       // Enum code（前端可用於邏輯判斷）
    String statusLabel;      // 中文顯示（前端直接顯示）
    Priority priority;
    String priorityLabel;
    Long assigneeId;
    String assigneeName;     // 避免前端再查一次使用者
    LocalDateTime createdAt;
}
```

---

## 四、TaskStatus 狀態機

### 狀態定義

| 狀態碼 | 中文 | 說明 |
|--------|------|------|
| `OPEN` | 待處理 | 任務剛建立 |
| `PENDING` | 待確認 | 等待確認可否進行 |
| `IN_PROGRESS` | 處理中 | 正在執行 |
| `TO_VERIFY` | 待驗收 | 完成，等待驗收 |
| `REOPEN` | 重新開啟 | 驗收不通過，重新處理 |
| `CLOSED_FIXED` | 已關閉-修復 | 驗收通過，正常關閉 |
| `CLOSED_UNFIXABLE` | 已關閉-無法修復 | 評估後無法修復，強制關閉 |

### 合法轉換規則

```
OPEN           → IN_PROGRESS, PENDING, CLOSED_UNFIXABLE
PENDING        → OPEN, IN_PROGRESS
IN_PROGRESS    → TO_VERIFY, PENDING
TO_VERIFY      → CLOSED_FIXED, REOPEN
REOPEN         → IN_PROGRESS
CLOSED_FIXED   → （終態，不可再轉換）
CLOSED_UNFIXABLE → （終態，不可再轉換）
```

### 狀態流轉圖

```
OPEN ──────────────────────────────────── CLOSED_UNFIXABLE
 │
 ├──→ IN_PROGRESS ──→ TO_VERIFY ──→ CLOSED_FIXED
 │         ↑               │
 │         │           REOPEN
 │         │               │
 └──→ PENDING ←────────────┘
         │
         └──→ IN_PROGRESS
```

---

## 五、初始化資料（DataInitializer）

系統啟動時自動建立預設角色：

```java
// local 環境使用 CommandLineRunner 初始化：
roles:
  - code: ADMIN,   name: 管理員
  - code: PROJECT_MANAGER, name: 專案管理員
  - code: DEVELOPER, name: 開發者
  - code: VIEWER,  name: 只讀檢視者

預設管理員帳號（local only）:
  username: admin
  email: admin@tetrizer.local
  password: Admin@1234（BCrypt 加密後存入）
  role: ADMIN
```
