package com.push.consumer;

import com.push.channel.ChannelAdapter;
import com.push.channel.ChannelAdapterFactory;
import com.push.component.RateLimitComponent;
import com.push.entity.PushMessage;
import com.push.enums.UserLevel;
import com.push.service.MessageQueueService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.annotation.PostConstruct;
import javax.annotation.PreDestroy;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;

@Component
public class MessageConsumer {

    private static final Logger logger = LoggerFactory.getLogger(MessageConsumer.class);

    private static final long MIN_IDLE_SLEEP = 10L;
    private static final long MAX_IDLE_SLEEP = 500L;
    private static final long IDLE_BACKOFF_STEP = 10L;

    @Value("${push.consumer.thread-count:10}")
    private int threadCount;

    @Value("${push.consumer.poll-timeout:1000}")
    private long pollTimeout;

    @Autowired
    private MessageQueueService messageQueueService;

    @Autowired
    private ChannelAdapterFactory channelAdapterFactory;

    @Autowired
    private RateLimitComponent rateLimitComponent;

    private ExecutorService executorService;

    private AtomicBoolean running = new AtomicBoolean(true);

    private AtomicLong totalConsumed = new AtomicLong(0);
    private AtomicLong totalSuccess = new AtomicLong(0);
    private AtomicLong totalFailed = new AtomicLong(0);

    @PostConstruct
    public void init() {
        logger.info("初始化消息消费者, 线程数: {}", threadCount);
        executorService = Executors.newFixedThreadPool(threadCount);
        for (int i = 0; i < threadCount; i++) {
            final int threadIndex = i;
            executorService.submit(() -> consume(threadIndex));
        }
        logger.info("消息消费者启动完成");
    }

    private void consume(int threadIndex) {
        logger.info("消费线程 {} 启动", threadIndex);
        long idleSleepTime = MIN_IDLE_SLEEP;

        while (running.get()) {
            try {
                PushMessage message = pollMessage();

                if (message == null) {
                    idleSleepTime = Math.min(idleSleepTime + IDLE_BACKOFF_STEP, MAX_IDLE_SLEEP);
                    try {
                        Thread.sleep(idleSleepTime);
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                        break;
                    }
                    continue;
                }

                idleSleepTime = MIN_IDLE_SLEEP;
                totalConsumed.incrementAndGet();
                processMessage(message);

            } catch (Exception e) {
                logger.error("消费线程 {} 处理异常", threadIndex, e);
                try {
                    Thread.sleep(100);
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
        }
        logger.info("消费线程 {} 停止", threadIndex);
    }

    private PushMessage pollMessage() {
        PushMessage vipMessage = messageQueueService.popMessage(UserLevel.VIP);
        if (vipMessage != null) {
            return vipMessage;
        }
        return messageQueueService.popMessage(UserLevel.NORMAL);
    }

    private void processMessage(PushMessage message) {
        try {
            rateLimitComponent.acquire(message.getChannelType());

            ChannelAdapter adapter = channelAdapterFactory.getAdapter(message.getChannelType());
            if (adapter == null) {
                logger.error("未找到对应的通道适配器, channelType: {}, messageId: {}",
                        message.getChannelType(), message.getMessageId());
                totalFailed.incrementAndGet();
                return;
            }

            message.setSendTime(System.currentTimeMillis());
            boolean success = adapter.send(message);

            if (success) {
                totalSuccess.incrementAndGet();
                logger.info("消息发送成功, messageId: {}, channel: {}, receiver: {}, cost: {}ms",
                        message.getMessageId(), message.getChannelType(), message.getReceiver(),
                        System.currentTimeMillis() - message.getCreateTime());
            } else {
                totalFailed.incrementAndGet();
                logger.warn("消息发送失败, messageId: {}, channel: {}, receiver: {}",
                        message.getMessageId(), message.getChannelType(), message.getReceiver());
            }

            if (totalConsumed.get() % 1000 == 0) {
                logger.info("消费统计 - 总消费: {}, 成功: {}, 失败: {}",
                        totalConsumed.get(), totalSuccess.get(), totalFailed.get());
            }

        } catch (Exception e) {
            totalFailed.incrementAndGet();
            logger.error("处理消息异常, messageId: {}", message.getMessageId(), e);
        }
    }

    @PreDestroy
    public void destroy() {
        logger.info("开始关闭消息消费者");
        running.set(false);
        executorService.shutdown();
        try {
            if (!executorService.awaitTermination(30, TimeUnit.SECONDS)) {
                logger.warn("消费线程未在30秒内完成，强制关闭");
                executorService.shutdownNow();
            }
        } catch (InterruptedException e) {
            executorService.shutdownNow();
            Thread.currentThread().interrupt();
        }
        logger.info("消息消费者已关闭, 最终统计 - 总消费: {}, 成功: {}, 失败: {}",
                totalConsumed.get(), totalSuccess.get(), totalFailed.get());
    }

    public long getTotalConsumed() {
        return totalConsumed.get();
    }

    public long getTotalSuccess() {
        return totalSuccess.get();
    }

    public long getTotalFailed() {
        return totalFailed.get();
    }
}
