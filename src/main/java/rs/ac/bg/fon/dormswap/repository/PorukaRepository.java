package rs.ac.bg.fon.dormswap.repository;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import rs.ac.bg.fon.dormswap.domain.Poruka;

public interface PorukaRepository extends JpaRepository<Poruka, Long> {

    @EntityGraph(attributePaths = "posiljalac")
    Slice<Poruka> findByChat_IdOrderByVremeSlanjaDescIdDesc(
            Long chatId, Pageable pageable);

}
