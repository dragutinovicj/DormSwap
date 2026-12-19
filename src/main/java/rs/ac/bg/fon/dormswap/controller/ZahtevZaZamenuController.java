package rs.ac.bg.fon.dormswap.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import rs.ac.bg.fon.dormswap.dto.ZahtevZaZamenuRequest;
import rs.ac.bg.fon.dormswap.dto.ZahtevZaZamenuResponse;
import rs.ac.bg.fon.dormswap.service.ZahtevZaZamenuService;

import java.security.Principal;
import java.util.List;

@RestController
@RequestMapping("/api/v1/zahtevi")
public class ZahtevZaZamenuController {

    private final ZahtevZaZamenuService zahtevService;

    public ZahtevZaZamenuController(ZahtevZaZamenuService zahtevService) {
        this.zahtevService = zahtevService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ZahtevZaZamenuResponse kreiraj(
            @Valid @RequestBody ZahtevZaZamenuRequest podaci,
            Principal principal
            ){
        if (principal == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }

        return zahtevService.kreirajZahtev(principal.getName(), podaci);
    }

    @GetMapping("/moji")
    public List<ZahtevZaZamenuResponse> mojiZahtevi(Principal principal){
        if (principal == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }

        return zahtevService.pronadjiMojeZahteve(principal.getName());
    }

    @DeleteMapping("/{zahtevId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void povuci(@PathVariable Long zahtevId, Principal principal){
        if (principal == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }

        zahtevService.povuciZahtev(principal.getName(), zahtevId);
    }
}
