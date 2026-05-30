package com.push.controller;

import com.push.component.RedisHealthMonitor;
import com.push.consumer.MessageConsumer;
import com.push.dto.ApiResponse;
import com.push.enums.UserLevel;
import com.push.service.DndService;
import com.push.service.MessageQueueService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/v2/monitor")
public class MonitorController {

    private static final Logger logger = LoggerFactory.getLogger(MonitorController.class);

    @Autowired
    private MessageConsumer messageConsumer;

    @Autowired
    private MessageQueueService messageQueueService;

    @Autowired
    private DndService dndService;

    @Autowired
    private RedisHealthMonitor redisHealthMonitor;

    @GetMapping("/status")
    public ApiResponse<Map<String, Object>> getStatus() {
        Map<String, Object> status = new HashMap<>();

        Map<String, Object> consumerStats = new HashMap<>();
        consumerStats.put("totalConsumed", messageConsumer.getTotalConsumed());
        consumerStats.put("totalSuccess", messageConsumer.getTotalSuccess());
        consumerStats.put("totalFailed", messageConsumer.getTotalFailed());
        status.put("consumer", consumerStats);

        Map<String, Object> queueStats = new HashMap<>();
        queueStats.put("vipQueueSize", messageQueueService.getQueueSize(UserLevel.VIP));
        queueStats.put("normalQueueSize", messageQueueService.getQueueSize(UserLevel.NORMAL));
        queueStats.put("dndHoldQueueSize", messageQueueService.getDndHoldQueueSize());
        status.put("queue", queueStats);

        Map<String, Object> dndStats = new HashMap<>();
        dndStats.put("enabled", dndService.isDndEnabled());
        dndStats.put("currentlyInDndPeriod", dndService.isWithinDndPeriod());
        dndStats.put("dndStartHour", dndService.getDndStartHour());
        dndStats.put("dndEndHour", dndService.getDndEndHour());
        dndStats.put("releaseHour", dndService.getDndReleaseHour());
        status.put("dnd", dndStats);

        Map<String, Object> redisStats = new HashMap<>();
        redisStats.put("healthy", redisHealthMonitor.isRedisHealthy());
        redisStats.put("connectionErrorCount", redisHealthMonitor.getConnectionErrorCount());
        status.put("redis", redisStats);

        status.put("timestamp", System.currentTimeMillis());

        return ApiResponse.success(status);
    }

    @GetMapping("/health")
    public ApiResponse<String> healthCheck() {
        boolean redisHealthy = redisHealthMonitor.isRedisHealthy();
        if (redisHealthy) {
            return ApiResponse.success("OK");
        } else {
            return ApiResponse.fail(503, "Redis connection failed");
        }
    }
}
