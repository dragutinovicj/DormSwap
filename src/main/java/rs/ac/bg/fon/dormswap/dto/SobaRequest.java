package rs.ac.bg.fon.dormswap.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record SobaRequest(
        @NotNull @Positive Long domId,
        @NotBlank @Size(max = 255) String brojSobe,
        @NotNull @Positive Integer brojKreveta,
        @Size(max = 1000) String opis
) {
}
