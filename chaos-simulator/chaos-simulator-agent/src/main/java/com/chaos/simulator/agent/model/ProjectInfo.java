package com.chaos.simulator.agent.model;

/**
 * 项目信息 - 用于向Console注册
 */
public class ProjectInfo {

    /** 项目名称 (spring.application.name) */
    private String projectName;

    /** 项目访问地址 (http://host:port) */
    private String baseUrl;

    /** 项目描述 */
    private String description;

    /** 是否在线 */
    private boolean online;

    public ProjectInfo() {
    }

    public ProjectInfo(String projectName, String baseUrl) {
        this.projectName = projectName;
        this.baseUrl = baseUrl;
        this.online = true;
    }

    public String getProjectName() { return projectName; }
    public void setProjectName(String projectName) { this.projectName = projectName; }
    public String getBaseUrl() { return baseUrl; }
    public void setBaseUrl(String baseUrl) { this.baseUrl = baseUrl; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public boolean isOnline() { return online; }
    public void setOnline(boolean online) { this.online = online; }
}
