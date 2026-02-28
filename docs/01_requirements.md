# 01 需求文件 — Tetrizer 專案管理系統

> 建立日期：2026-02-28
> 作者：設計學習記錄

---

## 一、系統背景

Tetrizer 是一個以「學習系統架構設計」為目的而建立的專案管理系統（Issue Tracker）。
設計上參考 `rdss_backend_api_new` 的分層架構風格，並逐步加入各架構層次的設計模式。

---

## 二、技術棧

| 項目 | 選擇 |
|------|------|
| 語言 | Java 17 |
| 框架 | Spring Boot 3.3.x |
| ORM | Spring Data JPA + Hibernate |
| 安全 | Spring Security 6 + JWT (jjwt 0.12.x) |
| 驗證 | Spring Validation (jakarta.validation) |
| 快取 | Spring Cache (本地 ConcurrentHashMap，未來可換 Redis) |
| 文件 | SpringDoc OpenAPI (Swagger UI) |
| 資料庫 | H2（本地開發）/ PostgreSQL（SIT / Prod） |
| 建構 | Maven |

---

## 三、架構學習目標

以下是本專案主要要示範的架構模式：

| 目標 | 說明 | 對應實作 |
|------|------|---------|
| **分層架構** | Controller → Service → DAO（Repository）| 每個模組都嚴格分層 |
| **自訂 Annotation + AOP** | 橫切關注點（日誌、防重複提交、專案角色驗證）| `@LogAnnotation`、`@NoRepeatSubmit`、`@RequiresProjectRole` |
| **VO / DTO 分離** | DB Entity 與前端傳輸物件完全分開 | `vo/` 對映 DB，`dto/` 對映 API |
| **多環境設定** | local / sit / prod 各自獨立設定 | `application-{env}.yml` |
| **Interface 元件化** | Service 間共用邏輯抽離到 Component | `PermissionChecker`（預計） |
| **RBAC 權限設計** | 系統層 + 專案層雙層權限 | 詳見 `03_permission-system.md` |
| **JPA 狀態機** | TaskStatus 狀態轉換由 Enum 自行管理 | `TaskStatus.canTransitTo()` |

---

## 四、功能模組與開發優先權

| 優先權 | 功能模組 | 核心說明 |
|--------|---------|---------|
| **P0** | 多角色權限（RBAC） | 核心系統，決定誰能做什麼、誰能看到什麼；必須先建立，所有後續模組依賴 |
| **P1** | 任務記錄 & 留言 | 任務的 CRUD + 留言討論功能，讓 issue 能追蹤歷史與溝通 |
| **P1** | 任務進度追蹤 | open / pending / reopen / verified / toVerify / closed-fixed / closed-unfixable 等狀態管理 |
| **P2** | 優先權標記功能 | 高 / 中 / 低，或自訂優先權，影響排序與看板顯示 |
| **P2** | 指派任務功能 | 讓特定角色（assignee）接手 issue |
| **P2** | 工作流程管理 | 定義狀態流轉規則（open → closed 等），可用狀態機抽象化 |
| **P3** | 關聯任務標記功能 | 支援 issue 之間的 parent/child、blocker/related 關係 |
| **P3** | 開設任務群組功能 | 將多個任務歸類到群組，方便權限、通知和統計管理 |
| **P3** | 檔案上傳 + 共享 | 上傳附件並控制權限，可支援本地端或雲端存儲 |
| **P4** | 匯出 / 同步功能 | Excel / PDF，支援即時更新或手動匯出 |
| **P5** | 專案進度看板 | Kanban / 總覽圖表，提供高階視覺化管理 |

---

## 五、系統邊界

### 5.1 本系統負責

- 使用者認證（JWT 登入）
- 多角色權限控制（RBAC）
- 專案、任務、成員管理
- 操作日誌記錄

### 5.2 本系統暫不負責（未來擴充）

- 即時通知（WebSocket / 推播）
- 行事曆整合
- CI/CD 整合（GitHub Actions、Jenkins）
- 多語系 i18n

---

## 六、API 端點規劃（P0 ~ P2）

```
POST   /auth/login                          → 登入取得 JWT
POST   /users                               → 建立使用者（ADMIN）
GET    /users/{id}                          → 查詢使用者

POST   /projects                            → 建立專案
GET    /projects/my                         → 查詢我的專案清單
GET    /projects/{id}                       → 查詢專案詳情
POST   /projects/{id}/members               → 新增專案成員（PM 權限）
DELETE /projects/{id}/members/{userId}      → 移除成員（PM 權限）

POST   /projects/{projectId}/tasks          → 建立任務（PM / DEV）
GET    /projects/{projectId}/tasks          → 查詢任務清單
GET    /projects/{projectId}/tasks/{id}     → 查詢任務詳情
PATCH  /projects/{projectId}/tasks/{id}/status   → 更新任務狀態（狀態機）
PUT    /projects/{projectId}/tasks/{id}     → 修改任務內容
DELETE /projects/{projectId}/tasks/{id}    → 刪除任務（PM 權限）
```
