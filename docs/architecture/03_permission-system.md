# 03 權限系統設計 — RBAC 雙層架構

> 建立日期：2026-02-28

---

## 一、設計核心概念

Tetrizer 的權限系統採用**雙層 RBAC（Role-Based Access Control）**設計：

```
┌─────────────────────────────────────────────────┐
│               系統層（System Level）              │
│   User ──── SystemRole ──── Permission           │
│   決定：使用者在整個系統的身份（是否為 ADMIN）    │
│   技術：Spring Security @PreAuthorize            │
└─────────────────────────────────────────────────┘

┌─────────────────────────────────────────────────┐
│               專案層（Project Level）             │
│   User ──── ProjectMember ──── RoleInProject     │
│   決定：使用者在特定專案的身份（PM / DEV / VIEW） │
│   技術：@RequiresProjectRole + AOP               │
│                                                  │
│   同一人在 A 專案是 PM，在 B 專案可以是 VIEWER   │
└─────────────────────────────────────────────────┘
```

---

## 二、角色定義

### 系統層角色（RoleType Enum）

| 代碼 | 名稱 | 說明 |
|------|------|------|
| `ADMIN` | 管理員 | 可建立使用者、管理所有系統資料，略過所有專案層驗證 |
| `PROJECT_MANAGER` | 專案管理員 | 預設系統角色，具體權限由專案層 `roleInProject` 決定 |
| `DEVELOPER` | 開發者 | 預設系統角色 |
| `VIEWER` | 只讀檢視者 | 預設系統角色 |

### 專案層角色（ProjectMemberVo.roleInProject）

| 代碼 | 名稱 | 可執行操作 |
|------|------|---------|
| `PROJECT_MANAGER` | 專案 PM | 新增/刪除成員、管理任務、查看所有任務 |
| `DEVELOPER` | 開發者 | 建立任務、更新任務狀態、查看任務 |
| `VIEWER` | 觀察者 | 只能查看任務，不可修改 |

---

## 三、資料模型（DB Table）

### Entity 關係圖

```
t_user (使用者)
  ├── id, username, email, passwordHash
  └── ← t_user_role → t_role

t_role (系統角色)
  ├── id, code (ADMIN/PM/DEV/VIEWER), name
  └── ← t_role_permission → t_permission

t_permission (權限)
  └── id, code (CREATE_PROJECT / ASSIGN_TASK ...), description

t_project (專案)
  └── id, name, description, isActive

t_project_member (專案成員 ← 核心！)
  ├── project_id → t_project
  ├── user_id → t_user
  └── role_in_project (PROJECT_MANAGER / DEVELOPER / VIEWER)
  UNIQUE(project_id, user_id)   ← 一個人在同一專案只有一個角色
```

### SQL（供 H2 / PostgreSQL 參考）

```sql
CREATE TABLE t_user (
    id              BIGSERIAL PRIMARY KEY,
    username        VARCHAR(50)  NOT NULL UNIQUE,
    email           VARCHAR(100) NOT NULL UNIQUE,
    password_hash   VARCHAR(255) NOT NULL,
    display_name    VARCHAR(100),
    is_active       BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at      TIMESTAMP    NOT NULL,
    updated_at      TIMESTAMP,
    created_by      VARCHAR(50),
    updated_by      VARCHAR(50)
);

CREATE TABLE t_role (
    id    BIGSERIAL PRIMARY KEY,
    code  VARCHAR(30) NOT NULL UNIQUE,
    name  VARCHAR(50) NOT NULL
);

CREATE TABLE t_permission (
    id          BIGSERIAL PRIMARY KEY,
    code        VARCHAR(50) NOT NULL UNIQUE,
    description VARCHAR(200)
);

CREATE TABLE t_user_role (
    user_id BIGINT NOT NULL REFERENCES t_user(id),
    role_id BIGINT NOT NULL REFERENCES t_role(id),
    PRIMARY KEY (user_id, role_id)
);

CREATE TABLE t_role_permission (
    role_id       BIGINT NOT NULL REFERENCES t_role(id),
    permission_id BIGINT NOT NULL REFERENCES t_permission(id),
    PRIMARY KEY (role_id, permission_id)
);

CREATE TABLE t_project (
    id          BIGSERIAL PRIMARY KEY,
    name        VARCHAR(100) NOT NULL,
    description TEXT,
    is_active   BOOLEAN NOT NULL DEFAULT TRUE,
    created_at  TIMESTAMP NOT NULL,
    updated_at  TIMESTAMP,
    created_by  VARCHAR(50),
    updated_by  VARCHAR(50)
);

CREATE TABLE t_project_member (
    id               BIGSERIAL PRIMARY KEY,
    project_id       BIGINT NOT NULL REFERENCES t_project(id),
    user_id          BIGINT NOT NULL REFERENCES t_user(id),
    role_in_project  VARCHAR(30) NOT NULL,
    created_at       TIMESTAMP NOT NULL,
    updated_at       TIMESTAMP,
    created_by       VARCHAR(50),
    updated_by       VARCHAR(50),
    UNIQUE (project_id, user_id)
);
```

---

## 四、JWT 認證流程

```
【登入流程】
POST /auth/login
  Body: { username, password }

Server:
  1. UserDao.findByUsername()
  2. BCrypt 驗證密碼
  3. JwtService.generateToken(userId, username)
     → payload: { sub: userId, username, iat, exp }
  4. 回傳 { accessToken, tokenType: "Bearer", expiresIn }

【後續 API 請求流程】
  1. Client 在 Header 帶：Authorization: Bearer <accessToken>
  2. JwtFilter.doFilterInternal()：
     a. 解析 Header 取 token
     b. JwtService.isTokenValid(token)
     c. 取得 userId = JwtService.getUserIdFromToken(token)
     d. UserDetailsServiceImpl.loadUserByUsername(userId)
        → 從 DB 載入使用者與系統角色
     e. 注入 SecurityContext
  3. Controller 透過 Authentication 取得目前使用者
```

---

## 五、權限驗證層次

### 層次 1：URL 層（SecurityConfig）

```java
// 所有非白名單的請求都需要登入
.authorizeHttpRequests(auth -> auth
    .requestMatchers("/auth/**", "/swagger-ui/**").permitAll()
    .anyRequest().authenticated()
)
```

### 層次 2：系統角色層（@PreAuthorize）

```java
// 只有 ADMIN 才能建立使用者
@PreAuthorize("hasRole('ADMIN')")
public ResponseEntity<UserRes> create(...) { ... }
```

### 層次 3：專案角色層（@RequiresProjectRole + AOP）

```java
// 只有在此專案是 PM 的人才能新增成員
@RequiresProjectRole(RoleType.PROJECT_MANAGER)
public ResponseEntity<Void> addMember(@PathVariable Long projectId, ...) { ... }

// 只有在此專案是 PM 或 DEV 的人才能建立任務
@RequiresProjectRole({RoleType.PROJECT_MANAGER, RoleType.DEVELOPER})
public ResponseEntity<TaskRes> create(@PathVariable Long projectId, ...) { ... }
```

### ProjectRoleAspect 執行邏輯

```
1. 取得目前使用者 ID（from SecurityContext）
2. 從方法參數取得 projectId（@PathVariable Long projectId）
3. 查詢 t_project_member：
     SELECT * FROM t_project_member
     WHERE project_id = ? AND user_id = ?
     AND role_in_project IN (允許的角色清單)
4. 若使用者是系統 ADMIN → 略過驗證（直接放行）
5. 否則：查不到記錄 → ForbiddenException("您在此專案沒有執行該操作的權限")
```

---

## 六、各操作的權限矩陣

| 操作 | ADMIN | 專案 PM | 專案 DEV | 專案 VIEWER |
|------|:-----:|:-------:|:--------:|:-----------:|
| 建立使用者 | ✅ | ❌ | ❌ | ❌ |
| 建立專案 | ✅ | ✅（任何登入者） | ✅ | ✅ |
| 查詢我的專案清單 | ✅ | ✅ | ✅ | ✅ |
| 新增專案成員 | ✅ | ✅ | ❌ | ❌ |
| 移除專案成員 | ✅ | ✅ | ❌ | ❌ |
| 建立任務 | ✅ | ✅ | ✅ | ❌ |
| 查詢任務清單 | ✅ | ✅ | ✅ | ✅ |
| 更新任務狀態 | ✅ | ✅ | ✅ | ❌ |
| 刪除任務 | ✅ | ✅ | ❌ | ❌ |

---

## 七、未來擴充設計（預留）

### 7.1 細粒度 Permission（P3+）

若未來需要更細的權限控制，可在系統角色層加入 Permission：

```
ADMIN 角色 → [CREATE_USER, DELETE_PROJECT, VIEW_ALL_LOGS]
PM 角色    → [ASSIGN_TASK, REMOVE_MEMBER, EXPORT_REPORT]
DEV 角色   → [CREATE_TASK, UPDATE_TASK_STATUS]
VIEWER 角色 → [VIEW_TASK, VIEW_PROJECT]
```

以 `@PreAuthorize("hasAuthority('ASSIGN_TASK')")` 控制。

### 7.2 Redis 分散式鎖（@NoRepeatSubmit 升級）

```
目前：ConcurrentHashMap（單機）
升級：Redis SET NX EX（多機部署）
介面不變，只換 NoRepeatSubmitAspect 的實作
```
