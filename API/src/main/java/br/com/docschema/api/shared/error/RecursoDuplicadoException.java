package br.com.docschema.api.shared.error;

/** Violação de unicidade de negócio: vira HTTP 409. A mensagem vai para o cliente: não coloque dados sensíveis. */
public class RecursoDuplicadoException extends RuntimeException {

    public RecursoDuplicadoException(String mensagem) {
        super(mensagem);
    }
}
