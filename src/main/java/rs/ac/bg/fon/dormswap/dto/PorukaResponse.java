package rs.ac.bg.fon.dormswap.dto;

import java.time.LocalDateTime;

public record PorukaResponse(
        Long id,
        Long posiljalacId,
        String tekst,
        LocalDateTime vremeSlanja,
        String posiljalacIme,
        String posiljalacPrezime
) {
}
