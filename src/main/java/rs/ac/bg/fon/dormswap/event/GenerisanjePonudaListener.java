package rs.ac.bg.fon.dormswap.event;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import rs.ac.bg.fon.dormswap.service.PonudaRazmeneService;

@Component
public class GenerisanjePonudaListener {

    private static final Logger log= LoggerFactory.getLogger(GenerisanjePonudaListener.class);

    private final PonudaRazmeneService ponudaService;

    public GenerisanjePonudaListener(PonudaRazmeneService ponudaService) {
        this.ponudaService = ponudaService;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void nakonKreiranjaZahteva(ZahtevZaZamenuKreiran dogadjaj){
        try {
            ponudaService.generisiPonude(10);
        } catch (RuntimeException e) {
            log.error("Greška pri generisanju ponuda za zahtev {}.",
                    dogadjaj.zahtevId(), e);
        }
    }
}
