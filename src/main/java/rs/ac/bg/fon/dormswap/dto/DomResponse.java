package rs.ac.bg.fon.dormswap.dto;

import rs.ac.bg.fon.dormswap.domain.Dom;

public record DomResponse(
        Long id,
        String naziv,
        String oznakaBloka,
        Dom.Kategorija kategorija
) {
}
