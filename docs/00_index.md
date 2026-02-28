# Tetrizer 設計文件索引

> 最後更新：2026-02-28

---

## 整體架構文件（architecture/）

> 說明「為什麼這樣設計」，定義系統邊界與基礎原則，不常變動。

| 文件 | 說明 |
|------|------|
| [01_requirements.md](./architecture/01_requirements.md) | 需求文件：功能模組、API 端點規劃、優先權（P0~P5） |
| [02_architecture.md](./architecture/02_architecture.md) | 分層架構、Package 結構、VO/DTO 分離、AOP 設計 |
| [03_permission-system.md](./architecture/03_permission-system.md) | RBAC 雙層設計（身份層 + 任務層）整體說明 |
| [04_data-model.md](./architecture/04_data-model.md) | Entity 總覽、VO/DTO 設計原則 |

---

## 功能模組文件（modules/）

> 說明「這個功能怎麼做」，開發時持續更新，每個模組獨立一份。

| 文件 | 模組 | 優先權 | 狀態 |
|------|------|--------|------|
| [M01_auth.md](./modules/M01_auth.md) | JWT 認證 / 登入流程 | P0 | ⏳ 待撰寫 |
| [M02_user-group.md](./modules/M02_user-group.md) | 使用者 + 群組管理 | P0 | ✅ 完成 |
| [M03_issue.md](./modules/M03_issue.md) | Issue CRUD + 狀態機 | P1 | ⏳ 待撰寫 |
| [M04_participant.md](./modules/M04_participant.md) | Issue 角色分配（opener/reporter/assignee…） | P0 | ✅ 完成 |
| [M05_notification.md](./modules/M05_notification.md) | reporter/notifier 異動通知機制 | P2 | ⏳ 待撰寫 |
| [M06_comment.md](./modules/M06_comment.md) | Issue 留言討論 | P1 | ⏳ 待撰寫 |
| [M07_issue-relation.md](./modules/M07_issue-relation.md) | parent/child/blocker 關聯任務 | P3 | ⏳ 待撰寫 |
| [M08_export.md](./modules/M08_export.md) | Excel / PDF 匯出 | P4 | ⏳ 待撰寫 |

---

## 開發進度

| 階段 | 內容 | 狀態 |
|------|------|------|
| 設計文件 | 整體架構 4 份 | ✅ 完成 |
| 設計文件 | 模組文件 M02、M04 | ✅ 完成 |
| P0 — 專案骨架 | pom.xml + package 結構 + 主程式 | ✅ 完成 |
| P0 — 基礎型別 | Annotation / Enum / Exception | ✅ 完成 |
| P0 — VO / DAO / Service / Controller | 等待 Table 設計確認後進行 | ⏳ 待開始 |
