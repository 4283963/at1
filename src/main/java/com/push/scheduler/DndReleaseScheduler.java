package com.push.scheduler;

import com.push.entity.PushMessage;
import com.push.service.DndService;
import com.push.service.MessageQueueService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class DndReleaseScheduler {

    private static final Logger logger = LoggerFactory.getLogger(DndReleaseScheduler.class);

    @Autowired
    private MessageQueueService messageQueueService;

    @Autowired
    private DndService dndService;

    @Scheduled(cron = "${push.dnd.release-cron:0 0 8 * * ?}")
    public void releaseDndHeldMessages() {
        if (!dndService.isDndEnabled()) {
            return;
        }

        logger.info("开始释放DND扣留消息...");

        try {
            long holdQueueSize = messageQueueService.getDndHoldQueueSize();
            if (holdQueueSize == 0) {
                logger.info("DND扣留队列为空，无需释放");
                return;
            }

            logger.info("DND扣留队列中有 {} 条消息待释放", holdQueueSize);

            List<PushMessage> heldMessages = messageQueueService.popAllFromDndHoldQueue();
            int releasedCount = 0;
            int failCount = 0;

            for (PushMessage message : heldMessages) {
                message.setDndHeld(false);
                boolean pushed = messageQueueService.pushMessage(message);
                if (pushed) {
                    releasedCount++;
                } else {
                    failCount++;
                    logger.error("DND消息释放到发送队列失败, messageId: {}", message.getMessageId());
                }
            }

            logger.info("DND扣留消息释放完成, 释放: {}, 失败: {}", releasedCount, failCount);
        } catch (Exception e) {
            logger.error("DND扣留消息释放异常", e);
        }
    }

    @Scheduled(cron = "${push.dnd.check-cron:0 */5 * * * ?}")
    public void checkDndHoldQueue() {
        if (!dndService.isDndEnabled()) {
            return;
        }

        long holdQueueSize = messageQueueService.getDndHoldQueueSize();
        if (holdQueueSize > 0) {
            boolean withinDnd = dndService.isWithinDndPeriod();
            logger.info("DND扣留队列监控 - 待释放消息数: {}, 当前是否在DND时段: {}", holdQueueSize, withinDnd);

            if (!withinDnd && holdQueueSize > 0) {
                logger.info("不在DND时段但仍有扣留消息，触发紧急释放");
                releaseDndHeldMessages();
            }
        }
    }
}
