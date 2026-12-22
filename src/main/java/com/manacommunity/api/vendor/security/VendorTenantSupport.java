package com.manacommunity.api.vendor.security;

import com.manacommunity.common.exception.UnauthorizedActionException;
import com.manacommunity.common.user.model.AppUser;

/**
 * Centralizes Fail-Closed community scope checks for vendor management endpoints and services.
 */
public final class VendorTenantSupport {

    private VendorTenantSupport() {
    }

    public static AppUser requireUser(AppUser user) {
        if (user == null || user.getId() == null) {
            throw new UnauthorizedActionException("Authentication required");
        }
        return user;
    }

    public static boolean isSuperAdmin(AppUser user) {
        return user != null && (user.hasRole("SUPER_ADMIN") || user.hasRole("ROLE_SUPER_ADMIN"));
    }

    public static Long resolveCommunityId(AppUser user, Long requestedCommunityId) {
        AppUser caller = requireUser(user);
        Long userCommunityId = caller.getCommunity() != null ? caller.getCommunity().getId() : null;
        if (isSuperAdmin(caller)) {
            if (requestedCommunityId != null) {
                return requestedCommunityId;
            }
            if (userCommunityId != null) {
                return userCommunityId;
            }
            throw new UnauthorizedActionException("Community scope is required");
        }
        if (userCommunityId == null) {
            throw new UnauthorizedActionException("Authenticated user is not bound to a community");
        }
        if (requestedCommunityId != null && !requestedCommunityId.equals(userCommunityId)) {
            throw new UnauthorizedActionException("Cross-community access denied");
        }
        return userCommunityId;
    }
}
