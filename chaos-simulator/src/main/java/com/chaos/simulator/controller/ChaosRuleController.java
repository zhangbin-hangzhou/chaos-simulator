package com.chaos.simulator.controller;

import com.chaos.simulator.engine.RuleEngine;
import com.chaos.simulator.model.FaultRule;
import com.chaos.simulator.model.FaultType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 故障规则管理 REST API
 */
@RestController
@RequestMapping("/chaos/api")
@CrossOrigin(origins = "*")
public class ChaosRuleController {

    private static final Logger log = LoggerFactory.getLogger(ChaosRuleController.class);

    @Autowired
    private RuleEngine ruleEngine;

    /**
     * 获取所有规则
     */
    @GetMapping("/rules")
    public ResponseEntity<Map<String, Object>> getAllRules() {
        List<FaultRule> rules = ruleEngine.getAllRules();
        Map<String, Object> result = new HashMap<>();
        result.put("code", 200);
        result.put("data", rules);
        result.put("total", rules.size());
        return ResponseEntity.ok(result);
    }

    /**
     * 创建规则
     */
    @PostMapping("/rules")
    public ResponseEntity<Map<String, Object>> createRule(@RequestBody FaultRule rule) {
        log.info("[ChaosSimulator] 收到创建规则请求: project={}, url={}, type={}",
                rule.getProjectName(), rule.getUrlPattern(), rule.getFaultType());

        // 参数校验
        if (rule.getUrlPattern() == null || rule.getUrlPattern().trim().isEmpty()) {
            Map<String, Object> error = new HashMap<>();
            error.put("code", 400);
            error.put("message", "urlPattern不能为空");
            return ResponseEntity.badRequest().body(error);
        }
        if (rule.getFaultType() == null) {
            rule.setFaultType(FaultType.DOWNTIME);
        }
        if (rule.getFaultType() == FaultType.TIMEOUT && rule.getTimeoutMs() == null) {
            rule.setTimeoutMs(3000L); // 默认3秒超时
        }

        // 创建规则（带ID生成）
        FaultRule newRule = new FaultRule(
                rule.getProjectName(),
                rule.getUrlPattern(),
                rule.getFaultType(),
                rule.getTimeoutMs()
        );
        if (rule.getId() != null && !rule.getId().isEmpty()) {
            newRule.setId(rule.getId());
        }
        newRule.setEnabled(rule.isEnabled());

        ruleEngine.addRule(newRule);

        Map<String, Object> result = new HashMap<>();
        result.put("code", 200);
        result.put("message", "规则创建成功");
        result.put("data", newRule);
        return ResponseEntity.ok(result);
    }

    /**
     * 更新规则
     */
    @PutMapping("/rules/{id}")
    public ResponseEntity<Map<String, Object>> updateRule(@PathVariable String id, @RequestBody FaultRule rule) {
        rule.setId(id);
        FaultRule updated = ruleEngine.updateRule(rule);

        Map<String, Object> result = new HashMap<>();
        if (updated != null) {
            result.put("code", 200);
            result.put("message", "规则更新成功");
            result.put("data", updated);
            return ResponseEntity.ok(result);
        } else {
            result.put("code", 404);
            result.put("message", "规则不存在: " + id);
            return ResponseEntity.status(404).body(result);
        }
    }

    /**
     * 删除规则
     */
    @DeleteMapping("/rules/{id}")
    public ResponseEntity<Map<String, Object>> deleteRule(@PathVariable String id) {
        boolean deleted = ruleEngine.deleteRule(id);

        Map<String, Object> result = new HashMap<>();
        if (deleted) {
            result.put("code", 200);
            result.put("message", "规则删除成功");
            return ResponseEntity.ok(result);
        } else {
            result.put("code", 404);
            result.put("message", "规则不存在: " + id);
            return ResponseEntity.status(404).body(result);
        }
    }

    /**
     * 启用/禁用规则
     */
    @PostMapping("/rules/{id}/toggle")
    public ResponseEntity<Map<String, Object>> toggleRule(@PathVariable String id) {
        boolean toggled = ruleEngine.toggleRule(id);

        Map<String, Object> result = new HashMap<>();
        if (toggled) {
            FaultRule rule = ruleEngine.getRule(id);
            result.put("code", 200);
            result.put("message", rule.isEnabled() ? "规则已启用" : "规则已禁用");
            result.put("data", rule);
            return ResponseEntity.ok(result);
        } else {
            result.put("code", 404);
            result.put("message", "规则不存在: " + id);
            return ResponseEntity.status(404).body(result);
        }
    }

    /**
     * 获取所有故障类型（供管理界面下拉选择）
     */
    @GetMapping("/fault-types")
    public ResponseEntity<Map<String, Object>> getFaultTypes() {
        List<Map<String, String>> types = new java.util.ArrayList<>();
        for (FaultType type : FaultType.values()) {
            Map<String, String> item = new HashMap<>();
            item.put("name", type.name());
            item.put("label", type.getLabel());
            item.put("description", type.getDescription());
            types.add(item);
        }

        Map<String, Object> result = new HashMap<>();
        result.put("code", 200);
        result.put("data", types);
        return ResponseEntity.ok(result);
    }
}
