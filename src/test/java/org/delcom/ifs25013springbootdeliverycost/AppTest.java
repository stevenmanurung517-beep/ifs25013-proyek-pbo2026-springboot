package org.delcom.ifs25013springbootdeliverycost;

import org.delcom.ifs25013springbootdeliverycost.adapter.presenter.ShippingPresenter;
import org.delcom.ifs25013springbootdeliverycost.domain.repository.IShipmentEstimateRepository;
import org.delcom.ifs25013springbootdeliverycost.domain.repository.IShippingServiceRepository;
import org.delcom.ifs25013springbootdeliverycost.domain.repository.IUserRepository;
import org.delcom.ifs25013springbootdeliverycost.usecase.AuthUseCase;
import org.delcom.ifs25013springbootdeliverycost.usecase.ShipmentUseCase;
import org.delcom.ifs25013springbootdeliverycost.usecase.ShippingAiUseCase;
import org.delcom.ifs25013springbootdeliverycost.usecase.ShippingServiceUseCase;
import org.delcom.ifs25013springbootdeliverycost.usecase.UserUseCase;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;

@SpringBootTest
@ActiveProfiles("test")
class AppTest {

    @Autowired
    private IUserRepository userRepository;

    @Autowired
    private IShippingServiceRepository serviceRepository;

    @Autowired
    private IShipmentEstimateRepository estimateRepository;

    @Autowired
    private AuthUseCase authUseCase;

    @Autowired
    private UserUseCase userUseCase;

    @Autowired
    private ShippingServiceUseCase shippingServiceUseCase;

    @Autowired
    private ShipmentUseCase shipmentUseCase;

    @Autowired
    private ShippingAiUseCase shippingAiUseCase;

    @Autowired
    private ShippingPresenter shippingPresenter;

    @Test
    void contextLoadsAndWiresCleanArchitectureBeans() {
        assertNotNull(userRepository);
        assertNotNull(serviceRepository);
        assertNotNull(estimateRepository);
        assertNotNull(authUseCase);
        assertNotNull(userUseCase);
        assertNotNull(shippingServiceUseCase);
        assertNotNull(shipmentUseCase);
        assertNotNull(shippingAiUseCase);
        assertNotNull(shippingPresenter);
    }

    @Test
    void startupSeedsRootAdminAndDefaultCatalog() {
        assertTrue(userRepository.findByUsername("admin").orElseThrow().isAdmin());
        assertFalse(serviceRepository.findAll().isEmpty());
        assertEquals(serviceRepository.findAll().size(), shippingServiceUseCase.summary().totalServices());
    }

    @Test
    void mainDelegatesToSpringApplicationRun() throws Exception {
        ConfigurableApplicationContext context = mock(ConfigurableApplicationContext.class);
        try (MockedStatic<SpringApplication> mocked = mockStatic(SpringApplication.class)) {
            mocked.when(() -> SpringApplication.run(
                    eq(App.class),
                    any(String[].class)
            )).thenReturn(context);

            App.main(new String[]{"--server.port=0"});

            mocked.verify(() -> SpringApplication.run(
                    eq(App.class),
                    any(String[].class)
            ));
        }
    }
}
