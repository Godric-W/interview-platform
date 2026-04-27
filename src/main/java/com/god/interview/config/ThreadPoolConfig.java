package com.god.interview.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.concurrent.Executor;
import java.util.concurrent.ThreadPoolExecutor;

@Configuration
@EnableAsync
public class ThreadPoolConfig {

    @Bean(name = "customExecutor")
    public Executor customExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        
        // 1. 核心线程数：核心预留的物理兵力
        int cpuCores = Runtime.getRuntime().availableProcessors();
        executor.setCorePoolSize(cpuCores * 2);

        // 2. 最大线程数：在压力巨大且队列满时，能扩容到的极限
        executor.setMaxPoolSize(cpuCores * 4);

        // 3. 队列容量：阻塞队列的大小。
        // 注意：如果设得太大，最大线程数就没意义了；如果太小，容易触发拒绝策略
        executor.setQueueCapacity(1000); 

        // 4. 线程前缀名：方便在日志和监控中物理追踪
        executor.setThreadNamePrefix("batch-sync-worker-");

        // 5. 拒绝策略：当队列和线程都满了怎么办？
        // CallerRunsPolicy: 由调用者线程（主线程）自己执行。这能起到“负压反馈”作用，让主线程慢下来，防止系统崩溃。
        executor.setRejectedExecutionHandler(new ThreadPoolExecutor.CallerRunsPolicy());

        // 6. 当 JVM 停止时，等待任务执行完再物理销毁
        executor.setWaitForTasksToCompleteOnShutdown(true);
        executor.setAwaitTerminationSeconds(60);

        return executor;
    }
}