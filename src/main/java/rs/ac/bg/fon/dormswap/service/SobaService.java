package rs.ac.bg.fon.dormswap.service;

import rs.ac.bg.fon.dormswap.dto.SobaRequest;
import rs.ac.bg.fon.dormswap.dto.SobaResponse;

public interface SobaService {

    SobaResponse evidentirajSobu(String email, SobaRequest zahtev);

    SobaResponse ucitajMojuSobu(String email);

    SobaResponse izmeniSobu(String email, SobaRequest zahtev);
}
