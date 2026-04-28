package com.chaos.simulator.engine;

import com.chaos.simulator.model.FaultRule;
import com.chaos.simulator.model.FaultType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.util.AntPathMatcher;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 规则引擎 - 负责故障规则的存储、匹配和执行
 */
public class RuleEngine {

    private static final Logger log = LoggerFactory.getLogger(RuleEngine.class);

    private final Map<String, FaultRule> rules = new ConcurrentHashMap<>();
    private final AntPathMatcher pathMatcher = new AntPathMatcher();

    /**
     * 添加规则
     */
    public FaultRule addRule(FaultRule rule) {
        rules.put(rule.getId(), rule);
        log.info("[ChaosSimulator] 规则已添加: id={}, project={}, url={}, type={}",
                rule.getId(), rule.getProjectName(), rule.getUrlPattern(), rule.getFaultType());
        return rule;
    }

    /**
     * 更新规则
     */
    public FaultRule updateRule(FaultRule rule) {
        FaultRule existing = rules.get(rule.getId());
        if (existing != null) {
            existing.setProjectName(rule.getProjectName());
            existing.setUrlPattern(rule.getUrlPattern());
            existing.setFaultType(rule.getFaultType());
            existing.setTimeoutMs(rule.getTimeoutMs());
            existing.setEnabled(rule.isEnabled());
            existing.setUpdateTime(java.time.LocalDateTime.now());
            log.info("[ChaosSimulator] 规则已更新: id={}", rule.getId());
        }
        return existing;
    }

    /**
     * 删除规则
     */
    public boolean deleteRule(String ruleId) {
        FaultRule removed = rules.remove(ruleId);
        if (removed != null) {
            log.info("[ChaosSimulator] 规则已删除: id={}, project={}, url={}",
                    removed.getId(), removed.getProjectName(), removed.getUrlPattern());
        }
        return removed != null;
    }

    /**
     * 切换规则启用/禁用状态
     */
    public boolean toggleRule(String ruleId) {
        FaultRule rule = rules.get(ruleId);
        if (rule != null) {
            rule.setEnabled(!rule.isEnabled());
            rule.setUpdateTime(java.time.LocalDateTime.now());
            log.info("[ChaosSimulator] 规则状态切换: id={}, enabled={}", ruleId, rule.isEnabled());
            return true;
        }
        return false;
    }

    /**
     * 获取所有规则
     */
    public List<FaultRule> getAllRules() {
        return new ArrayList<>(rules.values());
    }

    /**
     * 获取指定项目的所有规则
     */
    public List<FaultRule> getRulesByProject(String projectName) {
        List<FaultRule> result = new ArrayList<>();
        for (FaultRule rule : rules.values()) {
            if (rule.getProjectName().equals(projectName)) {
                result.add(rule);
            }
        }
        return result;
    }

    /**
     * 获取指定规则
     */
    public FaultRule getRule(String ruleId) {
        return rules.get(ruleId);
    }

    /**
     * 根据请求匹配启用的故障规则
     * @param request    HTTP请求
     * @param projectName 当前项目名
     * @return 匹配的规则，无匹配返回null
     */
    public FaultRule match(HttpServletRequest request, String projectName) {
        String requestUri = request.getRequestURI();

        for (FaultRule rule : rules.values()) {
            if (!rule.isEnabled()) {
                continue;
            }
            // 项目名匹配（null或空表示匹配所有项目）
            if (rule.getProjectName() != null && !rule.getProjectName().isEmpty()
                    && !rule.getProjectName().equals(projectName)) {
                continue;
            }
            // URL Ant模式匹配
            if (pathMatcher.match(rule.getUrlPattern(), requestUri)) {
                log.debug("[ChaosSimulator] 请求命中规则: uri={}, ruleId={}, type={}",
                        requestUri, rule.getId(), rule.getFaultType());
                return rule;
            }
        }
        return null;
    }

    /**
     * 执行故障模拟
     * @param rule     匹配到的故障规则
     * @param response HTTP响应
     * @throws IOException 写入响应时可能抛出的异常
     */
    public void execute(FaultRule rule, HttpServletResponse response) throws IOException, InterruptedException {
        if (rule.getFaultType() == FaultType.DOWNTIME) {
            // 模拟宕机：直接返回503
            log.warn("[ChaosSimulator] 模拟宕机: ruleId={}, url={}", rule.getId(), rule.getUrlPattern());
            response.setStatus(HttpServletResponse.SC_SERVICE_UNAVAILABLE);
            response.setContentType("application/json;charset=UTF-8");
            response.getWriter().write("{\"code\":503,\"message\":\"Service Unavailable [Chaos Simulator - 模拟宕机]\"}");
            response.getWriter().flush();
        } else if (rule.getFaultType() == FaultType.TIMEOUT) {
            // 模拟超时：延迟指定时间
            long timeout = rule.getTimeoutMs() != null ? rule.getTimeoutMs() : 3000L;
            log.warn("[ChaosSimulator] 模拟超时: ruleId={}, url={}, timeout={}ms",
                    rule.getId(), rule.getUrlPattern(), timeout);
            Thread.sleep(timeout);
        }
    }

    /**
     * 清空所有规则
     */
    public void clearAll() {
        rules.clear();
        log.info("[ChaosSimulator] 所有规则已清空");
    }

    /**
     * 获取规则总数
     */
    public int getRuleCount() {
        return rules.size();
    }
}

