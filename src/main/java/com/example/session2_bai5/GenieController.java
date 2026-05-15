package com.example.session2_bai5;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/genie")
public class GenieController {
    private final GenieService genieService;

    public GenieController(GenieService genieService) {
        this.genieService = genieService;
    }

    @PostMapping("/items")
    public ResponseEntity<WishResponse> createItem(@RequestBody(required = false) CreateItemRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(genieService.createItem(request));
    }

    @PatchMapping("/items/{id}/status")
    public ResponseEntity<WishResponse> updateItemStatus(
            @PathVariable int id,
            @RequestBody(required = false) UpdateItemStatusRequest request
    ) {
        return ResponseEntity.ok(genieService.updateItemStatus(id, request));
    }

    @GetMapping("/advice")
    public ResponseEntity<WishResponse> getCareerAdvice() {
        return ResponseEntity.ok(genieService.getCareerAdvice());
    }

    @GetMapping("/history")
    public ResponseEntity<List<WishHistoryEntry>> getHistory() {
        return ResponseEntity.ok(genieService.getHistory());
    }
}
