package com.tetrizer.platform.enumeration.task;

/**
 * 任務優先權
 * order 值越小優先權越高，用於排序
 */
public enum Priority {

    HIGH("高", 1),
    MEDIUM("中", 2),
    LOW("低", 3);

    private final String label;
    private final int order;

    Priority(String label, int order) {
        this.label = label;
        this.order = order;
    }

    public String getLabel() {
        return label;
    }

    public int getOrder() {
        return order;
    }
}
