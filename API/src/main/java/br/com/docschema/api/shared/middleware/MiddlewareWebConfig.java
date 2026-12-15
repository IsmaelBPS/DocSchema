package br.com.docschema.api.shared.middleware;

import java.util.Optional;
import org.springframework.beans.factory.BeanFactory;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/** Registra o mecanismo de middlewares para os endpoints da API. */
@Configuration(proxyBeanMethods = false)
public class MiddlewareWebConfig implements WebMvcConfigurer {

    private final BeanFactory beanFactory;

    public MiddlewareWebConfig(BeanFactory beanFactory) {
        this.beanFactory = beanFactory;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        MiddlewareLookup lookup = type -> Optional.ofNullable(beanFactory.getBeanProvider(type).getIfAvailable());
        registry.addInterceptor(new MiddlewareInterceptor(lookup)).addPathPatterns("/api/**");
    }
}
