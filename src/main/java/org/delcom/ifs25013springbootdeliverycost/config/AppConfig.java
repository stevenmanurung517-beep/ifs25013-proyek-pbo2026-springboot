package org.delcom.ifs25013springbootdeliverycost.config;

import org.delcom.ifs25013springbootdeliverycost.adapter.ai.OpenAiShippingService;
import org.delcom.ifs25013springbootdeliverycost.adapter.presenter.EstimateCsvExporter;
import org.delcom.ifs25013springbootdeliverycost.adapter.presenter.ShippingPresenter;
import org.delcom.ifs25013springbootdeliverycost.adapter.repository.JdbcShipmentEstimateRepository;
import org.delcom.ifs25013springbootdeliverycost.adapter.repository.JdbcShippingServiceRepository;
import org.delcom.ifs25013springbootdeliverycost.adapter.repository.JdbcUserRepository;
import org.delcom.ifs25013springbootdeliverycost.adapter.repository.SchemaInitializer;
import org.delcom.ifs25013springbootdeliverycost.adapter.security.BcryptPasswordHasher;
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
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import javax.sql.DataSource;

/**
 * Composition root Spring: merakit dependency antar-layer.
 */
@Configuration
public class AppConfig {

    @Bean
    public IUserRepository userRepository(DataSource dataSource) {
        SchemaInitializer.initialize(dataSource);
        return new JdbcUserRepository(dataSource);
    }

    @Bean
    public IShippingServiceRepository shippingServiceRepository(DataSource dataSource) {
        return new JdbcShippingServiceRepository(dataSource);
    }

    @Bean
    public IShipmentEstimateRepository shipmentEstimateRepository(DataSource dataSource) {
        return new JdbcShipmentEstimateRepository(dataSource);
    }

    @Bean
    public IPasswordHasher passwordHasher() {
        return new BcryptPasswordHasher();
    }

    @Bean
    public AuthUseCase authUseCase(IUserRepository userRepository, IPasswordHasher passwordHasher) {
        return new AuthUseCase(userRepository, passwordHasher);
    }

    @Bean
    public UserUseCase userUseCase(IUserRepository userRepository, IPasswordHasher passwordHasher) {
        return new UserUseCase(userRepository, passwordHasher);
    }

    @Bean
    public ShippingServiceUseCase shippingServiceUseCase(
            IShippingServiceRepository serviceRepository,
            IShipmentEstimateRepository estimateRepository
    ) {
        return new ShippingServiceUseCase(serviceRepository, estimateRepository);
    }

    @Bean
    public ShipmentUseCase shipmentUseCase(
            IShippingServiceRepository serviceRepository,
            IShipmentEstimateRepository estimateRepository
    ) {
        return new ShipmentUseCase(serviceRepository, estimateRepository);
    }

    @Bean
    public IShippingAiService shippingAiService(
            @Value("${OPENAI_ENDPOINT:https://delcom.org/api/v1}") String endpoint,
            @Value("${OPENAI_KEY:key}") String key,
            @Value("${OPENAI_MODEL:nama-model}") String model
    ) {
        return new OpenAiShippingService(endpoint, key, model);
    }

    @Bean
    public ShippingAiUseCase shippingAiUseCase(
            IShippingAiService aiService,
            IShippingServiceRepository serviceRepository,
            ShipmentUseCase shipmentUseCase
    ) {
        return new ShippingAiUseCase(aiService, serviceRepository, shipmentUseCase);
    }

    @Bean
    public ShippingPresenter shippingPresenter() {
        return new ShippingPresenter();
    }

    @Bean
    public EstimateCsvExporter estimateCsvExporter() {
        return new EstimateCsvExporter();
    }

    @Bean
    public FileStorage fileStorage(@Value("${app.upload-dir:uploads}") String uploadDir) {
        return new FileStorage(uploadDir);
    }

    /** Seed data awal: akun admin dari .env dan katalog tarif contoh. */
    @Bean
    public ApplicationRunner seedInitialData(
            AuthUseCase authUseCase,
            ShippingServiceUseCase shippingServiceUseCase,
            @Value("${app.root-username:admin}") String rootUsername,
            @Value("${app.root-password:admin}") String rootPassword
    ) {
        return args -> {
            authUseCase.ensureRootAdmin(rootUsername, rootPassword);
            shippingServiceUseCase.seedDefaultsIfEmpty();
        };
    }

    @Bean
    public WebMvcConfigurer uploadResourceConfigurer(FileStorage fileStorage) {
        return new WebMvcConfigurer() {
            @Override
            public void addResourceHandlers(ResourceHandlerRegistry registry) {
                String location = fileStorage.root().toUri().toString();
                if (!location.endsWith("/")) {
                    location = location + "/";
                }
                registry.addResourceHandler("/uploads/**").addResourceLocations(location);
            }
        };
    }
}
