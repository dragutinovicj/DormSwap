package rs.ac.bg.fon.dormswap.repository;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import rs.ac.bg.fon.dormswap.domain.Dom;

import java.util.Optional;

public interface DomRepository extends JpaRepository<Dom, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select d from Dom d where d.id = :domId")
    Optional<Dom> findByIdForUpdate(@Param("domId") Long domId);
}
