package rs.ac.bg.fon.dormswap.service;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import rs.ac.bg.fon.dormswap.algorithm.GrafRazmene;
import rs.ac.bg.fon.dormswap.domain.*;
import rs.ac.bg.fon.dormswap.dto.FotografijaPrikazResponse;
import rs.ac.bg.fon.dormswap.dto.OdgovorNaPonuduRequest;
import rs.ac.bg.fon.dormswap.dto.PonudaRazmeneResponse;
import rs.ac.bg.fon.dormswap.dto.PonudjenaSobaResponse;
import rs.ac.bg.fon.dormswap.mapper.PonudaRazmeneMapper;
import rs.ac.bg.fon.dormswap.repository.PonudaRazmeneRepository;
import rs.ac.bg.fon.dormswap.repository.StudentRepository;
import rs.ac.bg.fon.dormswap.repository.ZahtevZaZamenuRepository;
import org.springframework.transaction.annotation.Propagation;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class PonudaRazmeneServiceImpl implements PonudaRazmeneService {

    private final ZahtevZaZamenuRepository zahtevRepository;
    private final PonudaRazmeneRepository ponudaRepository;
    private final StudentRepository studentRepository;
    private final PonudaRazmeneMapper ponudaRazmeneMapper;
    private final FotografijaSobeService fotografijaSobeService;


    public PonudaRazmeneServiceImpl(ZahtevZaZamenuRepository zahtevRepository, PonudaRazmeneRepository ponudaRepository, StudentRepository studentRepository, PonudaRazmeneMapper ponudaRazmeneMapper, FotografijaSobeService fotografijaSobeService) {
        this.zahtevRepository = zahtevRepository;
        this.ponudaRepository = ponudaRepository;
        this.studentRepository = studentRepository;
        this.ponudaRazmeneMapper = ponudaRazmeneMapper;
        this.fotografijaSobeService = fotografijaSobeService;
    }

    @Override
    @Transactional(readOnly = true)
    public List<PonudaRazmene> pripremiPonude(int maksimalanBrojUcesnika) {
        var aktivniZahtevi =
                zahtevRepository.findByStatusOrderByIdAsc(StatusZahteva.AKTIVAN);

        return pripremiPonude(aktivniZahtevi, maksimalanBrojUcesnika);
    }

    private List<PonudaRazmene> pripremiPonude(
            List<ZahtevZaZamenu> aktivniZahtevi, int maksimalanBrojUcesnika) {
        var graf = new GrafRazmene(aktivniZahtevi);

        return graf.pronadjiRotacije(maksimalanBrojUcesnika).stream()
                .map(rotacija -> napraviPonudu(rotacija, graf))
                .toList();
    }

    @Override
    @Transactional(
            propagation = Propagation.REQUIRES_NEW,
            isolation = Isolation.READ_COMMITTED
    )
    public List<PonudaRazmene> generisiPonude(int maksimalanBrojUcesnika) {
        var aktivniZahtevi = zahtevRepository.zakljucajPoStatusu(StatusZahteva.AKTIVAN);

        Map<Set<Prelazak>, PonudaRazmene> postojecePonude = new HashMap<>();
        Set<Set<Prelazak>> odbijeneRotacije = new HashSet<>();

        for (PonudaRazmene ponuda: ponudaRepository.findByStatusInOrderByIdAsc(
                List.of(StatusPonude.NA_CEKANJU, StatusPonude.POTVRDJENA, StatusPonude.ODBIJENA)
        )){
            Set<Prelazak> kljuc = kljucRotacije(ponuda);
            if (ponuda.getStatus() == StatusPonude.ODBIJENA) {
                odbijeneRotacije.add(kljuc);
            } else {
                postojecePonude.putIfAbsent(kljuc, ponuda);
            }
        }

        List<PonudaRazmene> rezultat = new ArrayList<>();

        for (PonudaRazmene predlog : pripremiPonude(aktivniZahtevi, maksimalanBrojUcesnika)){
            Set<Prelazak> kljuc = kljucRotacije(predlog);
            if (odbijeneRotacije.contains(kljuc)) {
                continue;
            }
            PonudaRazmene ponuda = postojecePonude.get(kljuc);

            if(ponuda == null){
                ponuda= ponudaRepository.save(predlog);
                postojecePonude.put(kljuc, ponuda);
            }

            rezultat.add(ponuda);
        }

        return rezultat;
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public List<PonudaRazmeneResponse> generisiZaStudenta(String email) {
        Long studentId = studentRepository.findIdByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.FORBIDDEN, "Nalog nije povezan sa studentom."));

        return generisiPonude(10).stream()
                .filter(ponuda -> ponuda.getUcesca().stream()
                        .anyMatch(ucesce -> studentId.equals(
                                ucesce.getZahtev().getStudent().getId()
                        ))).map(ponudaRazmeneMapper:: toResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<PonudaRazmeneResponse> pronadjiZaStudenta(String email) {
        Long studentId = studentRepository.findByEmail(email)
                .map(Student::getId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.FORBIDDEN, "Nalog nije povezan sa studentom"
                ));

        List<PonudaRazmene> ponude = ponudaRepository.findZaStudenta(studentId);
        Set<Set<Prelazak>> prikazaneRotacije = ponude.stream()
                .filter(ponuda -> ponuda.getStatus() == StatusPonude.ODBIJENA)
                .map(this::kljucRotacije)
                .collect(Collectors.toCollection(HashSet::new));

        return ponude.stream()
                .sorted(Comparator.comparingInt((PonudaRazmene ponuda) -> ponuda.getUcesca().size())
                        .thenComparing(PonudaRazmene::getId))
                .filter(ponuda -> !jeOtvorena(ponuda) || prikazaneRotacije.add(kljucRotacije(ponuda)))
                .map(ponudaRazmeneMapper:: toResponse)
                .toList();
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public PonudaRazmeneResponse odgovorNaPonudu(Long ponudaId, String email, OdgovorNaPonuduRequest podaci) {
        Long studentId = studentRepository.findIdByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.FORBIDDEN, "Nalog nije povezan sa studentom."));

        studentRepository.zakljucajUcesnikePonude(ponudaId);

        zahtevRepository.zakljucajZahtevePonude(ponudaId);

        PonudaRazmene ponuda = ponudaRepository.findByIdForUpdate(ponudaId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Ponuda ne postoji."));

        UcesceUPonudi ucesce = ponuda.getUcesca().stream()
                .filter(u -> studentId.equals(u.getZahtev().getStudent().getId()))
                .findFirst()
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Ponuda ne postoji."));

        boolean prihvata = podaci.prihvata();
        Long iznos = podaci.iznosDoplate();

        if ((prihvata && iznos == null) || (!prihvata && iznos != null)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Iznos doplate navedi pri prihvatanju ponude.");
        }

        OdgovorNaPonudu noviOdgovor = prihvata
                ? OdgovorNaPonudu.PRIHVACENO
                : OdgovorNaPonudu.ODBIJENO;

        if (jeOtvorena(ponuda) && rasporedSePromenio(ponuda)) {
            ponuda.otkazi();
            return ponudaRazmeneMapper.toResponse(ponuda);
        }

        if (prihvata && ponuda.getStatus() == StatusPonude.POTVRDJENA
                && ponuda.getUcesca().stream()
                .allMatch(u -> u.getOdgovor() == OdgovorNaPonudu.PRIHVACENO)) {
            realizujPotvrdjenuPonudu(ponuda);
            return ponudaRazmeneMapper.toResponse(ponuda);
        }

        if (ucesce.getOdgovor() == noviOdgovor
                && Objects.equals(ucesce.getPotvrdjenaDoplata(), iznos)) {
            return ponudaRazmeneMapper.toResponse(ponuda);
        }

        if (ponuda.getStatus() != StatusPonude.NA_CEKANJU
                || ucesce.getOdgovor() != OdgovorNaPonudu.CEKA_ODGOVOR) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Na ovu ponudu više ne možeš da odgovoriš.");
        }

        if (prihvata) {
            if (iznos > 0 && !ucesce.getZahtev().isSpremanDaDoplati()) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST, "Zahtev ne predviđa doplatu.");
            }

            ucesce.prihvati(iznos);
            ponuda.potvrdiAkoSuSviPrihvatili();
            if (ponuda.getStatus() == StatusPonude.POTVRDJENA) {
                realizujPotvrdjenuPonudu(ponuda);
            }
        } else {
            ucesce.odbij();
            ponuda.odbij();
        }

        return ponudaRazmeneMapper.toResponse(ponuda);

    }

    @Override
    @Transactional(readOnly = true)
    public PonudjenaSobaResponse ucitajPonudjenuSobu(Long ponudaId, String email) {
        return ucitajPonudjenuSobu(ponudaId, email, true);
    }

    @Override
    @Transactional(readOnly = true)
    public PonudjenaSobaResponse ucitajPonudjenuSobu(Long ponudaId, String email, boolean saFotografijama) {
        Soba soba = pronadjiPonudjenuSobu(ponudaId, email);
        Dom dom = soba.getDom();

        return new PonudjenaSobaResponse(
                soba.getId(),
                dom.getNaziv(),
                dom.getOznakaBloka(),
                soba.getBrojSobe(),
                soba.getBrojKreveta(),
                soba.getOpis(),
                saFotografijama ? fotografijaSobeService.ucitajFotografijeSobe(soba.getId()) : List.of()
        );
    }

    @Override
    @Transactional(readOnly = true)
    public List<FotografijaPrikazResponse> ucitajFotografijePonudjeneSobe(Long ponudaId, String email) {
        return fotografijaSobeService.ucitajFotografijeSobe(pronadjiPonudjenuSobu(ponudaId, email).getId());
    }

    private Soba pronadjiPonudjenuSobu(Long ponudaId, String email) {
        return ponudaRepository.findIdOdredisnuSobuZaUcesnika(
                ponudaId, email, List.of(StatusPonude.NA_CEKANJU, StatusPonude.POTVRDJENA)
        ).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Ponuda nije dostupna."));
    }

    private boolean jeOtvorena(PonudaRazmene ponuda) {
        return ponuda.getStatus() == StatusPonude.NA_CEKANJU || ponuda.getStatus() == StatusPonude.POTVRDJENA;
    }

    private boolean rasporedSePromenio(PonudaRazmene ponuda) {
        for (UcesceUPonudi ucesce : ponuda.getUcesca()) {
            ZahtevZaZamenu zahtev = ucesce.getZahtev();
            Soba trenutnaSoba = zahtev.getStudent().getTrenutnaSoba();

            if (zahtev.getStatus() != StatusZahteva.AKTIVAN
                    || trenutnaSoba == null
                    || !Objects.equals(trenutnaSoba.getId(), ucesce.getPolaznaSoba().getId())) {
                return true;
            }
        }
        return false;
    }

    private void realizujPotvrdjenuPonudu(PonudaRazmene ponuda) {
        List<Long> studentIds = new ArrayList<>();

        for (UcesceUPonudi ucesce : ponuda.getUcesca()) {
            ZahtevZaZamenu zahtev = ucesce.getZahtev();
            Student student = zahtev.getStudent();

            student.evidentirajSobu(ucesce.getOdredisnaSoba());
            zahtev.zatvori();
            studentIds.add(student.getId());
        }

        ponuda.realizuj();

        ponudaRepository.otkaziDrugePonudeUcesnika(
                ponuda.getId(),
                studentIds,
                List.of(StatusPonude.NA_CEKANJU, StatusPonude.POTVRDJENA),
                StatusPonude.OTKAZANA);
    }

    private PonudaRazmene napraviPonudu(List<Long> rotacija, GrafRazmene graf) {
        List<UcesceUPonudi> ucesca= new ArrayList<>();

        for (int i=0; i< rotacija.size(); i++){
            Long studentId = rotacija.get(i);
            Long sledeciStudentId = rotacija.get((i+1) % rotacija.size());
            Long naredniStudentId = rotacija.get((i+2) % rotacija.size());

            var zahtev = graf.zahtevZaPrelazak(studentId, sledeciStudentId);
            var zahtevSledecegStudenta = graf.zahtevZaPrelazak(sledeciStudentId, naredniStudentId);
            var polaznaSoba = zahtev.getStudent().getTrenutnaSoba();
            var odredisnaSoba = zahtevSledecegStudenta.getStudent().getTrenutnaSoba();

            ucesca.add(new UcesceUPonudi(zahtev, polaznaSoba, odredisnaSoba));
        }

        return new PonudaRazmene(ucesca);
    }

    private Set<Prelazak> kljucRotacije(PonudaRazmene ponuda){
        return ponuda.getUcesca().stream()
                .map(ucesce -> new Prelazak(
                        ucesce.getZahtev().getId(),
                        ucesce.getPolaznaSoba().getId(),
                        ucesce.getOdredisnaSoba().getId()))
                .collect(Collectors.toSet());
    }

    private record Prelazak(Long zahtevId, Long polaznaSobaId, Long odredisnaSobaId) {}

    }
