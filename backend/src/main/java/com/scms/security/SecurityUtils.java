package com.scms.security;

import com.scms.common.BizException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

/**
 * 当前登录用户工具。
 */
public final class SecurityUtils {
    private SecurityUtils() {}

    public static LoginUser getCurrentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof LoginUser user)) {
            throw BizException.of(401, "未登录或token失效");
        }
        return user;
    }

    public static Integer getUserId() {
        return getCurrentUser().getUserId();
    }

    public static String getRole() {
        return getCurrentUser().getRole();
    }

    public static Integer getRefId() {
        return getCurrentUser().getRefId();
    }

    public static boolean isAdmin() {
        return "ADMIN".equals(getRole());
    }

    public static boolean isTeacher() {
        return "TEACHER".equals(getRole());
    }

    public static boolean isStudent() {
        return "STUDENT".equals(getRole());
    }

    public static void requireAdmin() {
        if (!isAdmin()) throw BizException.of(403, "无权限");
    }
}
