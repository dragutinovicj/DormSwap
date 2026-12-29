package rs.ac.bg.fon.dormswap.mapper;

import org.springframework.stereotype.Component;
import rs.ac.bg.fon.dormswap.domain.PonudaRazmene;
import rs.ac.bg.fon.dormswap.domain.Soba;
import rs.ac.bg.fon.dormswap.dto.PonudaRazmeneResponse;
import rs.ac.bg.fon.dormswap.dto.PonudaRazmeneResponse.PrelazakResponse;
import rs.ac.bg.fon.dormswap.dto.PonudaRazmeneResponse.SobaUPrelasku;

@Component
public class PonudaRazmeneMapper {


    public PonudaRazmeneResponse toResponse(PonudaRazmene ponuda) {
        var prelasci = ponuda.getUcesca().stream()
                .map(ucesce -> {
                    var student = ucesce.getZahtev().getStudent();
                    var polazna = ucesce.getPolaznaSoba();
                    var odredisna = ucesce.getOdredisnaSoba();
                    return new PrelazakResponse(
                            student.getId(),
                            polazna.getId(),
                            odredisna.getId(),
                            ucesce.getOdgovor(),
                            student.getIme(),
                            student.getPrezime(),
                            toSobaUPrelasku(polazna),
                            toSobaUPrelasku(odredisna),
                            ucesce.getPotvrdjenaDoplata());
                })
                .toList();

        return new PonudaRazmeneResponse(
                ponuda.getId(), ponuda.getStatus(), prelasci);
    }

    private SobaUPrelasku toSobaUPrelasku(Soba soba) {
        var dom = soba.getDom();
        return new SobaUPrelasku(dom.getNaziv(), dom.getOznakaBloka(), soba.getBrojSobe(), soba.getBrojKreveta());
    }

}
