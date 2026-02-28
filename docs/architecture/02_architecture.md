# 02 架構設計文件 — Tetrizer 專案管理系統

> 建立日期：2026-02-28

---

## 一、分層架構總覽

```
Client
  │
  ▼
┌─────────────────────────────┐
│     Controller Layer         │  ← 接收 HTTP 請求，轉發給 Service
│  (controller/)               │     使用 @RestController、@Tag（Swagger）
│  標注：@LogAnnotation         │     不含任何業務邏輯
│        @NoRepeatSubmit       │
│        @RequiresProjectRole  │
└──────────────┬──────────────┘
               │
               ▼
┌─────────────────────────────┐
│      Service Layer           │  ← 核心業務邏輯
│  (service/)                  │     @Transactional 管理
│                              │     VO ↔ DTO 轉換在此層完成
└──────────────┬──────────────┘
               │
         ┌─────┴──────┐
         ▼            ▼
┌──────────────┐  ┌──────────────┐
│  DAO Layer   │  │  Component   │  ← 跨 Service 共用邏輯
│  (dao/)      │  │  (component/)│     如 PermissionChecker
│  JPA Repos   │  └──────────────┘
└──────────────┘
         │
         ▼
┌─────────────────────────────┐
│     Database                 │
│  H2（local）/ PostgreSQL     │
└─────────────────────────────┘
```

### 橫切關注點（AOP 層）

```
所有層都被 Aspect 橫切：
  LogAspect           → @LogAnnotation  → 自動記錄操作日誌
  NoRepeatSubmitAspect → @NoRepeatSubmit → 防止重複提交
  ProjectRoleAspect   → @RequiresProjectRole → 專案角色驗證
```

---

## 二、Package 結構

```
com.tetrizer.platform
│
├── annotation/                  ← 自訂 Annotation（標記）
│   ├── CurrentUser.java         ← 注入目前登入使用者（@CurrentUser）
│   ├── LogAnnotation.java       ← 操作日誌標記
│   ├── NoRepeatSubmit.java      ← 防重複提交標記
│   └── RequiresProjectRole.java ← 專案層 RBAC 標記
│
├── aspect/                      ← AOP 實作
│   ├── LogAspect.java           ← 攔截 @LogAnnotation，寫入操作日誌
│   ├── NoRepeatSubmitAspect.java← 攔截 @NoRepeatSubmit，內存鎖防重
│   └── ProjectRoleAspect.java   ← 攔截 @RequiresProjectRole，查 ProjectMember
│
├── config/                      ← Spring 設定
│   ├── AuditingConfig.java      ← JPA Auditing（createdBy / updatedBy）
│   ├── handler/
│   │   └── GlobalExceptionHandler.java  ← 全域例外攔截
│   ├── properties/
│   │   └── JwtProperties.java           ← JWT 設定對映（@ConfigurationProperties）
│   └── security/
│       ├── SecurityConfig.java          ← Spring Security 設定
│       ├── JwtFilter.java               ← JWT 請求過濾器
│       ├── JwtService.java              ← Token 生成 / 驗證
│       └── UserDetailsServiceImpl.java  ← 載入使用者（from DB）
│
├── constants/                   ← 系統常數
│   └── AppConstants.java
│
├── controller/                  ← REST API 入口
│   ├── auth/
│   │   └── AuthController.java          ← POST /auth/login
│   ├── project/
│   │   └── ProjectController.java       ← /projects
│   ├── task/
│   │   └── TaskController.java          ← /projects/{id}/tasks
│   └── user/
│       └── UserController.java          ← /users
│
├── dao/                         ← JPA Repository（資料存取）
│   ├── log/
│   │   └── OperationLogDao.java
│   ├── project/
│   │   ├── ProjectDao.java
│   │   └── ProjectMemberDao.java
│   ├── task/
│   │   └── TaskDao.java
│   └── user/
│       ├── UserDao.java
│       └── RoleDao.java
│
├── dto/                         ← Data Transfer Object（前端輸入/輸出）
│   ├── auth/
│   │   ├── LoginReq.java        ← 登入請求
│   │   └── TokenRes.java        ← Token 回應
│   ├── project/
│   │   ├── CreateProjectReq.java
│   │   ├── AddMemberReq.java
│   │   └── ProjectRes.java
│   ├── task/
│   │   ├── CreateTaskReq.java
│   │   ├── UpdateTaskStatusReq.java
│   │   └── TaskRes.java
│   └── user/
│       ├── CreateUserReq.java
│       └── UserRes.java
│
├── enumeration/                 ← 業務 Enum
│   ├── task/
│   │   ├── TaskStatus.java      ← 含狀態機 canTransitTo()
│   │   └── Priority.java
│   └── user/
│       └── RoleType.java        ← ADMIN / PROJECT_MANAGER / DEVELOPER / VIEWER
│
├── exception/                   ← 自訂例外
│   ├── BusinessException.java   → HTTP 400
│   ├── ForbiddenException.java  → HTTP 403
│   └── ResourceNotFoundException.java → HTTP 404
│
├── service/                     ← 業務邏輯
│   ├── auth/
│   │   └── AuthService.java
│   ├── project/
│   │   └── ProjectService.java
│   ├── task/
│   │   └── TaskService.java
│   └── user/
│       └── UserService.java
│
├── vo/                          ← JPA Entity（對映 DB Table）
│   ├── BaseVo.java              ← 共用欄位：createdAt / updatedAt / createdBy / updatedBy
│   ├── log/
│   │   └── OperationLogVo.java  ← t_operation_log
│   ├── project/
│   │   ├── ProjectVo.java       ← t_project
│   │   └── ProjectMemberVo.java ← t_project_member（專案層角色）
│   ├── task/
│   │   └── TaskVo.java          ← t_task
│   └── user/
│       ├── UserVo.java          ← t_user
│       ├── RoleVo.java          ← t_role（系統層角色）
│       └── PermissionVo.java    ← t_permission
│
└── utils/                       ← 工具類
    └── DateTimeUtils.java
```

---

## 三、VO / DTO 分離設計說明

### 設計原則

```
VO（Value Object / JPA Entity）
  → 對映資料庫 Table，有 @Entity、@Table、@Column
  → 欄位完整，包含 DB 細節（如 passwordHash、外鍵）
  → 只在 Service 層以下使用，禁止直接回傳到 Controller

DTO（Data Transfer Object）
  → 對映 API 輸入（Req）或輸出（Res）
  → Req 有 @Valid 驗證（@NotBlank、@Email 等）
  → Res 只揭露必要欄位，不含敏感資訊（如密碼、內部 ID）
```

### 範例對比

```java
// VO（DB 層）
class UserVo {
    Long id;
    String username;
    String email;
    String passwordHash;    // ← 敏感欄位，不可外洩
    Set<RoleVo> roles;      // ← 懶載入關聯
    LocalDateTime createdAt;
}

// DTO Req（前端輸入）
class CreateUserReq {
    @NotBlank String username;
    @Email String email;
    @NotBlank String password;  // ← 純文字密碼，只用於 Service 層加密
    String displayName;
}

// DTO Res（前端輸出）
class UserRes {
    Long id;
    String username;
    String email;
    String displayName;
    // ← 沒有 passwordHash，沒有 roles 細節
}
```

---

## 四、AOP 設計說明

### 4.1 @LogAnnotation — 操作日誌

```
使用方式：
  @LogAnnotation(jobName = "建立任務", operation = "新增")
  public ResponseEntity<TaskRes> create(...) { ... }

AOP 攔截流程：
  1. 解析 @LogAnnotation 取得 jobName、operation
  2. 從 SecurityContextHolder 取得操作者
  3. 呼叫原方法
  4. 不論成功或失敗都寫入 t_operation_log
```

### 4.2 @NoRepeatSubmit — 防重複提交

```
使用方式：
  @NoRepeatSubmit(intervalSeconds = 3)
  public ResponseEntity<TaskRes> create(...) { ... }

AOP 攔截流程：
  1. Key = userId + ":" + URI
  2. 查 ConcurrentHashMap 是否在 intervalSeconds 內已提交
  3. 若已提交 → 丟出 BusinessException("請勿重複提交")
  4. 否則記錄時間戳，執行原方法，完成後移除鎖

  ⚠️ 生產環境建議換成 Redis 分散式鎖（@NoRepeatSubmit 介面不變，換實作）
```

### 4.3 @RequiresProjectRole — 專案層 RBAC

```
使用方式：
  @RequiresProjectRole({RoleType.PROJECT_MANAGER, RoleType.DEVELOPER})
  public ResponseEntity<TaskRes> create(@PathVariable Long projectId, ...) { ... }

AOP 攔截流程：
  1. 從 Authentication 取得目前使用者 ID
  2. 從方法參數取得 projectId（預設取名為 "projectId" 的參數）
  3. 查 t_project_member 確認該使用者在此專案是否具有允許的角色
  4. 系統 ADMIN 可略過專案層驗證
  5. 無權限 → ForbiddenException("您在此專案沒有執行該操作的權限")
```

---

## 五、多環境設定設計

```
application.yml          ← 共用設定（pageable、jackson、actuator）
application-local.yml    ← H2 記憶體資料庫 + ddl-auto: create-drop
application-sit.yml      ← PostgreSQL，從環境變數讀取 ${DB_URL}
application-prod.yml     ← PostgreSQL，ddl-auto: none（禁止自動建表）
```

### 環境變數（SIT / Prod 必填）

| 環境變數 | 說明 |
|---------|------|
| `DB_URL` | PostgreSQL JDBC URL |
| `DB_USER` | 資料庫帳號 |
| `DB_PASSWORD` | 資料庫密碼 |
| `JWT_SECRET` | JWT 簽名金鑰（至少 32 字元） |

---

## 六、例外處理策略

| 例外類型 | HTTP 狀態碼 | 使用場景 |
|---------|------------|---------|
| `BusinessException` | 400 | 業務規則違反（如帳號已存在、狀態無法轉換） |
| `ForbiddenException` | 403 | 權限不足 |
| `ResourceNotFoundException` | 404 | 資源不存在 |
| `MethodArgumentNotValidException` | 400 | 輸入驗證失敗（@Valid） |
| `Exception`（fallback） | 500 | 未預期錯誤，log 後回傳通用訊息 |
