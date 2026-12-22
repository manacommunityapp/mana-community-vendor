package com.manacommunity.api.vendor;

import com.manacommunity.api.user.service.LoggedInUserService;
import com.manacommunity.api.vendor.controller.VmsSlaController;
import com.manacommunity.api.vendor.controller.VmsWorkOrderSignoffController;
import com.manacommunity.api.vendor.dto.*;
import com.manacommunity.api.vendor.entity.*;
import com.manacommunity.api.vendor.repository.*;
import com.manacommunity.api.vendor.service.*;
import com.manacommunity.common.exception.ResourceNotFoundException;
import com.manacommunity.common.exception.UnauthorizedActionException;
import com.manacommunity.common.model.Community;
import com.manacommunity.common.user.model.AppUser;
import com.manacommunity.common.user.security.UserPrincipal;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class VendorTenantIsolationTest {

    @Mock
    private VmsWorkOrderRepository workOrderRepo;
    @Mock
    private VmsVendorRepository vendorRepo;
    @Mock
    private VmsWorkOrderSignoffRepository signoffRepo;
    @Mock
    private VmsSlaMonitoringService slaService;
    @Mock
    private VmsBookingRepository bookingRepo;
    @Mock
    private VmsVendorServiceRepository vendorServiceRepo;
    @Mock
    private VmsPaymentRepository paymentRepo;
    @Mock
    private VmsInvoiceRepository invoiceRepo;
    @Mock
    private VmsContractRepository contractRepo;
    @Mock
    private VmsVendorCategoryRepository categoryRepo;
    @Mock
    private VmsContractSlaRepository contractSlaRepo;
    @Mock
    private VmsSlaBreachLogRepository breachLogRepo;
    @Mock
    private LoggedInUserService loggedInUserService;

    private AppUser userInCommunity(Long userId, Long communityId, String role) {
        Community c = Community.builder().id(communityId).build();
        AppUser u = new AppUser();
        u.setId(userId);
        u.setRole(role);
        u.setCommunity(c);
        return u;
    }

    private UserPrincipal principal(AppUser user) {
        return new UserPrincipal(
                user.getId(),
                "user" + user.getId() + "@mana.test",
                "hash",
                List.of(new SimpleGrantedAuthority("ROLE_" + user.getRole())),
                user
        );
    }

    @Test
    void vendorScopedListEndpointsRejectCrossCommunityVendorId() {
        PageRequest pageable = PageRequest.of(0, 10);
        when(vendorRepo.findByIdAndCommunityId(99L, 1L)).thenReturn(Optional.empty());

        VmsWorkOrderService woService = new VmsWorkOrderService(workOrderRepo, vendorRepo, signoffRepo, slaService);
        assertThrows(ResourceNotFoundException.class,
                () -> woService.getVendorWorkOrders(99L, 1L, null, pageable));

        VmsBookingService bookingService = new VmsBookingService(bookingRepo, vendorRepo, vendorServiceRepo);
        assertThrows(ResourceNotFoundException.class,
                () -> bookingService.getVendorBookings(99L, 1L, null, pageable));

        VmsPaymentService paymentService = new VmsPaymentService(paymentRepo, vendorRepo, invoiceRepo);
        assertThrows(ResourceNotFoundException.class,
                () -> paymentService.getVendorPayments(99L, 1L, pageable));

        VmsContractService contractService = new VmsContractService(contractRepo, vendorRepo);
        assertThrows(ResourceNotFoundException.class,
                () -> contractService.getVendorContracts(99L, 1L, pageable));

        VmsServiceCatalogService catalogService = new VmsServiceCatalogService(vendorServiceRepo, vendorRepo, categoryRepo);
        assertThrows(ResourceNotFoundException.class,
                () -> catalogService.getVendorServices(99L, 1L));
    }

    @Test
    void crossCommunityFkReferencesAreRejectedOnCreate() {
        Community comm1 = Community.builder().id(1L).build();
        AppUser caller = userInCommunity(10L, 1L, "ADMIN");

        VmsBookingService bookingService = new VmsBookingService(bookingRepo, vendorRepo, vendorServiceRepo);
        BookingRequest bookingReq = new BookingRequest();
        bookingReq.setVendorId(5L);
        bookingReq.setServiceId(88L);
        when(vendorRepo.findByIdAndCommunityId(5L, 1L)).thenReturn(Optional.of(VmsVendor.builder().id(5L).build()));
        when(vendorServiceRepo.findByIdAndCommunityId(88L, 1L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> bookingService.create(bookingReq, caller, comm1));

        VmsPaymentService paymentService = new VmsPaymentService(paymentRepo, vendorRepo, invoiceRepo);
        PaymentRequest payReq = new PaymentRequest();
        payReq.setVendorId(5L);
        payReq.setInvoiceId(77L);
        payReq.setAmount(BigDecimal.TEN);
        payReq.setPaymentDate(LocalDate.now());
        when(invoiceRepo.findByIdAndCommunityId(77L, 1L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> paymentService.recordPayment(payReq, caller, comm1));
    }

    @Test
    void signoffAndSlaControllersEnforceCallerCommunityScope() {
        AppUser adminComm1 = userInCommunity(10L, 1L, "COMMUNITY_ADMIN");
        UserPrincipal principal = principal(adminComm1);
        when(loggedInUserService.resolve(principal)).thenReturn(adminComm1);

        VmsWorkOrderService woService = new VmsWorkOrderService(workOrderRepo, vendorRepo, signoffRepo, slaService);
        VmsWorkOrderSignoffController signoffController = new VmsWorkOrderSignoffController(woService, loggedInUserService);
        assertThrows(UnauthorizedActionException.class,
                () -> signoffController.generateHandoverOtp(1L, 2L, new HandoverOtpRequestDto(), principal));

        VmsSlaMonitoringService realSlaService = new VmsSlaMonitoringService(contractSlaRepo, breachLogRepo, contractRepo);
        VmsSlaController slaController = new VmsSlaController(realSlaService, loggedInUserService);
        assertThrows(UnauthorizedActionException.class,
                () -> slaController.getCommunityBreaches(2L, PageRequest.of(0, 10), principal));

        when(contractRepo.findByIdAndCommunityId(50L, 1L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class,
                () -> slaController.getContractSlas(50L, principal));
    }
}
