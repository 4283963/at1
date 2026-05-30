package com.push.enums;

public enum ChannelType {

    SMS("sms", "短信"),
    APP_PUSH("app_push", "App推送"),
    WECHAT("wechat", "微信公众号");

    private String code;
    private String desc;

    ChannelType(String code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public String getCode() {
        return code;
    }

    public String getDesc() {
        return desc;
    }

    public static ChannelType getByCode(String code) {
        for (ChannelType type : values()) {
            if (type.getCode().equals(code)) {
                return type;
            }
        }
        return null;
    }
}
