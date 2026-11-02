package br.ueg.sgo.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.util.List;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    private final SessaoArgumentResolver sessaoArgumentResolver;

    public WebConfig(SessaoArgumentResolver sessaoArgumentResolver) {
        this.sessaoArgumentResolver = sessaoArgumentResolver;
    }

    @Override
    public void addArgumentResolvers(List<HandlerMethodArgumentResolver> resolvedores) {
        resolvedores.add(sessaoArgumentResolver);
    }
}
