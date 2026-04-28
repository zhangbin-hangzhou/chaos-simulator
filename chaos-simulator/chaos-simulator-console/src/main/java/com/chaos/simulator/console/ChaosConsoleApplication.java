package com.chaos.simulator.console;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Chaos Simulator Console - 管理中心启动类
 */
@SpringBootApplication
@EnableScheduling
public class ChaosConsoleApplication {

    public static void main(String[] args) {
        SpringApplication.run(ChaosConsoleApplication.class, args);
    }
}
