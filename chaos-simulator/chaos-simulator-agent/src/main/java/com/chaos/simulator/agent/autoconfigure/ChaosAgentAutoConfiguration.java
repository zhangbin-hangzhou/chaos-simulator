package com.chaos.simulator.agent.autoconfigure;

import com.chaos.simulator.agent.controller.ChaosRuleController;
import com.chaos.simulator.agent.engine.RuleEngine;
import com.chaos.simulator.agent.filter.ChaosSimulatorFilter;
import com.chaos.simulator.agent.register.ConsoleRegisterService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;

/**
 * Chaos Agent 自动配置类
 *
 * 生效条件：
 * 1. Web应用环境
 * 2. chaos.simulator.enabled=true (默认)
 *
 * 注意：Agent 不包含管理界面，UI 在独立的 Console 应用中
 */
@Configuration
@ConditionalOnWebApplication
@ConditionalOnProperty(prefix = "chaos.simulator", name = "enabled", havingValue = "true", matchIfMissing = true)
@ComponentScan(basePackages = "com.chaos.simulator.agent")
public class ChaosAgentAutoConfiguration {

    private static final Logger log = LoggerFactory.getLogger(ChaosAgentAutoConfiguration.class);

    @Value("${spring.application.name:unknown}")
    private String projectName;

    /**
     * 规则引擎 Bean（单例）
     */
    @Bean
    @ConditionalOnMissingBean
    public RuleEngine ruleEngine() {
        log.info("[ChaosAgent] 初始化规则引擎, projectName={}", projectName);
        return new RuleEngine();
    }

    /**
     * 故障模拟 Filter 注册
     */
    @Bean
    public FilterRegistrationBean<ChaosSimulatorFilter> chaosSimulatorFilterRegistration(
            RuleEngine ruleEngine,
            @Value("${spring.application.name:unknown}") String appName,
            @Value("${chaos.simulator.enabled:true}") boolean enabled) {

        FilterRegistrationBean<ChaosSimulatorFilter> registration = new FilterRegistrationBean<>();
        registration.setFilter(new ChaosSimulatorFilter(ruleEngine, appName, enabled));
        registration.addUrlPatterns("/*");
        registration.setOrder(Ordered.HIGHEST_PRECEDENCE + 10);
        registration.setName("chaosSimulatorFilter");

        log.info("[ChaosAgent] Filter已注册, urlPatterns=/*, order={}", registration.getOrder());
        return registration;
    }

    /**
     * 规则管理 REST Controller
     */
    @Bean
    @ConditionalOnMissingBean
    public ChaosRuleController chaosRuleController() {
        return new ChaosRuleController();
    }
}
