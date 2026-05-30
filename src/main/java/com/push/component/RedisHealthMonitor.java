package com.push.component;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.connection.RedisConnection;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.concurrent.atomic.AtomicLong;

@Component
public class RedisHealthMonitor {

    private static final Logger logger = LoggerFactory.getLogger(RedisHealthMonitor.class);

    @Autowired
    private RedisTemplate<String, Object> redisTemplate;

    private AtomicLong connectionErrorCount = new AtomicLong(0);
    private AtomicLong lastErrorTime = new AtomicLong(0);

    private static final long ERROR_ALERT_THRESHOLD = 5;
    private static final long ERROR_WINDOW_MS = 60000;

    @Scheduled(fixedRate = 30000)
    public void monitorRedisHealth() {
        try {
            Boolean result = redisTemplate.execute((RedisConnection connection) -> {
                try {
                    String pong = connection.ping();
                    return "PONG".equalsIgnoreCase(pong);
                } finally {
                    connection.close();
                }
            });

            if (Boolean.TRUE.equals(result)) {
                if (connectionErrorCount.get() > 0) {
                    logger.info("Redis连接已恢复正常");
                    connectionErrorCount.set(0);
                }
            } else {
                recordError();
            }
        } catch (Exception e) {
            recordError();
            logger.error("Redis健康检查失败", e);
        }
    }

    private void recordError() {
        long now = System.currentTimeMillis();
        long lastTime = lastErrorTime.get();

        if (now - lastTime > ERROR_WINDOW_MS) {
            connectionErrorCount.set(0);
        }

        connectionErrorCount.incrementAndGet();
        lastErrorTime.set(now);

        if (connectionErrorCount.get() >= ERROR_ALERT_THRESHOLD) {
            logger.error("警告: Redis连接异常次数超过阈值 {}, 可能存在连接池枯竭问题", ERROR_ALERT_THRESHOLD);
        }
    }

    public long getConnectionErrorCount() {
        return connectionErrorCount.get();
    }

    public boolean isRedisHealthy() {
        try {
            return Boolean.TRUE.equals(redisTemplate.execute((RedisConnection connection) -> {
                try {
                    return "PONG".equalsIgnoreCase(connection.ping());
                } finally {
                    connection.close();
                }
            }));
        } catch (Exception e) {
            return false;
        }
    }
}
