package com.chaos.simulator.filter;

import com.chaos.simulator.engine.RuleEngine;
import com.chaos.simulator.model.FaultRule;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;

import javax.servlet.Filter;
import javax.servlet.FilterChain;
import javax.servlet.FilterConfig;
import javax.servlet.ServletException;
import javax.servlet.ServletRequest;
import javax.servlet.ServletResponse;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

/**
 * 故障模拟过滤器 - 拦截所有HTTP请求，根据规则注入故障
 *
 * 白名单：/chaos/** 路径不拦截，保证管理接口自身不受影响
 */
public class ChaosSimulatorFilter implements Filter {

    private static final Logger log = LoggerFactory.getLogger(ChaosSimulatorFilter.class);

    /** 管理接口路径前缀，不拦截 */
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
    public void init(FilterConfig filterConfig) throws ServletException {
        log.info("[ChaosSimulator] Filter初始化完成, projectName={}, enabled={}", projectName, enabled);
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {

        HttpServletRequest httpRequest = (HttpServletRequest) request;
        HttpServletResponse httpResponse = (HttpServletResponse) response;

        String requestUri = httpRequest.getRequestURI();

        // 白名单：管理接口自身不拦截
        if (requestUri.startsWith(CHAOS_PATH_PREFIX)) {
            chain.doFilter(request, response);
            return;
        }

        // 全局开关：未启用则直接放行
        if (!enabled) {
            chain.doFilter(request, response);
            return;
        }

        // 匹配规则
        FaultRule matchedRule = ruleEngine.match(httpRequest, projectName);

        if (matchedRule != null) {
            try {
                // 执行故障模拟
                ruleEngine.execute(matchedRule, httpResponse);

                // DOWNTIME类型：已直接返回503，不需要继续处理
                if (matchedRule.getFaultType() == com.chaos.simulator.model.FaultType.DOWNTIME) {
                    return;
                }
                // TIMEOUT类型：延迟后继续正常处理
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                log.warn("[ChaosSimulator] 超时模拟被中断", e);
                httpResponse.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
                httpResponse.getWriter().write("{\"code\":500,\"message\":\"Chaos Simulator timeout interrupted\"}");
                return;
            }
        }

        // 放行请求
        chain.doFilter(request, response);
    }

    @Override
    public void destroy() {
        log.info("[ChaosSimulator] Filter已销毁");
    }
}
