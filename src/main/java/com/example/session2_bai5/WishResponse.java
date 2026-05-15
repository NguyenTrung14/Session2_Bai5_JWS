package com.example.session2_bai5;

public record WishResponse(
        String message,
        int remainingWishes,
        Object data
) {
}
