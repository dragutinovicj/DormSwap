package rs.ac.bg.fon.dormswap.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import rs.ac.bg.fon.dormswap.domain.GrupniChat;

import java.util.Optional;

public interface GrupniChatRepository extends JpaRepository<GrupniChat, Long> {

    Optional<GrupniChat> findByPonuda_Id(Long ponudaId);

    boolean existsByIdAndClanovi_Id(Long chatId, Long studentId);

    @EntityGraph(attributePaths = "clanovi")
    @Query("select c from GrupniChat c where c.id = :chatId")
    Optional<GrupniChat> findZaSlanje(@Param("chatId") Long chatId);
}
