package com.smartpet.config;

import java.awt.Desktop;
import java.awt.GraphicsEnvironment;
import java.net.URI;
import java.util.Locale;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

/**
 * 应用启动完成后，用系统默认浏览器打开登录页。
 * 没有图形界面时只记录地址，不中断启动。
 */
@Component
public class LoginPageOpener implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(LoginPageOpener.class);

    private final Environment environment;

    public LoginPageOpener(Environment environment) {
        this.environment = environment;
    }

    @Override
    public void run(ApplicationArguments args) {
        String port = environment.getProperty("local.server.port", "8080");
        URI loginPage = URI.create("http://localhost:" + port + "/login");
        try {
            if (isWindows()) {
                // Maven 启动时经常是无图形界面，AWT 打不开浏览器，改用系统命令。
                new ProcessBuilder("cmd.exe", "/c", "start", "", loginPage.toString()).start();
            } else if (!GraphicsEnvironment.isHeadless() && Desktop.isDesktopSupported()
                    && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
                Desktop.getDesktop().browse(loginPage);
            } else {
                log.info("登录页：{}", loginPage);
                return;
            }
            log.info("已打开登录页：{}", loginPage);
        } catch (Exception ex) {
            log.warn("未能自动打开登录页 {}：{}", loginPage, ex.getMessage());
        }
    }

    private static boolean isWindows() {
        return System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("windows");
    }
}
