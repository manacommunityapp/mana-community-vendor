package com.manacommunity.api.vendor.controller;

import com.manacommunity.api.user.service.LoggedInUserService;
import com.manacommunity.api.vendor.dto.CreateContractSlaRequestDto;
import com.manacommunity.api.vendor.dto.ReviewBreachRequestDto;
import com.manacommunity.api.vendor.dto.SlaBreachResponseDto;
import com.manacommunity.api.vendor.entity.VmsContractSla;
import com.manacommunity.api.vendor.security.VendorTenantSupport;
import com.manacommunity.api.vendor.service.VmsSlaMonitoringService;
import com.manacommunity.common.user.model.AppUser;
import com.manacommunity.common.user.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/vms/slas")
@RequiredArgsConstructor
@PreAuthorize("hasAuthority('Manage Contracts') or hasAuthority('Manage Vendors') or hasAnyRole('ADMIN','COMMUNITY_ADMIN','COMMUNITY_MGMT_ADMIN','SUPER_ADMIN','OPS_MANAGER','FACILITY_MANAGER')")
public class VmsSlaController {

    private final VmsSlaMonitoringService slaService;
    private final LoggedInUserService loggedInUserService;

    @PostMapping("/contracts/{contractId}")
    public ResponseEntity<VmsContractSla> createContractSla(
            @PathVariable Long contractId,
            @RequestBody CreateContractSlaRequestDto dto,
            @AuthenticationPrincipal UserPrincipal principal) {
        AppUser user = loggedInUserService.resolve(principal);
        Long communityId = VendorTenantSupport.resolveCommunityId(user, null);
        return ResponseEntity.ok(slaService.createContractSla(contractId, communityId, dto));
    }

    @GetMapping("/contracts/{contractId}")
    public ResponseEntity<List<VmsContractSla>> getContractSlas(
            @PathVariable Long contractId,
            @AuthenticationPrincipal UserPrincipal principal) {
        AppUser user = loggedInUserService.resolve(principal);
        Long communityId = VendorTenantSupport.resolveCommunityId(user, null);
        return ResponseEntity.ok(slaService.getContractSlas(contractId, communityId));
    }

    @PostMapping("/breaches/{breachId}/review")
    public ResponseEntity<SlaBreachResponseDto> reviewBreach(
            @PathVariable Long breachId,
            @RequestParam(required = false) Long communityId,
            @RequestBody ReviewBreachRequestDto dto,
            @AuthenticationPrincipal UserPrincipal principal) {
        AppUser user = loggedInUserService.resolve(principal);
        Long resolvedCommunityId = VendorTenantSupport.resolveCommunityId(user, communityId);
        return ResponseEntity.ok(slaService.reviewBreach(breachId, resolvedCommunityId, dto));
    }

    @GetMapping("/breaches")
    public ResponseEntity<Page<SlaBreachResponseDto>> getCommunityBreaches(
            @RequestParam(required = false) Long communityId,
            Pageable pageable,
            @AuthenticationPrincipal UserPrincipal principal) {
        AppUser user = loggedInUserService.resolve(principal);
        Long resolvedCommunityId = VendorTenantSupport.resolveCommunityId(user, communityId);
        return ResponseEntity.ok(slaService.getBreachesByCommunity(resolvedCommunityId, pageable));
    }

    @GetMapping("/vendors/{vendorId}/breaches")
    public ResponseEntity<Page<SlaBreachResponseDto>> getVendorBreaches(
            @PathVariable Long vendorId,
            Pageable pageable,
            @AuthenticationPrincipal UserPrincipal principal) {
        AppUser user = loggedInUserService.resolve(principal);
        Long communityId = VendorTenantSupport.resolveCommunityId(user, null);
        return ResponseEntity.ok(slaService.getBreachesByVendor(vendorId, communityId, pageable));
    }
}
