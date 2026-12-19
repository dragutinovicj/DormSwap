package rs.ac.bg.fon.dormswap.dto;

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
            Long odredisnaSobaId
    ) {
    }
}