package rs.ac.bg.fon.dormswap.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import rs.ac.bg.fon.dormswap.dto.FotografijaResponse;
import rs.ac.bg.fon.dormswap.dto.SobaRequest;
import rs.ac.bg.fon.dormswap.dto.SobaResponse;
import rs.ac.bg.fon.dormswap.service.SobaService;
import java.security.Principal;
import java.util.List;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import rs.ac.bg.fon.dormswap.dto.FotografijaPrikazResponse;
import rs.ac.bg.fon.dormswap.service.FotografijaSobeService;

@RestController
@RequestMapping("/api/v1/studenti/me/soba")
public class StudentskaSobaController {

    private final SobaService sobaService;
    private final FotografijaSobeService fotografijaSobeService;

    public StudentskaSobaController(SobaService sobaService, FotografijaSobeService fotografijaSobeService) {
        this.sobaService = sobaService;
        this.fotografijaSobeService = fotografijaSobeService;
    }

    @PostMapping
    public SobaResponse evidentirajSobu(
            @Valid @RequestBody SobaRequest zahtev, Principal principal
    ){
        if (principal == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }

        return sobaService.evidentirajSobu(principal.getName(), zahtev);
    }

    @GetMapping
    public SobaResponse ucitajMojuSobu(Principal principal) {
        return sobaService.ucitajMojuSobu(principal.getName());
    }

    @GetMapping("/fotografije")
    public ResponseEntity<List<FotografijaPrikazResponse>> ucitajFotografije(
            Principal principal
    ) {
        List<FotografijaPrikazResponse> fotografije =
                fotografijaSobeService.ucitajFotografijeMojeSobe(principal.getName());

        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(fotografije);
    }

    @PostMapping(path = "/fotografije", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public FotografijaResponse dodajFotografiju(
            @RequestParam("fajl") MultipartFile fajl,
            Principal principal
    ) {
        Long id = fotografijaSobeService.dodajFotografiju(principal.getName(), fajl);
        return new FotografijaResponse(id);
    }

    @PutMapping
    public SobaResponse izmeniSobu(
            @Valid @RequestBody SobaRequest zahtev,
            Principal principal
    ) {
        return sobaService.izmeniSobu(principal.getName(), zahtev);
    }
}
