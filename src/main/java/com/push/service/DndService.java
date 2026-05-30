package com.push.service;

import com.push.entity.PushMessage;
import com.push.enums.MessageUrgency;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;

@Service
public class DndService {

    private static final Logger logger = LoggerFactory.getLogger(DndService.class);

    @Value("${push.dnd.enabled:true}")
    private boolean dndEnabled;

    @Value("${push.dnd.start-hour:1}")
    private int dndStartHour;

    @Value("${push.dnd.end-hour:6}")
    private int dndEndHour;

    @Value("${push.dnd.release-hour:8}")
    private int dndReleaseHour;

    @Value("${push.dnd.release-minute:0}")
    private int dndReleaseMinute;

    public boolean shouldHoldMessage(PushMessage message) {
        if (!dndEnabled) {
            return false;
        }

        if (message.getUrgency() != null && message.getUrgency().isBypassDnd()) {
            logger.debug("紧急消息绕过DND, messageId: {}, urgency: {}",
                    message.getMessageId(), message.getUrgency());
            return false;
        }

        return isWithinDndPeriod();
    }

    public boolean isWithinDndPeriod() {
        if (!dndEnabled) {
            return false;
        }

        int currentHour = LocalTime.now().getHour();

        if (dndStartHour <= dndEndHour) {
            return currentHour >= dndStartHour && currentHour < dndEndHour;
        } else {
            return currentHour >= dndStartHour || currentHour < dndEndHour;
        }
    }

    public boolean isReleaseTime() {
        if (!dndEnabled) {
            return true;
        }

        LocalDateTime now = LocalDateTime.now();
        LocalTime releaseTime = LocalTime.of(dndReleaseHour, dndReleaseMinute);
        LocalTime currentTime = now.toLocalTime();

        return !currentTime.isBefore(releaseTime) && currentTime.isBefore(releaseTime.plusMinutes(5));
    }

    public long calculateScheduledSendTime() {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime scheduledTime = now.toLocalDate()
                .atTime(dndReleaseHour, dndReleaseMinute);

        if (!scheduledTime.isAfter(now)) {
            scheduledTime = scheduledTime.plusDays(1);
        }

        return scheduledTime.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
    }

    public void markMessageAsHeld(PushMessage message) {
        long scheduledTime = calculateScheduledSendTime();
        message.setDndHeld(true);
        message.setScheduledSendTime(scheduledTime);
        logger.info("消息被DND扣留, messageId: {}, scheduledSendTime: {}",
                message.getMessageId(), scheduledTime);
    }

    public boolean isReadyToRelease(PushMessage message) {
        if (!message.isDndHeld()) {
            return true;
        }
        if (message.getScheduledSendTime() == null) {
            return true;
        }
        return System.currentTimeMillis() >= message.getScheduledSendTime();
    }

    public int getDndStartHour() {
        return dndStartHour;
    }

    public int getDndEndHour() {
        return dndEndHour;
    }

    public int getDndReleaseHour() {
        return dndReleaseHour;
    }

    public boolean isDndEnabled() {
        return dndEnabled;
    }
}
