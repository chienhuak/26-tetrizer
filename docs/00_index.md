# Tetrizer 設計文件索引

> 建立日期：2026-02-28

---

## 文件清單

| 文件 | 說明 |
|------|------|
| [01_requirements.md](./01_requirements.md) | 需求文件：功能模組、API 端點規劃、優先權（P0~P5） |
| [02_architecture.md](./02_architecture.md) | 架構設計：分層架構、Package 結構、VO/DTO 分離、AOP 設計 |
| [03_permission-system.md](./03_permission-system.md) | 權限系統：雙層 RBAC、JWT 流程、權限矩陣 |
| [04_data-model.md](./04_data-model.md) | 資料模型：Entity 欄位、狀態機、DTO 設計原則 |

---

## 快速導覽

### 想了解「這個系統有什麼功能」
→ [01_requirements.md](./01_requirements.md) § 四、功能模組與開發優先權

### 想了解「程式碼應該放哪裡」
→ [02_architecture.md](./02_architecture.md) § 二、Package 結構

### 想了解「權限如何設計」
→ [03_permission-system.md](./03_permission-system.md)

### 想了解「DB Table 有哪些欄位」
→ [04_data-model.md](./04_data-model.md)

### 想了解「任務狀態如何轉換」
→ [04_data-model.md](./04_data-model.md) § 四、TaskStatus 狀態機

---

## 開發進度

| 階段 | 內容 | 狀態 |
|------|------|------|
| 設計文件 | 需求 / 架構 / 權限 / 資料模型 | ✅ 完成 |
| P0 — 專案骨架 | pom.xml + package 結構 + 主程式 | ⏳ 待建立 |
| P0 — 認證系統 | JWT + Spring Security + 登入 API | ⏳ 待建立 |
| P0 — 使用者管理 | User CRUD + RBAC 初始化 | ⏳ 待建立 |
| P1 — 專案管理 | Project CRUD + 成員管理 | ⏳ 待建立 |
| P1 — 任務管理 | Task CRUD + 狀態機 | ⏳ 待建立 |
| P2 — 工作流程 | 狀態轉換規則強化 | ⏳ 待建立 |
| P3 — 關聯任務 | parent/child/blocker 關係 | ⏳ 規劃中 |
