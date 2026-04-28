package com.chaos.simulator.agent.controller;

import com.chaos.simulator.agent.engine.RuleEngine;
import com.chaos.simulator.agent.model.FaultRule;
import com.chaos.simulator.agent.model.FaultType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.*;

/**
 * 故障规则管理 REST API (Agent侧 - 接收Console下发的规则)
 */
@RestController
@RequestMapping("/chaos/api")
@CrossOrigin(origins = "*")
public class ChaosRuleController {

    private static final Logger log = LoggerFactory.getLogger(ChaosRuleController.class);

    @Autowired
    private RuleEngine ruleEngine;

    @GetMapping("/rules")
    public ResponseEntity<Map<String, Object>> getAllRules() {
        List<FaultRule> rules = ruleEngine.getAllRules();
        Map<String, Object> result = new HashMap<>();
        result.put("code", 200);
        result.put("data", rules);
        result.put("total", rules.size());
        return ResponseEntity.ok(result);
    }

    @PostMapping("/rules")
    public ResponseEntity<Map<String, Object>> createRule(@RequestBody FaultRule rule) {
        if (rule.getUrlPattern() == null || rule.getUrlPattern().trim().isEmpty()) {
            Map<String, Object> error = new HashMap<>();
            error.put("code", 400);
            error.put("message", "urlPattern不能为空");
            return ResponseEntity.badRequest().body(error);
        }
        if (rule.getFaultType() == null) rule.setFaultType(FaultType.DOWNTIME);
        if (rule.getFaultType() == FaultType.TIMEOUT && rule.getTimeoutMs() == null)
            rule.setTimeoutMs(3000L);

        FaultRule newRule = new FaultRule(rule.getProjectName(), rule.getUrlPattern(),
                rule.getFaultType(), rule.getTimeoutMs());
        if (rule.getId() != null && !rule.getId().isEmpty()) newRule.setId(rule.getId());
        newRule.setEnabled(rule.isEnabled());
        newRule.setMockSuccess(rule.isMockSuccess());
        ruleEngine.addRule(newRule);

        Map<String, Object> result = new HashMap<>();
        result.put("code", 200);
        result.put("message", "规则创建成功");
        result.put("data", newRule);
        return ResponseEntity.ok(result);
    }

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
        }
        result.put("code", 404);
        result.put("message", "规则不存在: " + id);
        return ResponseEntity.status(404).body(result);
    }

    @DeleteMapping("/rules/{id}")
    public ResponseEntity<Map<String, Object>> deleteRule(@PathVariable String id) {
        boolean deleted = ruleEngine.deleteRule(id);
        Map<String, Object> result = new HashMap<>();
        if (deleted) {
            result.put("code", 200);
            result.put("message", "规则删除成功");
            return ResponseEntity.ok(result);
        }
        result.put("code", 404);
        result.put("message", "规则不存在: " + id);
        return ResponseEntity.status(404).body(result);
    }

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
        }
        result.put("code", 404);
        result.put("message", "规则不存在: " + id);
        return ResponseEntity.status(404).body(result);
    }

    @GetMapping("/fault-types")
    public ResponseEntity<Map<String, Object>> getFaultTypes() {
        List<Map<String, String>> types = new ArrayList<>();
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
