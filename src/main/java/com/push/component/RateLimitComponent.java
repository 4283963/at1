package com.push.component;

import com.google.common.util.concurrent.RateLimiter;
import com.push.enums.ChannelType;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.annotation.PostConstruct;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

@Component
public class RateLimitComponent {

    private ConcurrentHashMap<ChannelType, RateLimiter> rateLimiterMap;

    @Value("${push.rate-limit.sms:100}")
    private double smsRate;

    @Value("${push.rate-limit.app-push:500}")
    private double appPushRate;

    @Value("${push.rate-limit.wechat:200}")
    private double wechatRate;

    @PostConstruct
    public void init() {
        rateLimiterMap = new ConcurrentHashMap<>();
        rateLimiterMap.put(ChannelType.SMS, RateLimiter.create(smsRate));
        rateLimiterMap.put(ChannelType.APP_PUSH, RateLimiter.create(appPushRate));
        rateLimiterMap.put(ChannelType.WECHAT, RateLimiter.create(wechatRate));
    }

    public boolean tryAcquire(ChannelType channelType) {
        RateLimiter rateLimiter = rateLimiterMap.get(channelType);
        if (rateLimiter == null) {
            return true;
        }
        return rateLimiter.tryAcquire();
    }

    public boolean tryAcquire(ChannelType channelType, long timeout, TimeUnit unit) {
        RateLimiter rateLimiter = rateLimiterMap.get(channelType);
        if (rateLimiter == null) {
            return true;
        }
        return rateLimiter.tryAcquire(1, timeout, unit);
    }

    public void acquire(ChannelType channelType) {
        RateLimiter rateLimiter = rateLimiterMap.get(channelType);
        if (rateLimiter != null) {
            rateLimiter.acquire();
        }
    }

    public void setRate(ChannelType channelType, double permitsPerSecond) {
        RateLimiter rateLimiter = rateLimiterMap.get(channelType);
        if (rateLimiter != null) {
            rateLimiter.setRate(permitsPerSecond);
        }
    }

    public double getRate(ChannelType channelType) {
        RateLimiter rateLimiter = rateLimiterMap.get(channelType);
        if (rateLimiter != null) {
            return rateLimiter.getRate();
        }
        return 0;
    }
}
