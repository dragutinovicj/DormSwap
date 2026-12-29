package rs.ac.bg.fon.dormswap.controller;


import jakarta.validation.Valid;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import rs.ac.bg.fon.dormswap.dto.FotografijaPrikazResponse;
import rs.ac.bg.fon.dormswap.dto.OdgovorNaPonuduRequest;
import rs.ac.bg.fon.dormswap.dto.PonudaRazmeneResponse;
import rs.ac.bg.fon.dormswap.dto.PonudjenaSobaResponse;
import rs.ac.bg.fon.dormswap.service.PonudaRazmeneService;


import java.security.Principal;
import java.util.List;

@RestController
@RequestMapping("/api/v1/ponude")
public class MojePonudeController {
    private final PonudaRazmeneService ponudaService;

    public MojePonudeController(PonudaRazmeneService ponudaService) {
        this.ponudaService = ponudaService;

    }

    @GetMapping("/moje")
    public List<PonudaRazmeneResponse> mojePonude(Principal principal){
        if(principal==null)
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);

        return ponudaService.pronadjiZaStudenta(principal.getName());

    }

    @GetMapping("/{ponudaId}/soba")
    public ResponseEntity<PonudjenaSobaResponse> ucitajPonudjenuSobu(
            @PathVariable("ponudaId") Long ponudaId,
            @RequestParam(defaultValue = "true") boolean saFotografijama,
            Principal principal
    ) {
        PonudjenaSobaResponse soba = ponudaService.ucitajPonudjenuSobu(
                ponudaId, principal.getName(), saFotografijama
        );

        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(soba);
    }

    @GetMapping("/{ponudaId}/fotografije")
    public ResponseEntity<List<FotografijaPrikazResponse>> ucitajFotografijeIzPonude(
            @PathVariable("ponudaId") Long ponudaId,
            Principal principal
    ) {
        List<FotografijaPrikazResponse> fotografije = ponudaService.ucitajFotografijePonudjeneSobe(
                ponudaId, principal.getName()
        );

        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(fotografije);
    }

    @PostMapping("/{ponudaId}/odgovor")
    public PonudaRazmeneResponse odgovori(
            @PathVariable Long ponudaId,
            @Valid @RequestBody OdgovorNaPonuduRequest podaci,
            Principal principal
            ){
        if (principal == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }

        return ponudaService.odgovorNaPonudu(
                ponudaId, principal.getName(), podaci);
    }
}
