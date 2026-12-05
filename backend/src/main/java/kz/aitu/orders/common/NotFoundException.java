package kz.aitu.orders.common;

import java.io.Serial;

public class NotFoundException extends RuntimeException {
    @Serial
    private static final long serialVersionUID = 1L;

    public NotFoundException(String resource, Object identifier) {
        super(resource + " not found: " + identifier);
    }
}

