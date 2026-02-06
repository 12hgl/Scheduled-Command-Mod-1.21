package com.example.scheduledcommand.util;

import com.google.gson.Gson;
import com.google.gson.JsonSyntaxException;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;

public class ConfigParser {
    private static final Gson GSON = new Gson();
    // 默认配置：短间隔方便测试，可自行修改
    private static final ScheduledCommand DEFAULT_CONFIG = new ScheduledCommand("10", "say schedule_dcommand测试成功！");

    public static class ScheduledCommand {
        public String time;
        public String command;

        public ScheduledCommand() {}
        public ScheduledCommand(String time, String command) {
            this.time = time;
            this.command = command;
        }
    }

    /**
     * 读取配置：优化日志，严格校验非空
     */
    public static ScheduledCommand readConfig(File configFile) {
        // 文件不存在则生成默认配置
        if (!configFile.exists()) {
            createDefaultConfig(configFile);
            System.out.println("[schedule_dcommand] 配置文件不存在，已生成默认配置");
            return DEFAULT_CONFIG;
        }

        // 读取并解析配置
        try (FileReader reader = new FileReader(configFile)) {
            ScheduledCommand config = GSON.fromJson(reader, ScheduledCommand.class);
            // 校验核心字段非空
            if (config == null) {
                throw new JsonSyntaxException("配置文件内容为空");
            }
            if (config.time == null || config.time.trim().isEmpty()) {
                throw new JsonSyntaxException("time字段不能为空或仅空格");
            }
            if (config.command == null || config.command.trim().isEmpty()) {
                throw new JsonSyntaxException("command字段不能为空或仅空格");
            }
            System.out.println("[schedule_dcommand] 配置文件读取成功：time=" + config.time + "，command=" + config.command);
            return config;
        } catch (JsonSyntaxException e) {
            System.err.println("[schedule_dcommand] 配置文件格式错误：" + e.getMessage());
            System.err.println("[schedule_dcommand] 请严格遵循 {\"time\":\"数字\",\"command\":\"MC命令\"} 格式，使用默认配置");
            return DEFAULT_CONFIG;
        } catch (IOException e) {
            System.err.println("[schedule_dcommand] 读取配置文件失败：" + e.getMessage());
            System.err.println("[schedule_dcommand] 已使用默认配置");
            return DEFAULT_CONFIG;
        }
    }

    /**
     * 创建默认配置文件：确保父文件夹生成
     */
    private static void createDefaultConfig(File configFile) {
        try {
            if (!configFile.getParentFile().exists()) {
                boolean mkdir = configFile.getParentFile().mkdirs();
                if (mkdir) {
                    System.out.println("[schedule_dcommand] 已创建配置文件夹：" + configFile.getParentFile().getPath());
                }
            }
            try (FileWriter writer = new FileWriter(configFile)) {
                GSON.toJson(DEFAULT_CONFIG, writer);
            }
            System.out.println("[schedule_dcommand] 默认配置文件生成成功：" + configFile.getPath());
        } catch (IOException e) {
            System.err.println("[schedule_dcommand] 生成默认配置失败：" + e.getMessage());
        }
    }
}