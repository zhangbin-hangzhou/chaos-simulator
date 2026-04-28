package com.chaos.simulator.agent.register;

import com.chaos.simulator.agent.model.ProjectInfo;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import javax.annotation.PostConstruct;
import javax.annotation.PreDestroy;
import java.net.InetAddress;
import java.util.HashMap;
import java.util.Map;

/**
 * Console 注册服务 - 应用启动时自动注册到管理中心，并定时发送心跳
 */
@Service
@EnableScheduling
public class ConsoleRegisterService {

    private static final Logger log = LoggerFactory.getLogger(ConsoleRegisterService.class);

    private final RestTemplate restTemplate = new RestTemplate();

    @Value("${spring.application.name:unknown}")
    private String projectName;

    @Value("${server.port:8080}")
    private String serverPort;

    @Value("${chaos.simulator.console-url:}")
    private String consoleUrl;

    private String baseUrl;

    @PostConstruct
    public void init() {
        try {
            String host = InetAddress.getLocalHost().getHostAddress();
            this.baseUrl = "http://" + host + ":" + serverPort;
        } catch (Exception e) {
            this.baseUrl = "http://localhost:" + serverPort;
        }
        log.info("[ChaosAgent] 本机地址: {}, consoleUrl: {}", baseUrl, consoleUrl);
    }

    /**
     * 应用启动完成后自动注册到 Console
     */
    @EventListener(ApplicationReadyEvent.class)
    public void register() {
        if (consoleUrl == null || consoleUrl.trim().isEmpty()) {
            log.warn("[ChaosAgent] 未配置 chaos.simulator.console-url，跳过注册");
            return;
        }
        String url = consoleUrl.replaceAll("/$", "") + "/chaos/api/registry/register";
        ProjectInfo info = new ProjectInfo(projectName, baseUrl);
        info.setDescription(projectName + " (" + baseUrl + ")");
        try {
            Map<String, Object> resp = restTemplate.postForObject(url, info, Map.class);
            log.info("[ChaosAgent] 已注册到Console: {}", resp);
        } catch (Exception e) {
            log.warn("[ChaosAgent] 注册到Console失败: {}", e.getMessage());
        }
    }

    /**
     * 心跳任务 - 每10秒向Console发送一次心跳
     */
    @Scheduled(fixedDelay = 10000)
    public void heartbeat() {
        if (consoleUrl == null || consoleUrl.trim().isEmpty()) return;
        String url = consoleUrl.replaceAll("/$", "") + "/chaos/api/registry/heartbeat";
        Map<String, String> body = new HashMap<>();
        body.put("projectName", projectName);
        body.put("baseUrl", baseUrl);
        try {
            restTemplate.postForObject(url, body, Map.class);
        } catch (Exception e) {
            log.debug("[ChaosAgent] 心跳发送失败: {}", e.getMessage());
        }
    }

    /**
     * 应用关闭时注销
     */
    @PreDestroy
    public void unregister() {
        if (consoleUrl == null || consoleUrl.trim().isEmpty()) return;
        String url = consoleUrl.replaceAll("/$", "") + "/chaos/api/registry/unregister";
        Map<String, String> body = new HashMap<>();
        body.put("projectName", projectName);
        try {
            restTemplate.postForObject(url, body, Map.class);
            log.info("[ChaosAgent] 已从Console注销: {}", projectName);
        } catch (Exception e) {
            log.warn("[ChaosAgent] 注销失败: {}", e.getMessage());
        }
    }
}
