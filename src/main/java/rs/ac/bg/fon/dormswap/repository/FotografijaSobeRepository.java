package rs.ac.bg.fon.dormswap.repository;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import rs.ac.bg.fon.dormswap.domain.FotografijaSobe;

import java.util.List;
import java.util.Optional;

public interface FotografijaSobeRepository extends JpaRepository<FotografijaSobe, Long> {

    List<FotografijaSobe> findBySoba_IdAndCloudPublicIdIsNotNullOrderByIdAsc(
            Long sobaId
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<FotografijaSobe> findByIdAndSoba_Id(Long fotografijaId, Long sobaId);
}
