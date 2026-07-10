package com.library.lms.service;

import com.library.lms.entity.Book;
import com.library.lms.entity.BookStatus;
import com.library.lms.entity.BorrowRecord;
import com.library.lms.entity.Member;
import com.library.lms.exception.BookNotAvailableException;
import com.library.lms.exception.BorrowLimitExceededException;
import com.library.lms.exception.ResourceNotFoundException;
import com.library.lms.repository.BookRepository;
import com.library.lms.repository.BorrowRecordRepository;
import com.library.lms.repository.MemberRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
public class BorrowService {

    private static final int LOAN_PERIOD_DAYS = 14;

    private final BorrowRecordRepository borrowRecordRepository;
    private final BookRepository bookRepository;
    private final MemberRepository memberRepository;

    @Autowired
    public BorrowService(BorrowRecordRepository borrowRecordRepository,
                          BookRepository bookRepository,
                          MemberRepository memberRepository) {
        this.borrowRecordRepository = borrowRecordRepository;
        this.bookRepository = bookRepository;
        this.memberRepository = memberRepository;
    }

    /**
     * Checks a book out to a member. Guards against:
     *  - book/member not existing
     *  - no copies available
     *  - member already at their borrow limit
     * The book copy count and status update happen in the same transaction
     * as the record insert, so a failure midway rolls everything back.
     */
    @Transactional
    public BorrowRecord borrowBook(Long bookId, Long memberId) {
        Book book = bookRepository.findById(bookId)
                .orElseThrow(() -> new ResourceNotFoundException("Book not found with id: " + bookId));

        Member member = memberRepository.findById(memberId)
                .orElseThrow(() -> new ResourceNotFoundException("Member not found with id: " + memberId));

        if (book.getAvailableCopies() <= 0) {
            throw new BookNotAvailableException("No available copies of \"" + book.getTitle() + "\" right now");
        }

        int activeLoans = borrowRecordRepository.countByMemberIdAndReturnDateIsNull(memberId);
        if (activeLoans >= member.getMaxBooksAllowed()) {
            throw new BorrowLimitExceededException(
                    member.getName() + " has reached the max of " + member.getMaxBooksAllowed() + " borrowed books");
        }

        book.setAvailableCopies(book.getAvailableCopies() - 1);
        if (book.getAvailableCopies() == 0) {
            book.setStatus(BookStatus.BORROWED);
        }
        bookRepository.save(book);

        BorrowRecord record = new BorrowRecord();
        record.setBook(book);
        record.setMember(member);
        record.setBorrowDate(LocalDate.now());
        record.setDueDate(LocalDate.now().plusDays(LOAN_PERIOD_DAYS));

        return borrowRecordRepository.save(record);
    }

    /**
     * Returns a previously borrowed copy: stamps the return date and
     * frees up one copy of the book again.
     */
    @Transactional
    public BorrowRecord returnBook(Long borrowRecordId) {
        BorrowRecord record = borrowRecordRepository.findById(borrowRecordId)
                .orElseThrow(() -> new ResourceNotFoundException("Borrow record not found with id: " + borrowRecordId));

        if (record.getReturnDate() != null) {
            throw new IllegalStateException("This book has already been returned");
        }

        record.setReturnDate(LocalDate.now());
        borrowRecordRepository.save(record);

        Book book = record.getBook();
        book.setAvailableCopies(book.getAvailableCopies() + 1);
        book.setStatus(BookStatus.AVAILABLE);
        bookRepository.save(book);

        return record;
    }

    public List<BorrowRecord> getActiveLoansForMember(Long memberId) {
        return borrowRecordRepository.findByMemberIdAndReturnDateIsNull(memberId);
    }

    public List<BorrowRecord> getAllRecords() {
        return borrowRecordRepository.findAll();
    }
}
