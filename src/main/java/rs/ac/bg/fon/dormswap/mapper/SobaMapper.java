package rs.ac.bg.fon.dormswap.mapper;

import org.springframework.stereotype.Component;
import rs.ac.bg.fon.dormswap.domain.Soba;
import rs.ac.bg.fon.dormswap.dto.SobaResponse;

@Component
public class SobaMapper {

    public SobaResponse toResponse(Soba soba) {
        return new SobaResponse(
                soba.getId(),
                soba.getDom().getId(),
                soba.getBrojSobe(),
                soba.getBrojKreveta(),
                soba.getOpis());
    }
}
