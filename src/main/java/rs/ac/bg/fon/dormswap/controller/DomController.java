package rs.ac.bg.fon.dormswap.controller;


import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import rs.ac.bg.fon.dormswap.domain.Dom;
import rs.ac.bg.fon.dormswap.repository.DomRepository;
import java.util.List;

@RestController
@RequestMapping("/api/v1/domovi")
public class DomController {

    private final DomRepository domRepository;

    public DomController(DomRepository domRepository) {
        this.domRepository = domRepository;
    }

    @GetMapping
    public List<DomResponse> getAll(){
        return domRepository.findAll().stream()
                .map(dom -> new DomResponse(
                        dom.getId(),
                        dom.getNaziv(),
                        dom.getOznakaBloka(),
                        dom.getKategorija())).toList();
    }

    public record  DomResponse(
            Long id,
            String naziv,
            String oznakaBloka,
            Dom.Kategorija kategorija
    ){}
}
