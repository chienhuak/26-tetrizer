package com.tetrizer.platform.constants;

/**
 * 系統常數
 */
public final class AppConstants {

    private AppConstants() {}

    // ===== JWT =====
    public static final String BEARER_PREFIX = "Bearer ";
    public static final String AUTH_HEADER = "Authorization";

    // ===== 操作日誌結果 =====
    public static final String LOG_RESULT_SUCCESS = "SUCCESS";
    public static final String LOG_RESULT_FAILED  = "FAILED";

    // ===== 系統使用者（Auditing 用）=====
    public static final String SYSTEM_USER = "system";
}
