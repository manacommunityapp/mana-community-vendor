package com.manacommunity.api.vendor.controller;

import com.manacommunity.api.user.service.LoggedInUserService;
import com.manacommunity.api.vendor.dto.HandoverOtpRequestDto;
import com.manacommunity.api.vendor.dto.HandoverSignoffRequestDto;
import com.manacommunity.api.vendor.dto.WorkOrderResponse;
import com.manacommunity.api.vendor.dto.WorkOrderSignoffResponseDto;
import com.manacommunity.api.vendor.security.VendorTenantSupport;
import com.manacommunity.api.vendor.service.VmsWorkOrderService;
import com.manacommunity.common.user.model.AppUser;
import com.manacommunity.common.user.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/vms/work-orders")
@RequiredArgsConstructor
public class VmsWorkOrderSignoffController {

    private final VmsWorkOrderService workOrderService;
    private final LoggedInUserService loggedInUserService;

    @PostMapping("/{id}/handover-otp")
    @PreAuthorize("hasAuthority('Manage Work Orders') or hasAnyRole('ADMIN','COMMUNITY_ADMIN','COMMUNITY_MGMT_ADMIN','SUPER_ADMIN','OPS_MANAGER','FACILITY_MANAGER','VENDOR')")
    public ResponseEntity<WorkOrderSignoffResponseDto> generateHandoverOtp(
            @PathVariable Long id,
            @RequestParam(required = false) Long communityId,
            @RequestBody HandoverOtpRequestDto dto,
            @AuthenticationPrincipal UserPrincipal principal) {
        AppUser user = loggedInUserService.resolve(principal);
        Long resolvedCommunityId = VendorTenantSupport.resolveCommunityId(user, communityId);
        return ResponseEntity.ok(workOrderService.generateHandoverOtp(id, resolvedCommunityId, dto));
    }

    @PostMapping("/{id}/sign-off")
    @PreAuthorize("hasAuthority('Manage Work Orders') or hasAuthority('Book Vendor Service') or hasAnyRole('ADMIN','COMMUNITY_ADMIN','COMMUNITY_MGMT_ADMIN','SUPER_ADMIN','RESIDENT','USER')")
    public ResponseEntity<WorkOrderResponse> completeWithSignoff(
            @PathVariable Long id,
            @RequestParam(required = false) Long communityId,
            @RequestBody HandoverSignoffRequestDto dto,
            @AuthenticationPrincipal UserPrincipal principal) {
        AppUser user = loggedInUserService.resolve(principal);
        Long resolvedCommunityId = VendorTenantSupport.resolveCommunityId(user, communityId);
        return ResponseEntity.ok(workOrderService.completeWithSignoff(id, resolvedCommunityId, dto));
    }
}
