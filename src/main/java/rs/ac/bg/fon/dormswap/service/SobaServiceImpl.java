package rs.ac.bg.fon.dormswap.service;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import rs.ac.bg.fon.dormswap.domain.Dom;
import rs.ac.bg.fon.dormswap.domain.Soba;
import rs.ac.bg.fon.dormswap.domain.StatusZahteva;
import rs.ac.bg.fon.dormswap.domain.Student;
import rs.ac.bg.fon.dormswap.dto.SobaRequest;
import rs.ac.bg.fon.dormswap.dto.SobaResponse;
import rs.ac.bg.fon.dormswap.mapper.SobaMapper;
import rs.ac.bg.fon.dormswap.repository.DomRepository;
import rs.ac.bg.fon.dormswap.repository.SobaRepository;
import rs.ac.bg.fon.dormswap.repository.StudentRepository;
import rs.ac.bg.fon.dormswap.repository.ZahtevZaZamenuRepository;
import rs.ac.bg.fon.dormswap.service.SobaService;
import org.springframework.transaction.annotation.Isolation;

import java.util.Objects;

@Service
public class SobaServiceImpl implements SobaService {

    private final StudentRepository studentRepository;
    private final DomRepository domRepository;
    private SobaRepository sobaRepository;
    private final SobaMapper sobaMapper;
    private final ZahtevZaZamenuRepository zahtevRepository;

    public SobaServiceImpl(StudentRepository studentRepository, DomRepository domRepository, SobaMapper sobaMapper, ZahtevZaZamenuRepository zahtevRepository, SobaRepository sobaRepository) {
        this.studentRepository = studentRepository;
        this.domRepository = domRepository;
        this.sobaMapper = sobaMapper;
        this.zahtevRepository = zahtevRepository;
        this.sobaRepository = sobaRepository;
    }

    @Override
    @Transactional
    public SobaResponse evidentirajSobu(String email, SobaRequest zahtev) {
        Student student = studentRepository.findByEmailForUpdate(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.FORBIDDEN, "Nalog nije povezan sa studentom"));

        String brojSobe = zahtev.brojSobe().strip();
        Soba trenutnaSoba = student.getTrenutnaSoba();

        if(trenutnaSoba != null
        && (!trenutnaSoba.getDom().getId().equals(zahtev.domId())
        || !trenutnaSoba.getBrojSobe().equalsIgnoreCase(brojSobe))){
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Student vec ima evidentiranu drugu sobu");
        }

        Dom dom = domRepository.findByIdForUpdate(zahtev.domId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Izabrani dom ne postoji"
                ));

        Soba soba = sobaRepository.findByDom_IdAndBrojSobe(dom.getId(), brojSobe)
                .orElseGet(() -> sobaRepository.save(new Soba(
                        dom, brojSobe, zahtev.brojKreveta(), zahtev.opis()
                )));

        if(soba.getBrojKreveta() != zahtev.brojKreveta()){
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Za ovu sobu je vec evidentiran drugi broj kreveta"
            );
        }

        student.evidentirajSobu(soba);
        return sobaMapper.toResponse(soba);
    }

    @Override
    @Transactional(readOnly = true)
    public SobaResponse ucitajMojuSobu(String email) {
        Student student = studentRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.FORBIDDEN, "Nalog nije povezan sa studentom."
                ));

        Soba soba = student.getTrenutnaSoba();

        if (soba == null) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Student nema evidentiranu sobu."
            );
        }

        return sobaMapper.toResponse(soba);
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public SobaResponse izmeniSobu(String email, SobaRequest zahtev) {
        Student student = studentRepository.findByEmailForUpdate(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.FORBIDDEN, "Nalog nije povezan sa studentom."));

        Soba trenutnaSoba = student.getTrenutnaSoba();
        if (trenutnaSoba == null) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Prvo evidentiraj trenutnu sobu.");
        }

        Dom dom = domRepository.findByIdForUpdate(zahtev.domId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Izabrani dom ne postoji."));

        String brojSobe = zahtev.brojSobe().trim();
        int brojKreveta = zahtev.brojKreveta();
        String opis = zahtev.opis() == null || zahtev.opis().isBlank()
                ? null
                : zahtev.opis().trim();

        Soba ciljnaSoba = sobaRepository
                .findByDom_IdAndBrojSobe(dom.getId(), brojSobe)
                .orElse(null);

        boolean istaSoba = ciljnaSoba != null
                && trenutnaSoba.getId().equals(ciljnaSoba.getId());

        boolean menjaUparivanje = !istaSoba
                || trenutnaSoba.getBrojKreveta() != brojKreveta;

        if (menjaUparivanje && zahtevRepository.existsByStudent_IdAndStatus(
                student.getId(), StatusZahteva.AKTIVAN)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Zatvori aktivan zahtev pre promene sobe ili broja kreveta.");
        }

        if (istaSoba) {
            boolean podaciSuPromenjeni = trenutnaSoba.getBrojKreveta() != brojKreveta
                    || !Objects.equals(trenutnaSoba.getOpis(), opis);

            if (podaciSuPromenjeni) {
                if (studentRepository.existsByTrenutnaSoba_IdAndIdNot(
                        trenutnaSoba.getId(), student.getId())) {
                    throw new ResponseStatusException(
                            HttpStatus.CONFLICT,
                            "Podatke o ovoj sobi koristi još jedan student.");
                }

                trenutnaSoba.ispraviPodatke(brojKreveta, opis);
            }

            return sobaMapper.toResponse(trenutnaSoba);
        }

        if (ciljnaSoba == null) {
            ciljnaSoba = sobaRepository.save(new Soba(dom, brojSobe, brojKreveta, opis));
        } else if (ciljnaSoba.getBrojKreveta() != brojKreveta) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Za izabranu sobu već je evidentiran drugi broj kreveta.");
        }

        student.evidentirajSobu(ciljnaSoba);
        return sobaMapper.toResponse(ciljnaSoba);
    }

}
