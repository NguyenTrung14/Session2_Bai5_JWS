package com.example.session2_bai5;

import java.time.Instant;

public record ErrorResponse(
        String message,
        int status,
        String error,
        Instant timestamp
) {
}
