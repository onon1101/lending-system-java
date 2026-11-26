package onon1101.lendingsystem;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Info;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.context.event.EventListener;

// todo: jwt token 裡面加入 session id，控制會話
// todo: 改成 Async
@OpenAPIDefinition(
        info = @Info(title = "Lending System API", version = "v1", description = "借貸系統後端 API 文件"))
@SpringBootApplication
@ConfigurationPropertiesScan
public class LendingSystemApplication {

    public static void main(String[] args) {
        SpringApplication.run(LendingSystemApplication.class, args);
    }
}
