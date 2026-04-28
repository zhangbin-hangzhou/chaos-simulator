package com.chaos.simulator.model;

import java.time.LocalDateTime;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;

/**
 * 故障规则实体
 */
public class FaultRule {

    private static final AtomicLong ID_GENERATOR = new AtomicLong(System.currentTimeMillis());

    /** 规则唯一ID */
    private String id;

    /** 目标项目名称 */
    private String projectName;

    /** URL匹配模式 (Ant风格，如 /api/user/**) */
    private String urlPattern;

    /** 故障类型 */
    private FaultType faultType;

    /** 超时时间(毫秒)，仅TIMEOUT类型有效 */
    private Long timeoutMs;

    /** 是否启用 */
    private boolean enabled;

    /** 创建时间 */
    private LocalDateTime createTime;

    /** 更新时间 */
    private LocalDateTime updateTime;

    public FaultRule() {
    }

    public FaultRule(String projectName, String urlPattern, FaultType faultType, Long timeoutMs) {
        this.id = String.valueOf(ID_GENERATOR.incrementAndGet());
        this.projectName = projectName;
        this.urlPattern = urlPattern;
        this.faultType = faultType;
        this.timeoutMs = timeoutMs;
        this.enabled = true;
        this.createTime = LocalDateTime.now();
        this.updateTime = LocalDateTime.now();
    }

    // ========== Getters & Setters ==========

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getProjectName() {
        return projectName;
    }

    public void setProjectName(String projectName) {
        this.projectName = projectName;
    }

    public String getUrlPattern() {
        return urlPattern;
    }

    public void setUrlPattern(String urlPattern) {
        this.urlPattern = urlPattern;
    }

    public FaultType getFaultType() {
        return faultType;
    }

    public void setFaultType(FaultType faultType) {
        this.faultType = faultType;
    }

    public Long getTimeoutMs() {
        return timeoutMs;
    }

    public void setTimeoutMs(Long timeoutMs) {
        this.timeoutMs = timeoutMs;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public LocalDateTime getCreateTime() {
        return createTime;
    }

    public void setCreateTime(LocalDateTime createTime) {
        this.createTime = createTime;
    }

    public LocalDateTime getUpdateTime() {
        return updateTime;
    }

    public void setUpdateTime(LocalDateTime updateTime) {
        this.updateTime = updateTime;
    }
}
