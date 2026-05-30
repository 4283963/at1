package com.push.dto;

import com.push.enums.ChannelType;
import com.push.enums.MessageUrgency;
import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.io.Serializable;

@Data
public class MessageItem implements Serializable {

    private static final long serialVersionUID = 1L;

    @NotNull(message = "接收者不能为空")
    private String receiver;

    private String title;

    private String content;

    private String templateCode;

    private String templateParams;

    private MessageUrgency urgency;

    private String bizId;

    private String extra;
}
