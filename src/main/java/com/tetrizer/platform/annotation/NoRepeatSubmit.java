package com.tetrizer.platform.annotation;

import java.lang.annotation.*;

/**
 * 防重複提交
 * 同一使用者在 intervalSeconds 秒內對同一 URI 只能提交一次
 *
 * 使用範例：
 *   @NoRepeatSubmit
 *   @PostMapping("/tasks")
 *   public ResponseEntity<TaskRes> create(...) { ... }
 *
 * ⚠️ 目前使用 ConcurrentHashMap（單機），生產環境建議換成 Redis 分散式鎖
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface NoRepeatSubmit {

    /** 防重複提交的間隔秒數，預設 3 秒 */
    int intervalSeconds() default 3;
}
