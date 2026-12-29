package com.awe.security;

import java.util.Collections;
import java.util.List;

public final class TenantContext {
    private static final ThreadLocal<Long> TENANT_ID = new ThreadLocal<>();
    private static final ThreadLocal<Long> USER_ID = new ThreadLocal<>();
    private static final ThreadLocal<String> SUBJECT_REF = new ThreadLocal<>();
    private static final ThreadLocal<List<String>> ROLES = new ThreadLocal<>();

    private TenantContext() {}

    public static void set(Long tenantId, Long userId, String subjectRef, List<String> roles) {
        TENANT_ID.set(tenantId);
        USER_ID.set(userId);
        SUBJECT_REF.set(subjectRef);
        ROLES.set(roles != null ? List.copyOf(roles) : List.of());
    }

    public static Long getTenantId() { return TENANT_ID.get(); }
    public static Long getUserId() { return USER_ID.get(); }
    public static String getSubjectRef() { return SUBJECT_REF.get(); }
    public static List<String> getRoles() {
        List<String> r = ROLES.get();
        return r != null ? r : Collections.emptyList();
    }

    public static boolean hasRole(String role) {
        return getRoles().stream().anyMatch(r -> r.equalsIgnoreCase(role));
    }

    public static void setTenantOnly(Long tenantId) {
        TENANT_ID.set(tenantId);
    }

    public static void clear() {
        TENANT_ID.remove();
        USER_ID.remove();
        SUBJECT_REF.remove();
        ROLES.remove();
    }
}
