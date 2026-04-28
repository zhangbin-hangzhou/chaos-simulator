package com.chaos.simulator.console.controller;

import com.chaos.simulator.console.registry.ProjectRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.*;

/**
 * 注册中心 REST API - 供Agent项目注册、心跳、注销
 */
@RestController
@RequestMapping("/chaos/api/registry")
@CrossOrigin(origins = "*")
public class RegistryController {

    private static final Logger log = LoggerFactory.getLogger(RegistryController.class);

    @Autowired
    private ProjectRegistry projectRegistry;

    /**
     * 项目注册
     */
    @PostMapping("/register")
    public ResponseEntity<Map<String, Object>> register(@RequestBody Map<String, String> body) {
        String projectName = body.getOrDefault("projectName", "unknown");
        String baseUrl = body.getOrDefault("baseUrl", "");
        String description = body.getOrDefault("description", "");

        ProjectRegistry.ProjectEntry entry = new ProjectRegistry.ProjectEntry(projectName, baseUrl);
        entry.setDescription(description);
        projectRegistry.register(entry);

        Map<String, Object> result = new HashMap<>();
        result.put("code", 200);
        result.put("message", "注册成功");
        return ResponseEntity.ok(result);
    }

    /**
     * 心跳上报
     */
    @PostMapping("/heartbeat")
    public ResponseEntity<Map<String, Object>> heartbeat(@RequestBody Map<String, String> body) {
        String projectName = body.get("projectName");
        String baseUrl = body.get("baseUrl");

        boolean ok = projectRegistry.heartbeat(projectName, baseUrl);
        Map<String, Object> result = new HashMap<>();
        result.put("code", ok ? 200 : 404);
        result.put("message", ok ? "心跳已接收" : "项目未注册");
        return ResponseEntity.ok(result);
    }

    /**
     * 项目注销
     */
    @PostMapping("/unregister")
    public ResponseEntity<Map<String, Object>> unregister(@RequestBody Map<String, String> body) {
        String projectName = body.get("projectName");
        projectRegistry.unregister(projectName);

        Map<String, Object> result = new HashMap<>();
        result.put("code", 200);
        result.put("message", "已注销");
        return ResponseEntity.ok(result);
    }

    /**
     * 获取所有已注册项目（供管理界面使用）
     */
    @GetMapping("/projects")
    public ResponseEntity<Map<String, Object>> getAllProjects() {
        List<ProjectRegistry.ProjectEntry> projects = projectRegistry.getAllProjects();

        List<Map<String, Object>> data = new ArrayList<>();
        for (ProjectRegistry.ProjectEntry p : projects) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("projectName", p.getProjectName());
            item.put("baseUrl", p.getBaseUrl());
            item.put("description", p.getDescription());
            item.put("online", p.isOnline());
            item.put("lastHeartbeat", p.getLastHeartbeat());
            item.put("registerTime", p.getRegisterTime());
            data.add(item);
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("code", 200);
        result.put("data", data);
        result.put("total", data.size());
        return ResponseEntity.ok(result);
    }
}
