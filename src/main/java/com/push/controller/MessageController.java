package com.push.controller;

import com.push.dto.ApiResponse;
import com.push.dto.BatchSendRequest;
import com.push.dto.MessageItem;
import com.push.entity.PushMessage;
import com.push.enums.MessageUrgency;
import com.push.enums.UserLevel;
import com.push.service.DndService;
import com.push.service.MessageQueueService;
import com.push.service.UserPackageService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v2/message")
@Validated
public class MessageController {

    private static final Logger logger = LoggerFactory.getLogger(MessageController.class);

    @Autowired
    private MessageQueueService messageQueueService;

    @Autowired
    private UserPackageService userPackageService;

    @Autowired
    private DndService dndService;

    @PostMapping("/send")
    public ApiResponse<Map<String, Object>> batchSend(@RequestBody @Valid BatchSendRequest request) {
        logger.info("收到批量发送请求, userId: {}, channelType: {}, messageCount: {}",
                request.getUserId(), request.getChannelType(), request.getMessages().size());

        try {
            UserLevel userLevel = userPackageService.getUserLevel(request.getUserId());
            logger.info("用户级别, userId: {}, userLevel: {}", request.getUserId(), userLevel);

            int successCount = 0;
            int failCount = 0;
            int dndHeldCount = 0;

            for (MessageItem item : request.getMessages()) {
                PushMessage message = buildMessage(request, item, userLevel);

                if (dndService.shouldHoldMessage(message)) {
                    dndService.markMessageAsHeld(message);
                    boolean held = messageQueueService.pushToDndHoldQueue(message);
                    if (held) {
                        dndHeldCount++;
                        successCount++;
                    } else {
                        failCount++;
                    }
                } else {
                    boolean pushed = messageQueueService.pushMessage(message);
                    if (pushed) {
                        successCount++;
                    } else {
                        failCount++;
                    }
                }
            }

            Map<String, Object> result = new HashMap<>();
            result.put("total", request.getMessages().size());
            result.put("success", successCount);
            result.put("fail", failCount);
            result.put("dndHeld", dndHeldCount);
            result.put("userLevel", userLevel.getCode());

            return ApiResponse.success(result);
        } catch (Exception e) {
            logger.error("批量发送请求处理失败", e);
            return ApiResponse.fail("系统异常: " + e.getMessage());
        }
    }

    private PushMessage buildMessage(BatchSendRequest request, MessageItem item, UserLevel userLevel) {
        PushMessage message = new PushMessage();
        message.setMessageId(UUID.randomUUID().toString().replace("-", ""));
        message.setUserId(request.getUserId());
        message.setUserLevel(userLevel);
        message.setChannelType(request.getChannelType());
        message.setUrgency(item.getUrgency() != null ? item.getUrgency() : MessageUrgency.NORMAL);
        message.setReceiver(item.getReceiver());
        message.setTitle(item.getTitle());
        message.setContent(item.getContent());
        message.setTemplateCode(item.getTemplateCode());
        message.setTemplateParams(item.getTemplateParams());
        message.setBizId(item.getBizId());
        message.setExtra(item.getExtra());
        message.setCreateTime(System.currentTimeMillis());
        return message;
    }
}
