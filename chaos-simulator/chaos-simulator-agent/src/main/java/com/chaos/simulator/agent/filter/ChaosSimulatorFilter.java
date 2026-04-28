package com.chaos.simulator.agent.filter;

import com.chaos.simulator.agent.engine.RuleEngine;
import com.chaos.simulator.agent.model.FaultRule;
import com.chaos.simulator.agent.model.FaultType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;

import javax.servlet.*;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

/**
 * 故障模拟过滤器 - 拦截所有HTTP请求，根据规则注入故障
 * 白名单：/chaos/** 路径不拦截
 */
public class ChaosSimulatorFilter implements Filter {

    private static final Logger log = LoggerFactory.getLogger(ChaosSimulatorFilter.class);
    private static final String CHAOS_PATH_PREFIX = "/chaos";

    private final RuleEngine ruleEngine;
    private final String projectName;
    private final boolean enabled;

    public ChaosSimulatorFilter(RuleEngine ruleEngine,
                                @Value("${spring.application.name:unknown}") String projectName,
                                @Value("${chaos.simulator.enabled:true}") boolean enabled) {
        this.ruleEngine = ruleEngine;
        this.projectName = projectName;
        this.enabled = enabled;
    }

    @Override
    public void init(FilterConfig filterConfig) {
        log.info("[ChaosAgent] Filter初始化完成, projectName={}, enabled={}", projectName, enabled);
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest httpRequest = (HttpServletRequest) request;
        HttpServletResponse httpResponse = (HttpServletResponse) response;

        if (httpRequest.getRequestURI().startsWith(CHAOS_PATH_PREFIX) || !enabled) {
            chain.doFilter(request, response);
            return;
        }

        FaultRule matchedRule = ruleEngine.match(httpRequest, projectName);
        if (matchedRule != null) {
            try {
                ruleEngine.execute(matchedRule, httpRequest, httpResponse);
                // 宕机/拦截类型：已直接返回响应，不再进入业务逻辑
                if (matchedRule.getFaultType() == FaultType.DOWNTIME
                        || matchedRule.getFaultType() == FaultType.INTERCEPT) {
                    return;
                }
                // TIMEOUT类型：延迟后继续正常处理
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                httpResponse.setStatus(500);
                httpResponse.getWriter().write("{\"code\":500,\"message\":\"Chaos timeout interrupted\"}");
                return;
            }
        }
        chain.doFilter(request, response);
    }

    @Override
    public void destroy() {
        log.info("[ChaosAgent] Filter已销毁");
    }
}
