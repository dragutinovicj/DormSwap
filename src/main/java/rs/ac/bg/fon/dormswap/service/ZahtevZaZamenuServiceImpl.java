package rs.ac.bg.fon.dormswap.service;


import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import rs.ac.bg.fon.dormswap.domain.Dom;
import rs.ac.bg.fon.dormswap.domain.StatusPonude;
import rs.ac.bg.fon.dormswap.domain.Student;
import rs.ac.bg.fon.dormswap.domain.ZahtevZaZamenu;
import rs.ac.bg.fon.dormswap.dto.ZahtevZaZamenuRequest;
import rs.ac.bg.fon.dormswap.dto.ZahtevZaZamenuResponse;
import rs.ac.bg.fon.dormswap.mapper.ZahtevZaZamenuMapper;
import rs.ac.bg.fon.dormswap.repository.DomRepository;
import rs.ac.bg.fon.dormswap.repository.PonudaRazmeneRepository;
import rs.ac.bg.fon.dormswap.repository.StudentRepository;
import rs.ac.bg.fon.dormswap.repository.ZahtevZaZamenuRepository;
import rs.ac.bg.fon.dormswap.service.ZahtevZaZamenuService;
import org.springframework.context.ApplicationEventPublisher;
import rs.ac.bg.fon.dormswap.event.ZahtevZaZamenuKreiran;

import java.util.List;

@Service
public class ZahtevZaZamenuServiceImpl implements ZahtevZaZamenuService {

    private final StudentRepository studentRepository;
    private final DomRepository domRepository;
    private final ZahtevZaZamenuRepository zahtevRepository;
    private final ZahtevZaZamenuMapper zahtevMapper;
    private final PonudaRazmeneRepository ponudaRepository;
    private final ApplicationEventPublisher dogadjaji;

    public ZahtevZaZamenuServiceImpl(StudentRepository studentRepository, DomRepository domRepository, ZahtevZaZamenuRepository zahtevRepository, ZahtevZaZamenuMapper zahtevMapper, PonudaRazmeneRepository ponudaRepository, ApplicationEventPublisher dogadjaji) {
        this.studentRepository = studentRepository;
        this.domRepository = domRepository;
        this.zahtevRepository = zahtevRepository;
        this.zahtevMapper = zahtevMapper;
        this.ponudaRepository = ponudaRepository;
        this.dogadjaji = dogadjaji;
    }

    @Override
    @Transactional
    public ZahtevZaZamenuResponse kreirajZahtev(String email, ZahtevZaZamenuRequest podaci) {
        Student student = studentRepository.findByEmailForUpdate(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.FORBIDDEN, "Nalog nije povezan sa studentom."));

        if (student.getTrenutnaSoba() == null) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Prvo evidentiraj trenutnu sobu.");
        }

        Dom zeljeniDom = domRepository.findById(podaci.zeljeniDomId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Izabrani dom ne postoji."));

        ZahtevZaZamenu zahtev = new ZahtevZaZamenu(
                zeljeniDom,
                student,
                podaci.zeljeniBrojKreveta(),
                podaci.spremanDaDoplati());

        ZahtevZaZamenuResponse odgovor =
                zahtevMapper.toResponse(zahtevRepository.save(zahtev));

        dogadjaji.publishEvent(new ZahtevZaZamenuKreiran(odgovor.id()));

        return odgovor;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ZahtevZaZamenuResponse> pronadjiMojeZahteve(String email) {
        Long studentId = studentRepository.findByEmail(email)
                .map(Student::getId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.FORBIDDEN, "Nalog nije povezan sa studentom."));

        return zahtevRepository.findByStudent_IdOrderByIdDesc(studentId).stream()
                .map(zahtevMapper::toResponse)
                .toList();
    }

    @Override
    @Transactional
    public void povuciZahtev(String email, Long zahtevId) {
        Long studentId = studentRepository.findByEmailForUpdate(email)
                .map(Student::getId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.FORBIDDEN, "Nalog nije povezan sa studentom."));

        ZahtevZaZamenu zahtev = zahtevRepository
                .findByIdAndStudent_Id(zahtevId, studentId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Zahtev nije pronađen."));

        zahtev.zatvori();

        ponudaRepository.otkaziPonudeZaZahtev(
                zahtevId,
                List.of(StatusPonude.NA_CEKANJU, StatusPonude.POTVRDJENA),
                StatusPonude.OTKAZANA);
    }

}
