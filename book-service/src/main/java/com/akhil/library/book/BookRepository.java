package com.akhil.library.book;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BookRepository extends JpaRepository<Book, Long> {

    boolean existsByIsbn(String isbn);

    /**
     * Takes one copy in a single UPDATE statement. The condition in the WHERE clause makes the
     * check and the change atomic in the database, so two loans for the last copy cannot both succeed.
     *
     * @return 1 if a copy was taken, 0 if the book does not exist or has no free copy
     */
    @Modifying(clearAutomatically = true)
    @Query("update Book b set b.availableCopies = b.availableCopies - 1 where b.id = :id and b.availableCopies > 0")
    int takeCopy(@Param("id") Long id);

    /**
     * @return 1 if a copy was put back, 0 if the book does not exist or all copies are already in
     */
    @Modifying(clearAutomatically = true)
    @Query("update Book b set b.availableCopies = b.availableCopies + 1 where b.id = :id and b.availableCopies < b.totalCopies")
    int putBackCopy(@Param("id") Long id);
}
