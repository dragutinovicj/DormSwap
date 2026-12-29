package rs.ac.bg.fon.dormswap.controller;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import rs.ac.bg.fon.dormswap.service.FotografijaSobeService;

import java.security.Principal;

@RestController
@RequestMapping("/api/v1/studenti/me/soba/fotografije")
public class FotografijeSobeController {

    private final FotografijaSobeService fotografijaSobeService;

    public FotografijeSobeController(FotografijaSobeService fotografijaSobeService) {
        this.fotografijaSobeService = fotografijaSobeService;
    }

    @DeleteMapping("/{fotografijaId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void obrisiFotografiju(@PathVariable("fotografijaId") Long fotografijaId, Principal principal) {
        if (principal == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }
        fotografijaSobeService.obrisiFotografiju(principal.getName(), fotografijaId);
    }
}
