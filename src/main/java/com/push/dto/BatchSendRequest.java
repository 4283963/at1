package com.push.dto;

import com.push.enums.ChannelType;
import lombok.Data;

import javax.validation.Valid;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.NotNull;
import java.io.Serializable;
import java.util.List;

@Data
public class BatchSendRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    @NotBlank(message = "用户ID不能为空")
    private String userId;

    @NotNull(message = "通道类型不能为空")
    private ChannelType channelType;

    @NotEmpty(message = "消息列表不能为空")
    @Valid
    private List<MessageItem> messages;
}
