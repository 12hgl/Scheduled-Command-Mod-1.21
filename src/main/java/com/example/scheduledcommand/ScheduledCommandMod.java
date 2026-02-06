package com.example.scheduledcommand;

import com.example.scheduledcommand.util.ConfigParser;
import net.fabricmc.api.DedicatedServerModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.command.CommandManager;
import java.io.File;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class ScheduledCommandMod implements DedicatedServerModInitializer {
    private static final File CONFIG_FILE = new File("scheduled command/scheduled_command.txt");
    private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();
    private MinecraftServer server;
    // 全局间隔变量，确保配置生效后全程复用
    private long effectiveInterval = 10;

    @Override
    public void onInitializeServer() {
        ServerLifecycleEvents.SERVER_STARTED.register(server -> {
            this.server = server;
            System.out.println("[scheduled_command] 模组加载成功！正在初始化定时任务...");
            startScheduledTask();
        });

        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            System.out.println("[scheduled_command] 服务器关闭，正在停止定时任务...");
            scheduler.shutdown();
            try {
                if (scheduler.awaitTermination(1, TimeUnit.SECONDS)) {
                    System.out.println("[scheduled_command] 定时任务已正常停止");
                } else {
                    scheduler.shutdownNow();
                    System.out.println("[scheduled_command] 定时任务已强制停止");
                }
            } catch (InterruptedException e) {
                scheduler.shutdownNow();
                System.err.println("[scheduled_command] 定时任务停止异常：" + e.getMessage());
            }
        });
    }

    /**
     * 启动定时任务：核心修复间隔生效逻辑，严格校验time参数
     */
    private void startScheduledTask() {
        ConfigParser.ScheduledCommand config = ConfigParser.readConfig(CONFIG_FILE);
        // 严格解析执行间隔，避免默认值覆盖合法配置
        try {
            if (config.time == null || config.time.trim().isEmpty()) {
                System.err.println("[scheduled_command] 错误：配置time字段为空，使用默认间隔10秒");
                effectiveInterval = 10;
            } else {
                long parsed = Long.parseLong(config.time.trim());
                if (parsed <= 0) {
                    System.err.println("[scheduled_command] 错误：time必须大于0，使用默认间隔10秒");
                    effectiveInterval = 10;
                } else {
                    effectiveInterval = parsed;
                    System.out.println("[scheduled_command] 成功解析配置间隔：" + effectiveInterval + "秒");
                }
            }
        } catch (NumberFormatException e) {
            System.err.println("[scheduled_command] 错误：time不是有效数字（配置值：" + config.time + "），使用默认间隔10秒");
            effectiveInterval = 10;
        }

        // 启动定时任务：仅初始化一次，使用全局生效间隔
        scheduler.scheduleAtFixedRate(
                this::executeCommand,
                0,          // 初始延迟0秒执行第一次
                effectiveInterval, // 后续按生效间隔执行
                TimeUnit.SECONDS
        );

        // 打印最终生效信息，明确配置和命令
        System.out.println("[scheduled_command] 定时任务启动完成！");
        System.out.println("[scheduled_command] 实际生效间隔：" + effectiveInterval + "秒");
        System.out.println("[scheduled_command] 待执行命令：" + config.command);
        System.out.println("[scheduled_command] 配置文件路径：" + CONFIG_FILE.getAbsolutePath());
    }

    /**
     * 执行服务器命令：适配MC1.21 executeWithPrefix无返回值，优化异常捕获
     */
    private void executeCommand() {
        if (server == null || server.isStopped()) {
            System.err.println("[scheduled_command] 警告：服务器未就绪，跳过本次命令执行");
            return;
        }

        ConfigParser.ScheduledCommand config = ConfigParser.readConfig(CONFIG_FILE);
        String command = config.command;
        if (command == null || command.trim().isEmpty()) {
            System.err.println("[scheduled_command] 警告：配置command字段为空，跳过本次执行");
            return;
        }

        System.out.println("\n[scheduled_command] 开始执行命令：" + command);
        // 服务器主线程执行，避免线程安全问题
        server.execute(() -> {
            try {
                CommandManager commandManager = server.getCommandManager();
                // 适配MC1.21：executeWithPrefix无返回值，直接执行
                commandManager.executeWithPrefix(server.getCommandSource(), command);
                // 无异常即代表命令执行成功（MC内部解析成功）
                System.out.println("[scheduled_command] 命令执行成功：无解析错误，游戏内已推送");
            } catch (Exception e) {
                System.err.println("[scheduled_command] 命令执行失败：" + command);
                System.err.println("[scheduled_command] 失败原因：" + e.getMessage());
            }
        });
    }
}