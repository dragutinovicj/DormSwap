package rs.ac.bg.fon.dormswap.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record ZahtevZaZamenuRequest(@NotNull @Positive Long zeljeniDomId,
                                    @NotNull @Positive Integer zeljeniBrojKreveta,
                                    @NotNull Boolean spremanDaDoplati) {
}
