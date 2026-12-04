package dev.vitinh0z.backend.shared;

import org.springframework.http.HttpStatus;

// Erro de regra: carrega um código estável, nunca a frase. A frase fica no site.
public class ApiException extends RuntimeException {

    private final HttpStatus status;

    public ApiException(HttpStatus status, String code) {
        super(code);
        this.status = status;
    }

    public static ApiException notFound(String code) {
        return new ApiException(HttpStatus.NOT_FOUND, code);
    }

    public HttpStatus status() {
        return status;
    }

    public String code() {
        return getMessage();
    }
}
