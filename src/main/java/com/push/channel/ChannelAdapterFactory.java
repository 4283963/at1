package com.push.channel;

import com.push.enums.ChannelType;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import javax.annotation.PostConstruct;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
public class ChannelAdapterFactory {

    @Autowired
    private List<ChannelAdapter> channelAdapters;

    private Map<String, ChannelAdapter> adapterMap;

    @PostConstruct
    public void init() {
        adapterMap = new HashMap<>();
        for (ChannelAdapter adapter : channelAdapters) {
            adapterMap.put(adapter.getChannelCode(), adapter);
        }
    }

    public ChannelAdapter getAdapter(ChannelType channelType) {
        if (channelType == null) {
            return null;
        }
        return adapterMap.get(channelType.getCode());
    }

    public ChannelAdapter getAdapter(String channelCode) {
        return adapterMap.get(channelCode);
    }
}
