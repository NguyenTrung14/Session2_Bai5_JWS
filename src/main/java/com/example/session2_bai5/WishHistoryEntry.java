package com.example.session2_bai5;

import java.time.Instant;

public record WishHistoryEntry(
        long id,
        String wishName,
        String endpoint,
        String outcome,
        String message,
        Object requestData,
        int remainingWishes,
        Instant createdAt
) {
}
