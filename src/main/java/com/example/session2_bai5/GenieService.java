package com.example.session2_bai5;

import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

@Service
public class GenieService {
    private static final int MAX_WISHES = 3;
    private static int usedWishes = 0;

    private static final Set<String> ALLOWED_STATUSES = Set.of(
            "NORMAL",
            "BLESSED",
            "ENCHANTED",
            "PROTECTED"
    );

    private final Map<Integer, MagicItem> items = new LinkedHashMap<>();
    private final List<WishHistoryEntry> history = new ArrayList<>();
    private final AtomicInteger itemIds = new AtomicInteger(1);
    private final AtomicLong historyIds = new AtomicLong(1);

    public synchronized WishResponse createItem(CreateItemRequest request) {
        String endpoint = "POST /api/genie/items";
        String wishName = "CREATE_MAGIC_ITEM";

        ensureWishAvailable(wishName, endpoint, request);
        validateCreateItemRequest(wishName, endpoint, request);
        rejectForbiddenWishContent(wishName, endpoint, request, request.name(), request.description());

        MagicItem item = new MagicItem(
                itemIds.getAndIncrement(),
                request.name().trim(),
                normalizeDescription(request.description()),
                "NORMAL"
        );
        items.put(item.id(), item);

        useWish();
        String message = "Thần đèn đã tạo vật phẩm phép thuật";
        addHistory(wishName, endpoint, "GRANTED", message, request, remainingWishes());
        return new WishResponse(message, remainingWishes(), item);
    }

    public synchronized WishResponse updateItemStatus(int id, UpdateItemStatusRequest request) {
        String endpoint = "PATCH /api/genie/items/" + id + "/status";
        String wishName = "UPDATE_MAGIC_ITEM_STATUS";

        ensureWishAvailable(wishName, endpoint, request);
        validateUpdateStatusRequest(wishName, endpoint, request);

        MagicItem currentItem = items.get(id);
        if (currentItem == null) {
            String message = "Không tìm thấy vật phẩm phép thuật có id = " + id;
            rejectNotFound(wishName, endpoint, request, message);
        }

        String newStatus = request.status().trim().toUpperCase(Locale.ROOT);
        MagicItem updatedItem = new MagicItem(
                currentItem.id(),
                currentItem.name(),
                currentItem.description(),
                newStatus
        );
        items.put(id, updatedItem);

        useWish();
        String message = "Thần đèn đã đổi trạng thái vật phẩm thành " + newStatus;
        addHistory(wishName, endpoint, "GRANTED", message, request, remainingWishes());
        return new WishResponse(message, remainingWishes(), updatedItem);
    }

    public synchronized WishResponse getCareerAdvice() {
        String endpoint = "GET /api/genie/advice";
        String wishName = "GET_CAREER_ADVICE";

        ensureWishAvailable(wishName, endpoint, null);

        String[] adviceOptions = {
                "Hãy cập nhật CV, chọn 3 công ty phù hợp và ứng tuyển có chiến lược.",
                "Hãy học thêm một kỹ năng có nhu cầu cao rồi xây dựng một dự án nhỏ để chứng minh năng lực.",
                "Hãy kết nối với người đang làm công việc bạn muốn và xin phản hồi cụ thể về lộ trình nghề nghiệp."
        };
        String advice = adviceOptions[usedWishes % adviceOptions.length];

        useWish();
        String message = "Thần đèn gửi bạn một lời khuyên nghề nghiệp";
        addHistory(wishName, endpoint, "GRANTED", message, null, remainingWishes());
        return new WishResponse(message, remainingWishes(), Map.of("advice", advice));
    }

    public synchronized List<WishHistoryEntry> getHistory() {
        return List.copyOf(history);
    }

    private void ensureWishAvailable(String wishName, String endpoint, Object requestData) {
        if (usedWishes >= MAX_WISHES) {
            String message = "Thần đèn đã hết lượt ước!";
            addHistory(wishName, endpoint, "REJECTED", message, requestData, remainingWishes());
            throw new ForbiddenWishException(message);
        }
    }

    private void validateCreateItemRequest(String wishName, String endpoint, CreateItemRequest request) {
        if (request == null) {
            rejectBadRequest(wishName, endpoint, null, "Body request không được để trống");
        }
        if (isBlank(request.name())) {
            rejectBadRequest(wishName, endpoint, request, "Tên vật phẩm không được để trống");
        }
    }

    private void validateUpdateStatusRequest(String wishName, String endpoint, UpdateItemStatusRequest request) {
        if (request == null) {
            rejectBadRequest(wishName, endpoint, null, "Body request không được để trống");
        }
        if (isBlank(request.status())) {
            rejectBadRequest(wishName, endpoint, request, "Trạng thái vật phẩm không được để trống");
        }

        String status = request.status().trim().toUpperCase(Locale.ROOT);
        if (!ALLOWED_STATUSES.contains(status)) {
            rejectBadRequest(
                    wishName,
                    endpoint,
                    request,
                    "Trạng thái không hợp lệ. Chỉ hỗ trợ: NORMAL, BLESSED, ENCHANTED, PROTECTED"
            );
        }
    }

    private void rejectForbiddenWishContent(
            String wishName,
            String endpoint,
            Object requestData,
            String... values
    ) {
        for (String value : values) {
            if (containsForbiddenContent(value)) {
                String message = "Điều ước này bị từ chối: thần đèn không thể tạo thêm điều ước hoặc làm bạn giàu ngay lập tức.";
                addHistory(wishName, endpoint, "REJECTED", message, requestData, remainingWishes());
                throw new ForbiddenWishException(message);
            }
        }
    }

    private boolean containsForbiddenContent(String value) {
        if (value == null) {
            return false;
        }

        String normalized = value.toLowerCase(Locale.ROOT);
        return normalized.contains("thêm điều ước")
                || normalized.contains("them dieu uoc")
                || normalized.contains("more wishes")
                || normalized.contains("extra wish")
                || normalized.contains("giàu")
                || normalized.contains("giau")
                || normalized.contains("rich");
    }

    private void rejectBadRequest(String wishName, String endpoint, Object requestData, String message) {
        addHistory(wishName, endpoint, "REJECTED", message, requestData, remainingWishes());
        throw new InvalidWishRequestException(message);
    }

    private void rejectNotFound(String wishName, String endpoint, Object requestData, String message) {
        addHistory(wishName, endpoint, "REJECTED", message, requestData, remainingWishes());
        throw new MagicItemNotFoundException(message);
    }

    private void useWish() {
        usedWishes++;
    }

    private int remainingWishes() {
        return Math.max(0, MAX_WISHES - usedWishes);
    }

    private String normalizeDescription(String description) {
        if (isBlank(description)) {
            return "Không có mô tả";
        }
        return description.trim();
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    private void addHistory(
            String wishName,
            String endpoint,
            String outcome,
            String message,
            Object requestData,
            int remainingWishes
    ) {
        history.add(new WishHistoryEntry(
                historyIds.getAndIncrement(),
                wishName,
                endpoint,
                outcome,
                message,
                requestData,
                remainingWishes,
                Instant.now()
        ));
    }
}
