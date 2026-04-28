package com.chaos.simulator.console.registry;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * 项目注册中心 - 管理所有注册的Agent项目，监控心跳
 */
@Component
public class ProjectRegistry {

    private static final Logger log = LoggerFactory.getLogger(ProjectRegistry.class);

    /** 注册的项目信息 */
    private final Map<String, ProjectEntry> projects = new ConcurrentHashMap<>();

    /** 心跳超时时间: 30秒 */
    private static final long HEARTBEAT_TIMEOUT_MS = 30_000L;

    /**
     * 注册项目
     */
    public void register(ProjectEntry entry) {
        entry.setLastHeartbeat(System.currentTimeMillis());
        entry.setOnline(true);
        entry.setRegisterTime(LocalDateTime.now());
        projects.put(entry.getProjectName(), entry);
        log.info("[Console] 项目已注册: name={}, url={}", entry.getProjectName(), entry.getBaseUrl());
    }

    /**
     * 更新心跳
     */
    public boolean heartbeat(String projectName, String baseUrl) {
        ProjectEntry entry = projects.get(projectName);
        if (entry != null) {
            entry.setLastHeartbeat(System.currentTimeMillis());
            entry.setOnline(true);
            if (baseUrl != null) entry.setBaseUrl(baseUrl);
            return true;
        }
        return false;
    }

    /**
     * 注销项目
     */
    public void unregister(String projectName) {
        ProjectEntry removed = projects.remove(projectName);
        if (removed != null) {
            log.info("[Console] 项目已注销: {}", projectName);
        }
    }

    /**
     * 获取所有已注册项目
     */
    public List<ProjectEntry> getAllProjects() {
        return new ArrayList<>(projects.values());
    }

    /**
     * 获取在线项目列表
     */
    public List<ProjectEntry> getOnlineProjects() {
        return projects.values().stream()
                .filter(ProjectEntry::isOnline)
                .collect(Collectors.toList());
    }

    /**
     * 心跳超时检测 - 每15秒检查一次
     */
    @Scheduled(fixedDelay = 15000)
    public void checkHeartbeat() {
        long now = System.currentTimeMillis();
        for (ProjectEntry entry : projects.values()) {
            if (entry.isOnline() && (now - entry.getLastHeartbeat()) > HEARTBEAT_TIMEOUT_MS) {
                entry.setOnline(false);
                log.warn("[Console] 项目心跳超时，已标记离线: {}", entry.getProjectName());
            }
        }
    }

    /**
     * 项目注册信息
     */
    public static class ProjectEntry {
        private String projectName;
        private String baseUrl;
        private String description;
        private boolean online;
        private long lastHeartbeat;
        private LocalDateTime registerTime;

        public ProjectEntry() {}
        public ProjectEntry(String projectName, String baseUrl) {
            this.projectName = projectName;
            this.baseUrl = baseUrl;
            this.online = true;
            this.lastHeartbeat = System.currentTimeMillis();
            this.registerTime = LocalDateTime.now();
        }

        public String getProjectName() { return projectName; }
        public void setProjectName(String projectName) { this.projectName = projectName; }
        public String getBaseUrl() { return baseUrl; }
        public void setBaseUrl(String baseUrl) { this.baseUrl = baseUrl; }
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
        public boolean isOnline() { return online; }
        public void setOnline(boolean online) { this.online = online; }
        public long getLastHeartbeat() { return lastHeartbeat; }
        public void setLastHeartbeat(long lastHeartbeat) { this.lastHeartbeat = lastHeartbeat; }
        public LocalDateTime getRegisterTime() { return registerTime; }
        public void setRegisterTime(LocalDateTime registerTime) { this.registerTime = registerTime; }
    }
}
