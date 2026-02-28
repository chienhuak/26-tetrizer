package com.tetrizer.platform.exception;

/**
 * 資源不存在例外 → HTTP 404 Not Found
 * 用於找不到 User、Project、Task 等資源
 */
public class ResourceNotFoundException extends RuntimeException {

    public ResourceNotFoundException(String message) {
        super(message);
    }
}
