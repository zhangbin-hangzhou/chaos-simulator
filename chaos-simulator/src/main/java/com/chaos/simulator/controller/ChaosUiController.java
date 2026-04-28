package com.chaos.simulator.controller;

import com.chaos.simulator.model.ProjectInfo;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * 项目管理与健康检查控制器
 */
@RestController
@RequestMapping("/chaos/api")
@CrossOrigin(origins = "*")
public class ChaosUiController {

    private static final Logger log = LoggerFactory.getLogger(ChaosUiController.class);

    /** 已注册的远程项目列表 */
    private static final List<ProjectInfo> remoteProjects = new CopyOnWriteArrayList<>();

    @Value("${spring.application.name:unknown}")
    private String projectName;

    @Value("${server.port:8080}")
    private String serverPort;

    /**
     * 获取项目信息列表（本地项目 + 远程注册项目）
     */
    @GetMapping("/projects")
    public ResponseEntity<Map<String, Object>> getProjects(HttpServletRequest request) {
        List<ProjectInfo> projects = new ArrayList<>();

        // 构建本地项目信息
        String scheme = request.getScheme();
        String host = request.getServerName();
        int port = request.getServerPort();
        String localBaseUrl = scheme + "://" + host + ":" + port;

        ProjectInfo localProject = new ProjectInfo(projectName, localBaseUrl, true);
        localProject.setDescription("当前项目（本机）");
        projects.add(localProject);

        // 添加远程注册的项目
        projects.addAll(remoteProjects);

        Map<String, Object> result = new HashMap<>();
        result.put("code", 200);
        result.put("data", projects);
        result.put("currentProject", projectName);
        return ResponseEntity.ok(result);
    }

    /**
     * 注册远程项目（管理界面发现其他ChaosSimulator节点）
     */
    @PostMapping("/projects/register")
    public ResponseEntity<Map<String, Object>> registerProject(@RequestBody ProjectInfo projectInfo) {
        log.info("[ChaosSimulator] 注册远程项目: name={}, url={}", projectInfo.getProjectName(), projectInfo.getBaseUrl());

        // 去重：如果已存在同名同URL的项目，更新信息
        remoteProjects.removeIf(p -> p.getProjectName().equals(projectInfo.getProjectName())
                && p.getBaseUrl().equals(projectInfo.getBaseUrl()));

        projectInfo.setLocal(false);
        projectInfo.setOnline(true);
        remoteProjects.add(projectInfo);

        Map<String, Object> result = new HashMap<>();
        result.put("code", 200);
        result.put("message", "项目注册成功");
        result.put("data", projectInfo);
        return ResponseEntity.ok(result);
    }

    /**
     * 健康检查（供远程发现用）
     */
    @GetMapping("/health")
    public ResponseEntity<Map<String, Object>> health() {
        Map<String, Object> result = new HashMap<>();
        result.put("code", 200);
        result.put("status", "UP");
        result.put("projectName", projectName);
        return ResponseEntity.ok(result);
    }
}
