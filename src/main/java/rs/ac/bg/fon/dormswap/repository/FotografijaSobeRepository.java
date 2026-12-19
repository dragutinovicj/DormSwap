package rs.ac.bg.fon.dormswap.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import rs.ac.bg.fon.dormswap.domain.FotografijaSobe;

import java.util.List;

public interface FotografijaSobeRepository extends JpaRepository<FotografijaSobe, Long> {

    List<FotografijaSobe> findBySoba_IdAndCloudPublicIdIsNotNullOrderByIdAsc(
            Long sobaId
    );
}
