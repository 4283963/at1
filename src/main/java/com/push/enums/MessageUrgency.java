package com.push.enums;

public enum MessageUrgency {

    URGENT("urgent", "紧急消息", true),
    NORMAL("normal", "普通消息", false);

    private String code;
    private String desc;
    private boolean bypassDnd;

    MessageUrgency(String code, String desc, boolean bypassDnd) {
        this.code = code;
        this.desc = desc;
        this.bypassDnd = bypassDnd;
    }

    public String getCode() {
        return code;
    }

    public String getDesc() {
        return desc;
    }

    public boolean isBypassDnd() {
        return bypassDnd;
    }

    public static MessageUrgency getByCode(String code) {
        for (MessageUrgency urgency : values()) {
            if (urgency.getCode().equals(code)) {
                return urgency;
            }
        }
        return NORMAL;
    }
}
