package com.gym.service;

import java.util.Arrays;
import java.util.Optional;

// El tipo se decide por el contenido del archivo: el nombre y el tipo que envía el cliente no son confiables
public enum TipoComprobante {

    JPG("image/jpeg", "jpg"),
    PNG("image/png", "png"),
    WEBP("image/webp", "webp"),
    PDF("application/pdf", "pdf");

    private final String contentType;
    private final String extension;

    TipoComprobante(String contentType, String extension) {
        this.contentType = contentType;
        this.extension = extension;
    }

    public String contentType() {
        return contentType;
    }

    public String extension() {
        return extension;
    }

    public static Optional<TipoComprobante> detectar(byte[] datos) {
        if (tiene(datos, 0, 0xFF, 0xD8, 0xFF)) {
            return Optional.of(JPG);
        }
        if (tiene(datos, 0, 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n')) {
            return Optional.of(PNG);
        }
        if (tiene(datos, 0, 'R', 'I', 'F', 'F') && tiene(datos, 8, 'W', 'E', 'B', 'P')) {
            return Optional.of(WEBP);
        }
        if (tiene(datos, 0, '%', 'P', 'D', 'F', '-')) {
            return Optional.of(PDF);
        }
        return Optional.empty();
    }

    public static Optional<TipoComprobante> porContentType(String contentType) {
        return Arrays.stream(values()).filter(t -> t.contentType.equals(contentType)).findFirst();
    }

    private static boolean tiene(byte[] datos, int desde, int... firma) {
        if (datos.length < desde + firma.length) {
            return false;
        }
        for (int i = 0; i < firma.length; i++) {
            if ((datos[desde + i] & 0xFF) != firma[i]) {
                return false;
            }
        }
        return true;
    }
}
