package rs.ac.bg.fon.dormswap.mapper;

import org.springframework.stereotype.Component;
import rs.ac.bg.fon.dormswap.domain.Dom;
import rs.ac.bg.fon.dormswap.dto.DomResponse;

@Component
public class DomMapper {

    public DomResponse toResponse(Dom dom){
        return new DomResponse(
                dom.getId(),
                dom.getNaziv(),
                dom.getOznakaBloka(),
                dom.getKategorija()
        );
    }
}
