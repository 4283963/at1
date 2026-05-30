package com.push.entity;

import com.push.enums.ChannelType;
import com.push.enums.MessageUrgency;
import com.push.enums.UserLevel;
import lombok.Data;

import java.io.Serializable;

@Data
public class PushMessage implements Serializable {

    private static final long serialVersionUID = 1L;

    private String messageId;

    private String userId;

    private UserLevel userLevel;

    private ChannelType channelType;

    private MessageUrgency urgency;

    private String receiver;

    private String title;

    private String content;

    private String templateCode;

    private String templateParams;

    private Long createTime;

    private Long scheduledSendTime;

    private Long sendTime;

    private String bizId;

    private String extra;

    private boolean dndHeld;
}
