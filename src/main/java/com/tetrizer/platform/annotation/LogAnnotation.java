package com.tetrizer.platform.annotation;

import java.lang.annotation.*;

/**
 * 操作日誌標記
 * AOP 攔截後自動將操作記錄寫入 t_operation_log
 *
 * 使用範例：
 *   @LogAnnotation(jobName = "建立任務", operation = "新增")
 *   public ResponseEntity<TaskRes> create(...) { ... }
 */
@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface LogAnnotation {

    /** 作業名稱（顯示於日誌的 job_name 欄位） */
    String jobName();

    /** 操作類型：新增 / 修改 / 刪除 / 查詢 */
    String operation();

    /** 補充說明（選填） */
    String description() default "";
}
