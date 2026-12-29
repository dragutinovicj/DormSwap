package rs.ac.bg.fon.dormswap.mapper;

import org.springframework.stereotype.Component;
import rs.ac.bg.fon.dormswap.domain.Poruka;
import rs.ac.bg.fon.dormswap.dto.PorukaResponse;

@Component
public class PorukaMapper {

    public PorukaResponse toResponse(Poruka poruka){
        var posiljalac = poruka.getPosiljalac();
        return new PorukaResponse(
                poruka.getId(),
                posiljalac.getId(),
                poruka.getTekst(),
                poruka.getVremeSlanja(),
                posiljalac.getIme(),
                posiljalac.getPrezime()
        );
    }
}
