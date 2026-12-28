package onon1101.lendingsystem.configuration.integration;

import onon1101.lendingsystem.application.media.CoverAccess;
import onon1101.lendingsystem.integration.image.ItemCoverAdapter;
import onon1101.lendingsystem.item.uploadCover.ManageCoverUseCase;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class MediaIntegrationConfiguration {
    @Bean
    CoverAccess coverAccess(ManageCoverUseCase items) {
        return new ItemCoverAdapter(items);
    }
}
