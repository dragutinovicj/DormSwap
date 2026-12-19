package rs.ac.bg.fon.dormswap.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

public record OdgovorNaPonuduRequest(
        @NotNull Boolean prihvata,
        @PositiveOrZero Long iznosDoplate
) {
}
