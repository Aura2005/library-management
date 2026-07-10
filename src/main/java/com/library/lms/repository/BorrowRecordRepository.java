package com.library.lms.repository;

import com.library.lms.entity.BorrowRecord;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface BorrowRecordRepository extends JpaRepository<BorrowRecord, Long> {

    List<BorrowRecord> findByMemberIdAndReturnDateIsNull(Long memberId);

    List<BorrowRecord> findByBookIdAndReturnDateIsNull(Long bookId);

    int countByMemberIdAndReturnDateIsNull(Long memberId);
}
