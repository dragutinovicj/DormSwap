package rs.ac.bg.fon.dormswap.dto;

import java.util.List;

public record PonudjenaSobaResponse(
        Long id,
        String nazivDoma,
        String oznakaBloka,
        String brojSobe,
        int brojKreveta,
        String opis,
        List<FotografijaPrikazResponse> fotografije
) {
}
