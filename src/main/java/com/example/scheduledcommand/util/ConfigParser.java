package com.example.scheduledcommand.util;

import com.google.gson.Gson;
import com.google.gson.JsonSyntaxException;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;

public class ConfigParser {
    private static final Gson GSON = new Gson();
    private static final ScheduledCommand DEFAULT_CONFIG = new ScheduledCommand("10", "say Hello, World!");

    public static class ScheduledCommand {
        public String time;
        public String command;
        public ScheduledCommand() {}
        public ScheduledCommand(String time, String command) {
            this.time = time;
            this.command = command;
        }
    }

    public static ScheduledCommand readConfig(File configFile) {
        if (!configFile.exists()) {
            createDefaultConfig(configFile);
            System.out.println("[scheduledcommand] 已生成默认配置文件：" + configFile.getPath());
            return DEFAULT_CONFIG;
        }
        try (FileReader reader = new FileReader(configFile)) {
            ScheduledCommand config = GSON.fromJson(reader, ScheduledCommand.class);
            if (config.time == null || config.command == null) throw new JsonSyntaxException("字段不能为空");
            System.out.println("[scheduledcommand] 配置读取成功：间隔=" + config.time + "秒，命令=" + config.command);
            return config;
        } catch (Exception e) {
            System.err.println("[scheduledcommand] 配置错误，使用默认配置：" + e.getMessage());
            return DEFAULT_CONFIG;
        }
    }

    private static void createDefaultConfig(File configFile) {
        try {
            configFile.getParentFile().mkdirs();
            try (FileWriter writer = new FileWriter(configFile)) {
                GSON.toJson(DEFAULT_CONFIG, writer);
            }
        } catch (IOException e) {
            System.err.println("[scheduledcommand] 创建配置文件失败：" + e.getMessage());
        }
    }
}