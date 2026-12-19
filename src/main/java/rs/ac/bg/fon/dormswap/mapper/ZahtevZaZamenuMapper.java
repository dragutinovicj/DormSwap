package rs.ac.bg.fon.dormswap.mapper;

import org.springframework.stereotype.Component;
import rs.ac.bg.fon.dormswap.domain.ZahtevZaZamenu;
import rs.ac.bg.fon.dormswap.dto.ZahtevZaZamenuResponse;

@Component
public class ZahtevZaZamenuMapper {

    public ZahtevZaZamenuResponse toResponse(ZahtevZaZamenu zahtev) {
        return new ZahtevZaZamenuResponse(
                zahtev.getId(),
                zahtev.getZeljeniDom().getId(),
                zahtev.getZeljeniBrojKreveta(),
                zahtev.isSpremanDaDoplati(),
                zahtev.getStatus().name());
    }
}
