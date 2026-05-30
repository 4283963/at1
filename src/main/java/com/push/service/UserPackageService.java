package com.push.service;

import com.push.enums.UserLevel;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;
import java.util.HashMap;
import java.util.Map;

@Service
public class UserPackageService {

    private Map<String, UserLevel> userPackageMap;

    @PostConstruct
    public void init() {
        userPackageMap = new HashMap<>();
        userPackageMap.put("user_001", UserLevel.VIP);
        userPackageMap.put("user_002", UserLevel.VIP);
        userPackageMap.put("user_003", UserLevel.NORMAL);
        userPackageMap.put("user_004", UserLevel.NORMAL);
    }

    public UserLevel getUserLevel(String userId) {
        UserLevel userLevel = userPackageMap.get(userId);
        return userLevel != null ? userLevel : UserLevel.NORMAL;
    }

    public boolean isVipUser(String userId) {
        return UserLevel.VIP.equals(getUserLevel(userId));
    }
}
