package com.push.service;

import com.push.entity.PushMessage;
import com.push.enums.UserLevel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.connection.RedisConnection;
import org.springframework.data.redis.core.RedisCallback;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.serializer.RedisSerializer;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

@Service
public class MessageQueueService {

    private static final Logger logger = LoggerFactory.getLogger(MessageQueueService.class);

    @Value("${push.queue.vip:queue:vip}")
    private String vipQueueKey;

    @Value("${push.queue.normal:queue:normal}")
    private String normalQueueKey;

    @Value("${push.queue.dnd-hold:queue:dnd_hold}")
    private String dndHoldQueueKey;

    @Autowired
    private RedisTemplate<String, Object> redisTemplate;

    public boolean pushMessage(final PushMessage message) {
        try {
            final String queueKey = getQueueKey(message.getUserLevel());
            Long result = redisTemplate.execute(new RedisCallback<Long>() {
                @Override
                public Long doInRedis(RedisConnection connection) throws DataAccessException {
                    RedisSerializer<String> keySerializer = redisTemplate.getStringSerializer();
                    RedisSerializer<Object> valueSerializer = (RedisSerializer<Object>) redisTemplate.getValueSerializer();
                    byte[] keyBytes = keySerializer.serialize(queueKey);
                    byte[] valueBytes = valueSerializer.serialize(message);
                    return connection.rPush(keyBytes, valueBytes);
                }
            });
            boolean success = result != null && result > 0;
            if (success) {
                logger.info("消息已推入队列, messageId: {}, queue: {}", message.getMessageId(), queueKey);
            }
            return success;
        } catch (Exception e) {
            logger.error("消息推入队列失败, messageId: {}", message.getMessageId(), e);
            return false;
        }
    }

    public boolean pushToDndHoldQueue(final PushMessage message) {
        try {
            Long result = redisTemplate.execute(new RedisCallback<Long>() {
                @Override
                public Long doInRedis(RedisConnection connection) throws DataAccessException {
                    RedisSerializer<String> keySerializer = redisTemplate.getStringSerializer();
                    RedisSerializer<Object> valueSerializer = (RedisSerializer<Object>) redisTemplate.getValueSerializer();
                    byte[] keyBytes = keySerializer.serialize(dndHoldQueueKey);
                    byte[] valueBytes = valueSerializer.serialize(message);
                    return connection.rPush(keyBytes, valueBytes);
                }
            });
            boolean success = result != null && result > 0;
            if (success) {
                logger.info("消息已推入DND扣留队列, messageId: {}, scheduledSendTime: {}",
                        message.getMessageId(), message.getScheduledSendTime());
            }
            return success;
        } catch (Exception e) {
            logger.error("消息推入DND扣留队列失败, messageId: {}", message.getMessageId(), e);
            return false;
        }
    }

    public List<PushMessage> popAllFromDndHoldQueue() {
        try {
            return redisTemplate.execute(new RedisCallback<List<PushMessage>>() {
                @Override
                public List<PushMessage> doInRedis(RedisConnection connection) throws DataAccessException {
                    RedisSerializer<String> keySerializer = redisTemplate.getStringSerializer();
                    RedisSerializer<Object> valueSerializer = (RedisSerializer<Object>) redisTemplate.getValueSerializer();
                    byte[] keyBytes = keySerializer.serialize(dndHoldQueueKey);

                    Long queueSize = connection.lLen(keyBytes);
                    if (queueSize == null || queueSize == 0) {
                        return new ArrayList<>();
                    }

                    List<PushMessage> messages = new ArrayList<>();
                    for (long i = 0; i < queueSize; i++) {
                        byte[] valueBytes = connection.lPop(keyBytes);
                        if (valueBytes != null) {
                            Object obj = valueSerializer.deserialize(valueBytes);
                            if (obj != null && obj instanceof PushMessage) {
                                messages.add((PushMessage) obj);
                            }
                        }
                    }
                    return messages;
                }
            });
        } catch (Exception e) {
            logger.error("从DND扣留队列批量获取消息失败", e);
            return new ArrayList<>();
        }
    }

    public long getDndHoldQueueSize() {
        try {
            Long size = redisTemplate.execute(new RedisCallback<Long>() {
                @Override
                public Long doInRedis(RedisConnection connection) throws DataAccessException {
                    RedisSerializer<String> keySerializer = redisTemplate.getStringSerializer();
                    byte[] keyBytes = keySerializer.serialize(dndHoldQueueKey);
                    return connection.lLen(keyBytes);
                }
            });
            return size != null ? size : 0;
        } catch (Exception e) {
            logger.error("获取DND扣留队列大小失败", e);
            return 0;
        }
    }

    public PushMessage popMessage(UserLevel userLevel) {
        try {
            final String queueKey = getQueueKey(userLevel);
            return redisTemplate.execute(new RedisCallback<PushMessage>() {
                @Override
                public PushMessage doInRedis(RedisConnection connection) throws DataAccessException {
                    RedisSerializer<String> keySerializer = redisTemplate.getStringSerializer();
                    RedisSerializer<Object> valueSerializer = (RedisSerializer<Object>) redisTemplate.getValueSerializer();
                    byte[] keyBytes = keySerializer.serialize(queueKey);
                    byte[] valueBytes = connection.lPop(keyBytes);
                    if (valueBytes == null) {
                        return null;
                    }
                    Object obj = valueSerializer.deserialize(valueBytes);
                    if (obj != null && obj instanceof PushMessage) {
                        return (PushMessage) obj;
                    }
                    return null;
                }
            });
        } catch (Exception e) {
            logger.error("从队列获取消息失败, userLevel: {}", userLevel, e);
            return null;
        }
    }

    @Deprecated
    public PushMessage popMessage(UserLevel userLevel, long timeout) {
        return popMessage(userLevel);
    }

    public long getQueueSize(UserLevel userLevel) {
        try {
            final String queueKey = getQueueKey(userLevel);
            Long size = redisTemplate.execute(new RedisCallback<Long>() {
                @Override
                public Long doInRedis(RedisConnection connection) throws DataAccessException {
                    RedisSerializer<String> keySerializer = redisTemplate.getStringSerializer();
                    byte[] keyBytes = keySerializer.serialize(queueKey);
                    return connection.lLen(keyBytes);
                }
            });
            return size != null ? size : 0;
        } catch (Exception e) {
            logger.error("获取队列大小失败, userLevel: {}", userLevel, e);
            return 0;
        }
    }

    private String getQueueKey(UserLevel userLevel) {
        return UserLevel.VIP.equals(userLevel) ? vipQueueKey : normalQueueKey;
    }
}
