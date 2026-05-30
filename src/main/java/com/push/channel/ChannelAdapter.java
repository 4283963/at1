package com.push.channel;

import com.push.entity.PushMessage;

public interface ChannelAdapter {

    boolean send(PushMessage message);

    String getChannelCode();
}
