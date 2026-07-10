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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BorrowServiceTest {

    @Mock
    private BorrowRecordRepository borrowRecordRepository;

    @Mock
    private BookRepository bookRepository;

    @Mock
    private MemberRepository memberRepository;

    @InjectMocks
    private BorrowService borrowService;

    private Book book;
    private Member member;

    @BeforeEach
    void setUp() {
        book = new Book();
        book.setId(1L);
        book.setTitle("Clean Code");
        book.setAuthor("Robert C. Martin");
        book.setIsbn("9780132350884");
        book.setTotalCopies(2);
        book.setAvailableCopies(2);
        book.setStatus(BookStatus.AVAILABLE);

        member = new Member();
        member.setId(1L);
        member.setName("Asha Rao");
        member.setEmail("asha@example.com");
        member.setMaxBooksAllowed(3);
    }

    @Test
    void borrowBook_success_decrementsAvailableCopies() {
        when(bookRepository.findById(1L)).thenReturn(Optional.of(book));
        when(memberRepository.findById(1L)).thenReturn(Optional.of(member));
        when(borrowRecordRepository.countByMemberIdAndReturnDateIsNull(1L)).thenReturn(0);
        when(borrowRecordRepository.save(any(BorrowRecord.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        BorrowRecord result = borrowService.borrowBook(1L, 1L);

        assertNotNull(result);
        assertEquals(1, book.getAvailableCopies());
        assertEquals(BookStatus.AVAILABLE, book.getStatus());
        verify(bookRepository).save(book);
    }

    @Test
    void borrowBook_lastCopy_marksBookAsBorrowed() {
        book.setAvailableCopies(1);
        when(bookRepository.findById(1L)).thenReturn(Optional.of(book));
        when(memberRepository.findById(1L)).thenReturn(Optional.of(member));
        when(borrowRecordRepository.countByMemberIdAndReturnDateIsNull(1L)).thenReturn(0);
        when(borrowRecordRepository.save(any(BorrowRecord.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        borrowService.borrowBook(1L, 1L);

        assertEquals(0, book.getAvailableCopies());
        assertEquals(BookStatus.BORROWED, book.getStatus());
    }

    @Test
    void borrowBook_noCopiesAvailable_throwsException() {
        book.setAvailableCopies(0);
        when(bookRepository.findById(1L)).thenReturn(Optional.of(book));
        when(memberRepository.findById(1L)).thenReturn(Optional.of(member));

        assertThrows(BookNotAvailableException.class, () -> borrowService.borrowBook(1L, 1L));
        verify(borrowRecordRepository, never()).save(any());
    }

    @Test
    void borrowBook_memberAtLimit_throwsException() {
        when(bookRepository.findById(1L)).thenReturn(Optional.of(book));
        when(memberRepository.findById(1L)).thenReturn(Optional.of(member));
        when(borrowRecordRepository.countByMemberIdAndReturnDateIsNull(1L)).thenReturn(3);

        assertThrows(BorrowLimitExceededException.class, () -> borrowService.borrowBook(1L, 1L));
        verify(borrowRecordRepository, never()).save(any());
    }

    @Test
    void borrowBook_bookDoesNotExist_throwsResourceNotFound() {
        when(bookRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> borrowService.borrowBook(99L, 1L));
    }

    @Test
    void returnBook_success_incrementsAvailableCopies() {
        book.setAvailableCopies(1);
        book.setStatus(BookStatus.BORROWED);

        BorrowRecord record = new BorrowRecord();
        record.setId(10L);
        record.setBook(book);
        record.setMember(member);

        when(borrowRecordRepository.findById(10L)).thenReturn(Optional.of(record));
        when(borrowRecordRepository.save(any(BorrowRecord.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        BorrowRecord result = borrowService.returnBook(10L);

        assertNotNull(result.getReturnDate());
        assertEquals(2, book.getAvailableCopies());
        assertEquals(BookStatus.AVAILABLE, book.getStatus());
    }

    @Test
    void returnBook_alreadyReturned_throwsIllegalState() {
        BorrowRecord record = new BorrowRecord();
        record.setId(10L);
        record.setBook(book);
        record.setReturnDate(java.time.LocalDate.now().minusDays(1));

        when(borrowRecordRepository.findById(10L)).thenReturn(Optional.of(record));

        assertThrows(IllegalStateException.class, () -> borrowService.returnBook(10L));
    }
}
