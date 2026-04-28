package com.chaos.simulator.agent.model;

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
    TIMEOUT("超时", "模拟接口响应超时，延迟指定毫秒数后返回"),

    /**
     * 模拟接口拦截 - 打印入参，直接返回成功，请求不进入业务逻辑
     */
    INTERCEPT("拦截", "打印请求参数，直接返回200成功，不进入业务逻辑");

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
