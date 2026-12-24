package bg.elsys.clinic.repository;

import bg.elsys.clinic.domain.Invoice;
import bg.elsys.clinic.domain.Visit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface InvoiceRepository extends JpaRepository<Invoice, Long> {

    List<Invoice> findByVisitOrderByIssuedAtAsc(Visit visit);

    boolean existsByStornoOf(Invoice original);

    /** Invoices issued in a period, excluding cancelling ones, for the daily turnover. */
    @Query("""
            select i from Invoice i
            where i.issuedAt >= :from and i.issuedAt < :to and i.stornoOf is null
            """)
    List<Invoice> findOriginalsIssuedBetween(@Param("from") LocalDateTime from,
                                             @Param("to") LocalDateTime to);

    @Query("select i from Invoice i where i.issuedAt >= :from and i.issuedAt < :to")
    List<Invoice> findIssuedBetween(@Param("from") LocalDateTime from, @Param("to") LocalDateTime to);
}
