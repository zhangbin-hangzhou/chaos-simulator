package com.chaos.simulator.autoconfigure;

import com.chaos.simulator.controller.ChaosRuleController;
import com.chaos.simulator.controller.ChaosUiController;
import com.chaos.simulator.engine.RuleEngine;
import com.chaos.simulator.filter.ChaosSimulatorFilter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.web.servlet.config.annotation.ViewControllerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Chaos Simulator 自动配置类
 *
 * 生效条件：
 * 1. Web应用环境
 * 2. chaos.simulator.enabled=true (默认)
 */
@Configuration
@ConditionalOnWebApplication
@ConditionalOnProperty(prefix = "chaos.simulator", name = "enabled", havingValue = "true", matchIfMissing = true)
public class ChaosAutoConfiguration implements WebMvcConfigurer {

    private static final Logger log = LoggerFactory.getLogger(ChaosAutoConfiguration.class);

    @Value("${spring.application.name:unknown}")
    private String projectName;

    /**
     * 管理界面视图映射: /chaos/ui -> /chaos-ui.html
     */
    @Override
    public void addViewControllers(ViewControllerRegistry registry) {
        registry.addViewController("/chaos/ui").setViewName("forward:/chaos-ui.html");
        registry.addViewController("/chaos").setViewName("forward:/chaos-ui.html");
    }

    /**
     * 规则引擎 Bean（单例）
     */
    @Bean
    @ConditionalOnMissingBean
    public RuleEngine ruleEngine() {
        log.info("[ChaosSimulator] 初始化规则引擎, projectName={}", projectName);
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
        // 设置较高优先级，确保在其他业务Filter之前执行
        registration.setOrder(Ordered.HIGHEST_PRECEDENCE + 10);
        registration.setName("chaosSimulatorFilter");

        log.info("[ChaosSimulator] Filter已注册, urlPatterns=/*, order={}", registration.getOrder());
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

    /**
     * 项目管理与健康检查 Controller
     */
    @Bean
    @ConditionalOnMissingBean
    public ChaosUiController chaosUiController() {
        return new ChaosUiController();
    }
}
