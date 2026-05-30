package com.push.channel;

import com.alibaba.fastjson.JSON;
import com.push.entity.PushMessage;
import com.push.enums.ChannelType;
import com.push.util.HttpClientUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

@Component
public class WechatChannelAdapter implements ChannelAdapter {

    private static final Logger logger = LoggerFactory.getLogger(WechatChannelAdapter.class);

    @Value("${wechat.gateway.url}")
    private String gatewayUrl;

    @Value("${wechat.gateway.app-id}")
    private String appId;

    @Value("${wechat.gateway.app-secret}")
    private String appSecret;

    @Override
    public boolean send(PushMessage message) {
        try {
            Map<String, Object> request = new HashMap<>();
            request.put("appId", appId);
            request.put("openId", message.getReceiver());
            request.put("title", message.getTitle());
            request.put("content", message.getContent());
            request.put("templateCode", message.getTemplateCode());
            request.put("templateParams", message.getTemplateParams());
            request.put("extra", message.getExtra());

            String response = HttpClientUtil.doPostJson(gatewayUrl, JSON.toJSONString(request));
            logger.info("微信公众号发送结果, messageId: {}, response: {}", message.getMessageId(), response);
            return parseResponse(response);
        } catch (Exception e) {
            logger.error("微信公众号发送失败, messageId: {}", message.getMessageId(), e);
            return false;
        }
    }

    @Override
    public String getChannelCode() {
        return ChannelType.WECHAT.getCode();
    }

    private boolean parseResponse(String response) {
        if (response == null) {
            return false;
        }
        try {
            Map<String, Object> result = JSON.parseObject(response, Map.class);
            Object code = result.get("code");
            Object errcode = result.get("errcode");
            return "0".equals(String.valueOf(code)) || "200".equals(String.valueOf(code))
                    || "0".equals(String.valueOf(errcode));
        } catch (Exception e) {
            logger.error("解析微信响应失败, response: {}", response, e);
            return false;
        }
    }
}
