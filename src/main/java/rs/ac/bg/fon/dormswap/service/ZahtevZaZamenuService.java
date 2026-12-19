package rs.ac.bg.fon.dormswap.service;

import rs.ac.bg.fon.dormswap.domain.ZahtevZaZamenu;
import rs.ac.bg.fon.dormswap.dto.ZahtevZaZamenuRequest;
import rs.ac.bg.fon.dormswap.dto.ZahtevZaZamenuResponse;
import rs.ac.bg.fon.dormswap.repository.ZahtevZaZamenuRepository;

import java.util.List;

public interface ZahtevZaZamenuService {

    ZahtevZaZamenuResponse kreirajZahtev(String email, ZahtevZaZamenuRequest podaci);

    List<ZahtevZaZamenuResponse> pronadjiMojeZahteve(String email);

    void povuciZahtev(String email, Long zahtevId);
}
