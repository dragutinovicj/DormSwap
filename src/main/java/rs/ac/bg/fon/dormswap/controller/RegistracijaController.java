package rs.ac.bg.fon.dormswap.controller;


import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import rs.ac.bg.fon.dormswap.dto.RegistracijaRequest;
import rs.ac.bg.fon.dormswap.dto.RegistracijaResponse;
import rs.ac.bg.fon.dormswap.service.RegistracijaService;

@RestController
@RequestMapping("/api/v1/auth")
public class RegistracijaController {

    private final RegistracijaService registracijaService;

    public RegistracijaController(RegistracijaService registracijaService) {
        this.registracijaService = registracijaService;
    }

    @PostMapping("/registracija")
    @ResponseStatus(HttpStatus.CREATED)
    public RegistracijaResponse registruj(
            @Valid @RequestBody RegistracijaRequest podaci
            ){
        return registracijaService.registruj(podaci);
    }
}
