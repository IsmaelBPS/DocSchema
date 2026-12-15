package br.com.docschema.api.shared.middleware;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** Remove, de um endpoint, middlewares aplicados no nível do controller com {@link UseMiddleware}. */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
public @interface SkipMiddleware {

    Class<? extends EndpointMiddleware>[] value();
}
