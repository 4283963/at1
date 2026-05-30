package com.push.enums;

public enum UserLevel {

    VIP("vip", "VIP用户"),
    NORMAL("normal", "普通用户");

    private String code;
    private String desc;

    UserLevel(String code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public String getCode() {
        return code;
    }

    public String getDesc() {
        return desc;
    }

    public static UserLevel getByCode(String code) {
        for (UserLevel level : values()) {
            if (level.getCode().equals(code)) {
                return level;
            }
        }
        return NORMAL;
    }
}
