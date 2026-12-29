package rs.ac.bg.fon.dormswap.dto;

import java.util.List;

public record ChatDogadjaj(
        Long chatId,
        Long ponudaId,
        List<Clan> clanovi,
        PorukaResponse poruka
) {
    public record Clan(Long studentId, String ime, String prezime) {}
}
