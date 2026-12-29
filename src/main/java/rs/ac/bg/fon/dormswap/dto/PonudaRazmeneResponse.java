package rs.ac.bg.fon.dormswap.dto;

import rs.ac.bg.fon.dormswap.domain.OdgovorNaPonudu;
import rs.ac.bg.fon.dormswap.domain.StatusPonude;

import java.util.List;

public record PonudaRazmeneResponse(
        Long id,
        StatusPonude status,
        List<PrelazakResponse> prelasci
) {
    public record PrelazakResponse(
            Long studentId,
            Long polaznaSobaId,
            Long odredisnaSobaId,
            OdgovorNaPonudu odgovor,
            String ime,
            String prezime,
            SobaUPrelasku polaznaSoba,
            SobaUPrelasku odredisnaSoba,
            Long potvrdjenaDoplata
    ) {
    }

    public record SobaUPrelasku(
            String nazivDoma,
            String oznakaBloka,
            String brojSobe,
            int brojKreveta
    ) {
    }
}
