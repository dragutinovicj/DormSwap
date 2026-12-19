package rs.ac.bg.fon.dormswap.controller;


import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import rs.ac.bg.fon.dormswap.domain.PonudaRazmene;
import rs.ac.bg.fon.dormswap.dto.PonudaRazmeneResponse;
import rs.ac.bg.fon.dormswap.service.PonudaRazmeneService;

import java.security.Principal;
import java.util.List;

@RestController
@Profile("local")
@RequestMapping("/api/v1/ponude")
public class PonudaRazmeneController {

    private final PonudaRazmeneService ponudaService;

    public PonudaRazmeneController(PonudaRazmeneService ponudaService) {
        this.ponudaService = ponudaService;
    }

    @PostMapping("/generisi")
    public List<PonudaRazmeneResponse> generisi(Principal principal){
        if(principal==null)
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);

        return ponudaService.generisiZaStudenta(principal.getName());
    }
}
