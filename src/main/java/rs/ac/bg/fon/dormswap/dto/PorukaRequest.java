package rs.ac.bg.fon.dormswap.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record PorukaRequest(
        @NotBlank(message = "Poruka ne sme biti prazna.")
        @Size(max = 2000, message = "Poruka može imati najviše 2000 znakova.")
        String tekst
) {
}
