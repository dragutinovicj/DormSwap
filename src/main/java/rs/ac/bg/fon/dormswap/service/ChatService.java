package rs.ac.bg.fon.dormswap.service;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import rs.ac.bg.fon.dormswap.domain.Poruka;

public interface ChatService {

    Slice<Poruka> ucitajPoruke(Long chatId, Long studentId, Pageable pageable);

    Poruka posaljiPoruku(Long chatId, Long studentId, String tekst);

    Long otvoriChat(Long ponudaId, Long studentId);
}
