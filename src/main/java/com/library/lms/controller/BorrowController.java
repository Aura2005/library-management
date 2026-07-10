package com.library.lms.controller;

import com.library.lms.dto.BorrowRequest;
import com.library.lms.entity.BorrowRecord;
import com.library.lms.service.BorrowService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/borrow")
public class BorrowController {

    private final BorrowService borrowService;

    @Autowired
    public BorrowController(BorrowService borrowService) {
        this.borrowService = borrowService;
    }

    @PostMapping
    public ResponseEntity<BorrowRecord> borrowBook(@Valid @RequestBody BorrowRequest request) {
        BorrowRecord record = borrowService.borrowBook(request.getBookId(), request.getMemberId());
        return ResponseEntity.status(HttpStatus.CREATED).body(record);
    }

    @PutMapping("/{recordId}/return")
    public ResponseEntity<BorrowRecord> returnBook(@PathVariable Long recordId) {
        return ResponseEntity.ok(borrowService.returnBook(recordId));
    }

    @GetMapping("/member/{memberId}/active")
    public ResponseEntity<List<BorrowRecord>> getActiveLoans(@PathVariable Long memberId) {
        return ResponseEntity.ok(borrowService.getActiveLoansForMember(memberId));
    }

    @GetMapping
    public ResponseEntity<List<BorrowRecord>> getAllRecords() {
        return ResponseEntity.ok(borrowService.getAllRecords());
    }
}
