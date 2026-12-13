package org.delcom.ifs25013springbootdeliverycost.config;

import org.delcom.ifs25013springbootdeliverycost.adapter.presenter.EstimateCsvExporter;
import org.delcom.ifs25013springbootdeliverycost.adapter.presenter.ShippingPresenter;
import org.delcom.ifs25013springbootdeliverycost.adapter.storage.FileStorage;
import org.delcom.ifs25013springbootdeliverycost.domain.repository.IPasswordHasher;
import org.delcom.ifs25013springbootdeliverycost.domain.repository.IShipmentEstimateRepository;
import org.delcom.ifs25013springbootdeliverycost.domain.repository.IShippingAiService;
import org.delcom.ifs25013springbootdeliverycost.domain.repository.IShippingServiceRepository;
import org.delcom.ifs25013springbootdeliverycost.domain.repository.IUserRepository;
import org.delcom.ifs25013springbootdeliverycost.usecase.AuthUseCase;
import org.delcom.ifs25013springbootdeliverycost.usecase.ShipmentUseCase;
import org.delcom.ifs25013springbootdeliverycost.usecase.ShippingAiUseCase;
import org.delcom.ifs25013springbootdeliverycost.usecase.ShippingServiceUseCase;
import org.delcom.ifs25013springbootdeliverycost.usecase.UserUseCase;
import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;

import javax.sql.DataSource;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AppConfigTest {

    @TempDir
    Path tempDir;

    @Test
    void wiresBeansAndSeedsInitialData() throws Exception {
        AppConfig config = new AppConfig();
        DataSource dataSource = createDataSource();

        IUserRepository userRepository = config.userRepository(dataSource);
        IShippingServiceRepository serviceRepository = config.shippingServiceRepository(dataSource);
        IShipmentEstimateRepository estimateRepository = config.shipmentEstimateRepository(dataSource);
        IPasswordHasher passwordHasher = config.passwordHasher();
        AuthUseCase authUseCase = config.authUseCase(userRepository, passwordHasher);
        UserUseCase userUseCase = config.userUseCase(userRepository, passwordHasher);
        ShippingServiceUseCase serviceUseCase = config.shippingServiceUseCase(serviceRepository, estimateRepository);
        ShipmentUseCase shipmentUseCase = config.shipmentUseCase(serviceRepository, estimateRepository);
        IShippingAiService aiService = config.shippingAiService("http://localhost:8080/v1", "test-key", "gpt-4o-mini");
        ShippingAiUseCase aiUseCase = config.shippingAiUseCase(aiService, serviceRepository, shipmentUseCase);
        ShippingPresenter presenter = config.shippingPresenter();
        EstimateCsvExporter csvExporter = config.estimateCsvExporter();
        FileStorage fileStorage = config.fileStorage(tempDir.toString());

        assertNotNull(userRepository);
        assertNotNull(estimateRepository);
        assertNotNull(userUseCase);
        assertNotNull(aiUseCase);
        assertNotNull(presenter);
        assertNotNull(csvExporter);
        assertNotNull(fileStorage);

        config.seedInitialData(authUseCase, serviceUseCase, "admin", "admin")
                .run(new DefaultApplicationArguments());
        // seed kedua tidak boleh menggandakan data
        config.seedInitialData(authUseCase, serviceUseCase, "admin", "admin")
                .run(new DefaultApplicationArguments());

        assertEquals(1, userRepository.findAll().size());
        assertTrue(userRepository.findByUsername("admin").orElseThrow().isAdmin());
        assertTrue(passwordHasher.matches("admin", userRepository.findByUsername("admin").orElseThrow().getPasswordHash()));
        assertEquals(8, serviceRepository.findAll().size());
    }

    @Test
    void registersUploadResourceHandlerForExistingAndMissingFolders() {
        AppConfig config = new AppConfig();

        registerUploads(config, new FileStorage(tempDir.toString()));
        registerUploads(config, new FileStorage(tempDir.resolve("belum-ada").toString()));
    }

    private void registerUploads(AppConfig config, FileStorage storage) {
        ResourceHandlerRegistry registry = mock(ResourceHandlerRegistry.class);
        ResourceHandlerRegistration registration = mock(ResourceHandlerRegistration.class);
        when(registry.addResourceHandler(anyString())).thenReturn(registration);
        when(registration.addResourceLocations(anyString())).thenReturn(registration);

        config.uploadResourceConfigurer(storage).addResourceHandlers(registry);

        verify(registry).addResourceHandler("/uploads/**");
        verify(registration).addResourceLocations(anyString());
    }

    private DataSource createDataSource() {
        JdbcDataSource dataSource = new JdbcDataSource();
        dataSource.setURL("jdbc:h2:mem:appconfig_" + System.nanoTime() + ";MODE=PostgreSQL;DB_CLOSE_DELAY=-1;DATABASE_TO_LOWER=TRUE");
        dataSource.setUser("sa");
        dataSource.setPassword("");
        return dataSource;
    }
}
