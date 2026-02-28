package com.tetrizer.platform.annotation;

import com.tetrizer.platform.enumeration.user.RoleType;

import java.lang.annotation.*;

/**
 * 專案層 RBAC 驗證
 * AOP 攔截後確認目前使用者在指定專案是否具備所需角色
 *
 * 使用範例：
 *   @RequiresProjectRole({RoleType.PROJECT_MANAGER, RoleType.DEVELOPER})
 *   public ResponseEntity<TaskRes> create(@PathVariable Long projectId, ...) { ... }
 *
 * 注意：
 *   - 系統 ADMIN 角色可略過此驗證
 *   - projectIdParam 預設尋找方法參數名稱為 "projectId" 的 @PathVariable
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface RequiresProjectRole {

    /** 允許執行此操作的專案角色清單 */
    RoleType[] value();

    /** 指定哪個方法參數是 projectId，預設為 "projectId" */
    String projectIdParam() default "projectId";
}
