package com.chaos.simulator.console.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

/**
 * 管理界面路由 - 将 /chaos/ui 转发到 console-ui.html
 */
@Controller
@RequestMapping("/chaos")
public class ConsoleUiController {

    @GetMapping("/ui")
    public String ui() {
        return "forward:/console-ui.html";
    }

    @GetMapping("")
    public String root() {
        return "forward:/console-ui.html";
    }
}
