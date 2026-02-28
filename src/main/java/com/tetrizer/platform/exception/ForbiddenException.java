package com.tetrizer.platform.exception;

/**
 * 權限不足例外 → HTTP 403 Forbidden
 * 用於專案層 RBAC 驗證失敗（@RequiresProjectRole）
 */
public class ForbiddenException extends RuntimeException {

    public ForbiddenException(String message) {
        super(message);
    }
}
