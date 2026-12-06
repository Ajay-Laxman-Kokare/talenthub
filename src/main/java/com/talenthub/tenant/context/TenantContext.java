package com.talenthub.tenant.context;

import java.util.UUID;

public final class TenantContext {

    private static final ThreadLocal<Context> CURRENT_CONTEXT =
            new ThreadLocal<>();

    private TenantContext() {
    }

    public static void set(
            UUID tenantId,
            UUID membershipId,
            UUID userId
    ) {
        if (tenantId == null || membershipId == null || userId == null) {
            throw new IllegalArgumentException(
                    "Tenant, membership and user IDs are required"
            );
        }

        CURRENT_CONTEXT.set(
                new Context(tenantId, membershipId, userId)
        );
    }

    public static Context get() {
        Context context = CURRENT_CONTEXT.get();

        if (context == null) {
            throw new IllegalStateException(
                    "Tenant context has not been initialized"
            );
        }

        return context;
    }

    public static UUID requireTenantId() {
        return get().tenantId();
    }

    public static UUID requireMembershipId() {
        return get().membershipId();
    }

    public static UUID requireUserId() {
        return get().userId();
    }

    public static void clear() {
        CURRENT_CONTEXT.remove();
    }

    public record Context(
            UUID tenantId,
            UUID membershipId,
            UUID userId
    ) {
    }
}