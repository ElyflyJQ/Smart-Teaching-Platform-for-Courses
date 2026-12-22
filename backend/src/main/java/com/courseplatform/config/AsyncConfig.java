package com.courseplatform.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.concurrent.Executor;

/**
 * 本地异步执行器配置。
 *
 * <p>作用：为在线评测提供有界线程池，替代 Redis/消息队列。线程上限很小，
 * 防止恶意提交耗尽本机资源。member D 实现 judge 模块时可注入名为 judgeExecutor 的 Bean。</p>
 */
@Configuration
public class AsyncConfig {

    @Bean(name = "judgeExecutor")
    public Executor judgeExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(1);
        executor.setMaxPoolSize(2);
        executor.setQueueCapacity(20);
        executor.setThreadNamePrefix("judge-");
        executor.setWaitForTasksToCompleteOnShutdown(true);
        executor.setAwaitTerminationSeconds(10);
        executor.initialize();
        return executor;
    }
}

