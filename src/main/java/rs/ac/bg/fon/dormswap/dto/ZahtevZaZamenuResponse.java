package rs.ac.bg.fon.dormswap.dto;

public record ZahtevZaZamenuResponse(
        Long id,
        Long zeljeniDomId,
        int zeljeniBrojKreveta,
        boolean spremanDaDoplati,
        String status
) {
}
