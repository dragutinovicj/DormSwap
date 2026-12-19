package rs.ac.bg.fon.dormswap.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import rs.ac.bg.fon.dormswap.domain.Soba;

import java.util.Optional;

public interface SobaRepository extends JpaRepository<Soba, Long> {

    Optional<Soba> findByDom_IdAndBrojSobe(Long domId, String brojSobe);
}
