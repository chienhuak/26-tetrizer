package com.tetrizer.platform.vo;

import jakarta.persistence.Column;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.MappedSuperclass;
import lombok.Getter;
import lombok.Setter;
import org.springframework.data.annotation.CreatedBy;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedBy;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;

/**
 * 所有 Entity 的共用父類（Auditing 欄位）
 * 由 Spring Data JPA Auditing 自動填入，不需在 Service 手動設定
 *
 * 架構重點：
 *   @MappedSuperclass → 不對映到獨立 Table，欄位合併到子類的 Table
 *   @EntityListeners(AuditingEntityListener.class) → 啟用 JPA Auditing
 *   @CreatedBy / @LastModifiedBy → 由 AuditingConfig.auditorProvider() 提供值
 */
@Getter
@Setter
@MappedSuperclass
@EntityListeners(AuditingEntityListener.class)
public abstract class BaseVo {

    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @LastModifiedDate
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @CreatedBy
    @Column(name = "created_by", updatable = false)
    private String createdBy;

    @LastModifiedBy
    @Column(name = "updated_by")
    private String updatedBy;
}
