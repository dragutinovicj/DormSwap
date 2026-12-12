package rs.ac.bg.fon.dormswap.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import rs.ac.bg.fon.dormswap.domain.GrupniChat;

import java.util.Optional;

public interface GrupniChatRepository extends JpaRepository<GrupniChat, Long> {

    Optional<GrupniChat> findByPonuda_Id(Long ponudaId);

    boolean existsByIdAndClanovi_Id(Long chatId, Long studentId);
}
