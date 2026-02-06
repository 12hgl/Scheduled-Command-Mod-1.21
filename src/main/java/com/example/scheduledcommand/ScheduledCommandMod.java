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

// 模组主类：实现服务器端初始化接口
public class ScheduledCommandMod implements DedicatedServerModInitializer {
    // 配置文件路径：服务器根目录/scheduled command/scheduled_command.txt
    private static final File CONFIG_FILE = new File("scheduled command/scheduled_command.txt");

    private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();
    // 服务器实例（用于执行命令）
    private MinecraftServer server;

    @Override
    public void onInitializeServer() {
        // 监听服务器启动完成事件
        ServerLifecycleEvents.SERVER_STARTED.register(server -> {
            this.server = server;
            // 模组启动成功日志
            System.out.println("[scheduledcommand] 正在启动定时任务...");
            startScheduledTask(); // 启动定时任务
        });

        // 监听服务器关闭事件，释放线程池
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            System.out.println("[scheduledcommand] 正在停止定时任务...");
            scheduler.shutdown();
            try {
                if (!scheduler.awaitTermination(1, TimeUnit.SECONDS)) {
                    scheduler.shutdownNow();
                    System.out.println("[scheduledcommand] 定时任务已强制停止");
                } else {
                    System.out.println("[scheduledcommand] 定时任务已正常停止");
                }
            } catch (InterruptedException e) {
                scheduler.shutdownNow();
                System.out.println("[scheduledcommand] 定时任务停止时被中断，已强制停止");
            }
        });
    }

    /**
     * 启动定时执行命令任务
     */
    private void startScheduledTask() {
        // 读取配置文件
        ConfigParser.ScheduledCommand config = ConfigParser.readConfig(CONFIG_FILE);

        long interval;
        try {
            interval = Long.parseLong(config.time);
            if (interval <= 0) {
                System.err.println("[scheduledcommand] 错误：执行间隔必须大于0秒，已更改为10秒");
                interval = 10;
            }
        } catch (NumberFormatException e) {
            System.err.println("[scheduledcommand] 错误：时间格式非数字，已更改为10秒");
            interval = 10;
        }

        // 启动定时任务：初始延迟0秒，之后每interval秒执行一次
        scheduler.scheduleAtFixedRate(
            this::executeCommand,
            0,
            interval,
            TimeUnit.SECONDS
        );

        // 定时任务启动成功日志
        System.out.println("[scheduledcommand] 加载任务成功！");
        System.out.println("[scheduledcommand] 执行间隔：" + interval + "秒 | 待执行命令：" + config.command);
        System.out.println("[scheduledcommand] 配置文件路径：" + CONFIG_FILE.getAbsolutePath());
    }

    /**
     * 执行服务器命令（适配MC 1.21，executeWithPrefix无返回值）
     */
    private void executeCommand() {
        if (server == null || server.isStopped()) {
            System.err.println("[scheduledcommand] 警告：服务器未就绪，跳过本次命令执行");
            return;
        }

        // 读取最新配置（支持热修改，无需重启服务器）
        ConfigParser.ScheduledCommand config = ConfigParser.readConfig(CONFIG_FILE);
        String command = config.command;

        // 命令执行开始日志
        System.out.println("\n[scheduledcommand] 开始执行命令：" + command);

        // 主线程同步执行命令（避免线程安全问题）
        server.execute(() -> {
            try {
                CommandManager commandManager = server.getCommandManager();
   
                commandManager.executeWithPrefix(server.getCommandSource(), command);
                // 无异常则视为命令执行成功
                System.out.println("[scheduledcommand] 命令执行成功：" + command);
            } catch (Exception e) {
                // 捕获命令执行异常（如命令不存在、参数错误）
                System.err.println("[scheduledcommand] 命令执行失败：" + command);
                System.err.println("[scheduledcommand] 异常信息：" + e.getMessage());
            }
        });
    }
}