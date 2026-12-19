package rs.ac.bg.fon.dormswap.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RegistracijaRequest(
        @NotBlank @Size(max = 100) String ime,
        @NotBlank @Size(max = 100) String prezime,
        @NotBlank @Size(max = 50) String brojIndeksa,
        @NotBlank @Email @Size(max = 255) String email,
        @NotBlank @Size(min = 12, max = 72) String lozinka
) {
}
