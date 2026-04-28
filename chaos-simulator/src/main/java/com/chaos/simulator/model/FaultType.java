package com.chaos.simulator.model;

/**
 * 故障类型枚举
 */
public enum FaultType {

    /**
     * 模拟服务宕机 - 直接返回503
     */
    DOWNTIME("宕机", "模拟服务不可用，直接返回503"),

    /**
     * 模拟接口超时 - 延迟指定时间后响应
     */
    TIMEOUT("超时", "模拟接口响应超时，延迟指定毫秒数后返回");

    private final String label;
    private final String description;

    FaultType(String label, String description) {
        this.label = label;
        this.description = description;
    }

    public String getLabel() {
        return label;
    }

    public String getDescription() {
        return description;
    }
}
