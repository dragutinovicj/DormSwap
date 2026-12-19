package rs.ac.bg.fon.dormswap.mapper;

import org.springframework.stereotype.Component;
import rs.ac.bg.fon.dormswap.domain.PonudaRazmene;
import rs.ac.bg.fon.dormswap.dto.PonudaRazmeneResponse;
import rs.ac.bg.fon.dormswap.dto.PonudaRazmeneResponse.PrelazakResponse;

@Component
public class PonudaRazmeneMapper {


    public PonudaRazmeneResponse toResponse(PonudaRazmene ponuda) {
        var prelasci = ponuda.getUcesca().stream()
                .map(ucesce -> new PrelazakResponse(
                        ucesce.getZahtev().getStudent().getId(),
                        ucesce.getPolaznaSoba().getId(),
                        ucesce.getOdredisnaSoba().getId()))
                .toList();

        return new PonudaRazmeneResponse(
                ponuda.getId(), ponuda.getStatus(), prelasci);
    }

}
