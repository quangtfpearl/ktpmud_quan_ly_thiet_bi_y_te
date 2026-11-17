package vn.edu.qltbyt.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {
    @Bean OpenAPI openApi() {
        return new OpenAPI().info(new Info().title("Quản lý Thiết bị Y tế — API đồ án").version("0.2.0").description("API quản trị, khoa phòng, danh mục, thiết bị, sửa chữa, bảo trì/kiểm định, tài sản và kho. Các quy tắc đồ án đang dùng được ghi tại docs/12-hoan-thien-nghiep-vu.md; chưa coi là nghiệm thu nghiệp vụ bệnh viện."))
            .components(new Components().addSecuritySchemes("bearerAuth", new SecurityScheme().type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT")))
            .addSecurityItem(new SecurityRequirement().addList("bearerAuth"));
    }
}
