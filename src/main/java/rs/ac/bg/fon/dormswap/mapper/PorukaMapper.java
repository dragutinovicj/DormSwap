package rs.ac.bg.fon.dormswap.mapper;

import org.springframework.stereotype.Component;
import rs.ac.bg.fon.dormswap.domain.Poruka;
import rs.ac.bg.fon.dormswap.dto.PorukaResponse;

@Component
public class PorukaMapper {

    public PorukaResponse toResponse(Poruka poruka){
        return new PorukaResponse(
                poruka.getId(),
                poruka.getPosiljalac().getId(),
                poruka.getTekst(),
                poruka.getVremeSlanja()
        );
    }
}
