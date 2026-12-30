package com.frontlinemc.content;

import java.io.IOException;

/**
 * Thrown when an {@code .fpm} container cannot be validated, decrypted or opened.
 */
final class ContentException extends IOException {
    ContentException(String message) {
        super(message);
    }
}
