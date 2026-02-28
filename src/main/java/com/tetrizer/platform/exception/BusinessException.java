package com.tetrizer.platform.exception;

/**
 * 業務規則違反例外 → HTTP 400 Bad Request
 * 用於帳號已存在、狀態無法轉換、重複提交等業務邏輯錯誤
 */
public class BusinessException extends RuntimeException {

    public BusinessException(String message) {
        super(message);
    }
}
