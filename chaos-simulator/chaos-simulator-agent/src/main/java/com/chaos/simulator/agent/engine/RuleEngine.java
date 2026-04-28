package com.chaos.simulator.agent.engine;

import com.chaos.simulator.agent.model.FaultRule;
import com.chaos.simulator.agent.model.FaultType;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.util.AntPathMatcher;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 规则引擎 - 负责故障规则的存储、匹配和执行
 */
public class RuleEngine {

    private static final Logger log = LoggerFactory.getLogger(RuleEngine.class);
    private static final ObjectMapper objectMapper = new ObjectMapper();

    private final Map<String, FaultRule> rules = new ConcurrentHashMap<>();
    private final AntPathMatcher pathMatcher = new AntPathMatcher();

    public FaultRule addRule(FaultRule rule) {
        rules.put(rule.getId(), rule);
        log.info("[ChaosAgent] 规则已添加: id={}, project={}, url={}, type={}, mockSuccess={}",
                rule.getId(), rule.getProjectName(), rule.getUrlPattern(), rule.getFaultType(), rule.isMockSuccess());
        return rule;
    }

    public FaultRule updateRule(FaultRule rule) {
        FaultRule existing = rules.get(rule.getId());
        if (existing != null) {
            existing.setProjectName(rule.getProjectName());
            existing.setUrlPattern(rule.getUrlPattern());
            existing.setFaultType(rule.getFaultType());
            existing.setTimeoutMs(rule.getTimeoutMs());
            existing.setMockSuccess(rule.isMockSuccess());
            existing.setEnabled(rule.isEnabled());
            existing.setUpdateTime(java.time.LocalDateTime.now());
            log.info("[ChaosAgent] 规则已更新: id={}", rule.getId());
        }
        return existing;
    }

    public boolean deleteRule(String ruleId) {
        FaultRule removed = rules.remove(ruleId);
        if (removed != null) {
            log.info("[ChaosAgent] 规则已删除: id={}, project={}, url={}",
                    removed.getId(), removed.getProjectName(), removed.getUrlPattern());
        }
        return removed != null;
    }

    public boolean toggleRule(String ruleId) {
        FaultRule rule = rules.get(ruleId);
        if (rule != null) {
            rule.setEnabled(!rule.isEnabled());
            rule.setUpdateTime(java.time.LocalDateTime.now());
            log.info("[ChaosAgent] 规则状态切换: id={}, enabled={}", ruleId, rule.isEnabled());
            return true;
        }
        return false;
    }

    public List<FaultRule> getAllRules() {
        return new ArrayList<>(rules.values());
    }

    public FaultRule getRule(String ruleId) {
        return rules.get(ruleId);
    }

    /**
     * 根据请求匹配启用的故障规则
     */
    public FaultRule match(HttpServletRequest request, String projectName) {
        String requestUri = request.getRequestURI();
        for (FaultRule rule : rules.values()) {
            if (!rule.isEnabled()) continue;
            if (rule.getProjectName() != null && !rule.getProjectName().isEmpty()
                    && !rule.getProjectName().equals(projectName)) continue;
            if (pathMatcher.match(rule.getUrlPattern(), requestUri)) {
                log.debug("[ChaosAgent] 请求命中规则: uri={}, ruleId={}, type={}",
                        requestUri, rule.getId(), rule.getFaultType());
                return rule;
            }
        }
        return null;
    }

    /**
     * 执行故障模拟
     */
    public void execute(FaultRule rule, HttpServletRequest request, HttpServletResponse response)
            throws IOException, InterruptedException {
        if (rule.getFaultType() == FaultType.DOWNTIME) {
            log.warn("[ChaosAgent] 模拟宕机: ruleId={}, url={}", rule.getId(), rule.getUrlPattern());
            response.setStatus(HttpServletResponse.SC_SERVICE_UNAVAILABLE);
            response.setContentType("application/json;charset=UTF-8");
            response.getWriter().write("{\"code\":503,\"message\":\"Service Unavailable [Chaos Simulator - 模拟宕机]\"}");
            response.getWriter().flush();
        } else if (rule.getFaultType() == FaultType.TIMEOUT) {
            long timeout = rule.getTimeoutMs() != null ? rule.getTimeoutMs() : 3000L;
            log.warn("[ChaosAgent] 模拟超时: ruleId={}, url={}, timeout={}ms",
                    rule.getId(), rule.getUrlPattern(), timeout);
            Thread.sleep(timeout);
        } else if (rule.getFaultType() == FaultType.INTERCEPT) {
            // 模拟拦截：打印入参，根据策略返回成功或失败
            String method = request.getMethod();
            String uri = request.getRequestURI();
            Map<String, String[]> paramMap = request.getParameterMap();

            Map<String, Object> params = new LinkedHashMap<>();
            for (Map.Entry<String, String[]> entry : paramMap.entrySet()) {
                String[] values = entry.getValue();
                params.put(entry.getKey(), values.length == 1 ? values[0] : Arrays.asList(values));
            }

            boolean success = rule.isMockSuccess();
            int httpCode = success ? HttpServletResponse.SC_OK : HttpServletResponse.SC_INTERNAL_SERVER_ERROR;
            String strategy = success ? "成功(200)" : "失败(500)";

            log.warn("[ChaosAgent] 模拟拦截: ruleId={}, method={}, uri={}, strategy={}, params={}",
                    rule.getId(), method, uri, strategy, params);

            Map<String, Object> respBody = new LinkedHashMap<>();
            respBody.put("code", success ? 200 : 500);
            respBody.put("message", "[Chaos Simulator - 接口拦截] 请求已被拦截，策略: " + strategy);
            respBody.put("method", method);
            respBody.put("uri", uri);
            respBody.put("params", params);

            response.setStatus(httpCode);
            response.setContentType("application/json;charset=UTF-8");
            response.getWriter().write(objectMapper.writeValueAsString(respBody));
            response.getWriter().flush();
        }
    }

    public void clearAll() {
        rules.clear();
        log.info("[ChaosAgent] 所有规则已清空");
    }

    public int getRuleCount() {
        return rules.size();
    }
}

