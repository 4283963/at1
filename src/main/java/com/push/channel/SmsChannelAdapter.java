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
public class SmsChannelAdapter implements ChannelAdapter {

    private static final Logger logger = LoggerFactory.getLogger(SmsChannelAdapter.class);

    @Value("${sms.gateway.url}")
    private String gatewayUrl;

    @Value("${sms.gateway.app-key}")
    private String appKey;

    @Value("${sms.gateway.app-secret}")
    private String appSecret;

    @Override
    public boolean send(PushMessage message) {
        try {
            Map<String, String> params = new HashMap<>();
            params.put("appKey", appKey);
            params.put("mobile", message.getReceiver());
            params.put("content", message.getContent());
            params.put("templateCode", message.getTemplateCode());
            params.put("templateParams", message.getTemplateParams());

            String response = HttpClientUtil.doPost(gatewayUrl, params);
            logger.info("短信发送结果, messageId: {}, response: {}", message.getMessageId(), response);
            return parseResponse(response);
        } catch (Exception e) {
            logger.error("短信发送失败, messageId: {}", message.getMessageId(), e);
            return false;
        }
    }

    @Override
    public String getChannelCode() {
        return ChannelType.SMS.getCode();
    }

    private boolean parseResponse(String response) {
        if (response == null) {
            return false;
        }
        try {
            Map<String, Object> result = JSON.parseObject(response, Map.class);
            Object code = result.get("code");
            return "0".equals(String.valueOf(code)) || "200".equals(String.valueOf(code));
        } catch (Exception e) {
            logger.error("解析短信响应失败, response: {}", response, e);
            return false;
        }
    }
}
