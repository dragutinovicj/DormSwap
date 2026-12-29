package rs.ac.bg.fon.dormswap.service;

import jakarta.servlet.http.HttpSession;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.task.TaskExecutor;
import org.springframework.core.task.TaskRejectedException;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import rs.ac.bg.fon.dormswap.dto.ChatDogadjaj;

import java.io.IOException;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

@Service
public class ChatDogadjajiService {

    private static final Logger log = LoggerFactory.getLogger(ChatDogadjajiService.class);
    private static final long TRAJANJE_VEZE_MS = 600_000;

    private final ConcurrentMap<Long, ConcurrentMap<SseEmitter, Pretplata>> pretplate =
            new ConcurrentHashMap<>();
    private final TaskExecutor executor;

    public ChatDogadjajiService(@Qualifier("chatDogadjajiExecutor") TaskExecutor executor) {
        this.executor = executor;
    }

    public SseEmitter otvori(Long studentId, String korisnickoIme, HttpSession sesija) {
        SseEmitter emitter = new SseEmitter(TRAJANJE_VEZE_MS);
        Pretplata pretplata = new Pretplata(studentId, korisnickoIme, sesija, sesija.getId(), emitter);
        emitter.onCompletion(() -> ukloni(pretplata));
        emitter.onTimeout(() -> zatvori(pretplata));
        emitter.onError(greska -> ukloni(pretplata));
        // The initial event flushes the response before the first message is written.
        posalji(pretplata, SseEmitter.event().name("spreman").data(studentId));
        if (pretplata.vazi()) {
            pretplate.compute(studentId, (id, veze) -> {
                var aktivne = veze == null ? new ConcurrentHashMap<SseEmitter, Pretplata>() : veze;
                aktivne.put(emitter, pretplata);
                return aktivne;
            });
        }
        return emitter;
    }

    @TransactionalEventListener
    public void objaviPosleUpisa(ChatDogadjaj dogadjaj) {
        try {
            executor.execute(() -> {
                for (ChatDogadjaj.Clan clan : dogadjaj.clanovi()) {
                    if (clan.studentId().equals(dogadjaj.poruka().posiljalacId())) continue;
                    var veze = pretplate.get(clan.studentId());
                    if (veze != null) {
                        veze.values().forEach(pretplata -> posalji(pretplata,
                                SseEmitter.event().name("poruka").data(dogadjaj)));
                    }
                }
            });
        } catch (TaskRejectedException greska) {
            log.warn("Dostava poruke {} kasni zbog opterećenja četa.", dogadjaj.poruka().id());
            dogadjaj.clanovi().forEach(clan -> {
                var veze = pretplate.get(clan.studentId());
                if (veze != null) veze.values().forEach(this::zatvori);
            });
        }
    }

    @Scheduled(fixedDelay = 20_000)
    void odrzavajVeze() {
        pretplate.values().forEach(veze -> veze.values().forEach(pretplata ->
                posalji(pretplata, SseEmitter.event().comment("chat"))));
    }

    private void posalji(Pretplata pretplata, SseEmitter.SseEventBuilder dogadjaj) {
        if (!pretplata.vazi()) {
            zatvori(pretplata);
            return;
        }
        try {
            pretplata.emitter().send(dogadjaj);
        } catch (IOException | IllegalStateException greska) {
            ukloni(pretplata);
        }
    }

    private void zatvori(Pretplata pretplata) {
        ukloni(pretplata);
        pretplata.emitter().complete();
    }

    private void ukloni(Pretplata pretplata) {
        pretplate.computeIfPresent(pretplata.studentId(), (id, veze) -> {
            veze.remove(pretplata.emitter());
            return veze.isEmpty() ? null : veze;
        });
    }

    private record Pretplata(Long studentId, String korisnickoIme, HttpSession sesija,
                             String idSesije, SseEmitter emitter) {
        boolean vazi() {
            try {
                Object vrednost = sesija.getAttribute(
                        HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY);
                if (!Objects.equals(idSesije, sesija.getId())
                        || !(vrednost instanceof SecurityContext kontekst)) return false;
                Authentication prijava = kontekst.getAuthentication();
                return prijava != null && prijava.isAuthenticated() && korisnickoIme.equals(prijava.getName());
            } catch (IllegalStateException greska) {
                return false;
            }
        }
    }
}
