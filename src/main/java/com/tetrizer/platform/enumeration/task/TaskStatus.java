package com.tetrizer.platform.enumeration.task;

import java.util.Map;
import java.util.Set;

/**
 * 任務狀態（含狀態機）
 *
 * 狀態轉換圖：
 *   OPEN → IN_PROGRESS, PENDING, CLOSED_UNFIXABLE
 *   PENDING → OPEN, IN_PROGRESS
 *   IN_PROGRESS → TO_VERIFY, PENDING
 *   TO_VERIFY → CLOSED_FIXED, REOPEN
 *   REOPEN → IN_PROGRESS
 *   CLOSED_FIXED → （終態）
 *   CLOSED_UNFIXABLE → （終態）
 *
 * 使用 canTransitTo() 在 Service 層驗證狀態轉換是否合法
 */
public enum TaskStatus {

    OPEN("待處理"),
    PENDING("待確認"),
    IN_PROGRESS("處理中"),
    TO_VERIFY("待驗收"),
    REOPEN("重新開啟"),
    CLOSED_FIXED("已關閉-修復"),
    CLOSED_UNFIXABLE("已關閉-無法修復");

    private final String label;

    // 狀態機：定義每個狀態可以轉換到哪些狀態
    private static final Map<TaskStatus, Set<TaskStatus>> TRANSITIONS = Map.of(
            OPEN,             Set.of(IN_PROGRESS, PENDING, CLOSED_UNFIXABLE),
            PENDING,          Set.of(OPEN, IN_PROGRESS),
            IN_PROGRESS,      Set.of(TO_VERIFY, PENDING),
            TO_VERIFY,        Set.of(CLOSED_FIXED, REOPEN),
            REOPEN,           Set.of(IN_PROGRESS),
            CLOSED_FIXED,     Set.of(),
            CLOSED_UNFIXABLE, Set.of()
    );

    TaskStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    /**
     * 驗證狀態轉換是否合法
     * 在 TaskService 中呼叫，非法轉換會丟出 BusinessException
     */
    public boolean canTransitTo(TaskStatus next) {
        return TRANSITIONS.getOrDefault(this, Set.of()).contains(next);
    }
}
