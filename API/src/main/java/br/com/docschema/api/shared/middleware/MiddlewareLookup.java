package br.com.docschema.api.shared.middleware;

import java.util.Optional;

/** Localiza a instância ativa de um middleware; vazio quando ele está desligado por configuração. */
@FunctionalInterface
public interface MiddlewareLookup {

    Optional<EndpointMiddleware> find(Class<? extends EndpointMiddleware> type);
}
