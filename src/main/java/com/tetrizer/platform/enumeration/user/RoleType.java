package com.tetrizer.platform.enumeration.user;

/**
 * 角色類型（同時用於系統層和專案層）
 *
 * 系統層：User → t_user_role → t_role（決定能否呼叫特定 API）
 * 專案層：t_project_member.roleInProject（決定在特定專案能做什麼）
 */
public enum RoleType {

    //待定義
    ADMIN("管理員"),
    VIEWER("只讀檢視者");

    private final String label;

    RoleType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
