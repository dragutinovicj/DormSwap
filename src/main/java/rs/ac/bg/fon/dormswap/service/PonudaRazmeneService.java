package rs.ac.bg.fon.dormswap.service;

import rs.ac.bg.fon.dormswap.domain.PonudaRazmene;
import rs.ac.bg.fon.dormswap.dto.OdgovorNaPonuduRequest;
import rs.ac.bg.fon.dormswap.dto.PonudaRazmeneResponse;
import rs.ac.bg.fon.dormswap.dto.PonudjenaSobaResponse;

import java.util.List;

public interface PonudaRazmeneService {

    List<PonudaRazmene> pripremiPonude(int maksimalanBrojUcesnika);

    List<PonudaRazmene> generisiPonude(int maksimalanBrojUcesnika);

    List<PonudaRazmeneResponse> generisiZaStudenta(String email);

    List<PonudaRazmeneResponse> pronadjiZaStudenta(String email);

    PonudaRazmeneResponse odgovorNaPonudu(Long ponudaId, String email, OdgovorNaPonuduRequest podaci);

    PonudjenaSobaResponse ucitajPonudjenuSobu(Long ponudaId, String email);
}
