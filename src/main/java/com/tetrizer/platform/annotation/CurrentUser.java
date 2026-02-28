package com.tetrizer.platform.annotation;

import java.lang.annotation.*;

/**
 * 注入目前登入的使用者 ID（Long）
 * 搭配 CurrentUserArgumentResolver 使用
 *
 * 使用範例：
 *   public ResponseEntity<?> create(@CurrentUser Long userId) { ... }
 */
@Target(ElementType.PARAMETER)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface CurrentUser {
}
