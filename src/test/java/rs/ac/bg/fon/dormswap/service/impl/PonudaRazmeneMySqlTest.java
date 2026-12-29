package rs.ac.bg.fon.dormswap.service.impl;

import com.cloudinary.Cloudinary;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.support.TransactionTemplate;
import rs.ac.bg.fon.dormswap.domain.Dom;
import rs.ac.bg.fon.dormswap.domain.PonudaRazmene;
import rs.ac.bg.fon.dormswap.domain.Soba;
import rs.ac.bg.fon.dormswap.domain.StatusPonude;
import rs.ac.bg.fon.dormswap.domain.StatusZahteva;
import rs.ac.bg.fon.dormswap.domain.Student;
import rs.ac.bg.fon.dormswap.domain.UcesceUPonudi;
import rs.ac.bg.fon.dormswap.domain.ZahtevZaZamenu;
import rs.ac.bg.fon.dormswap.dto.OdgovorNaPonuduRequest;
import rs.ac.bg.fon.dormswap.service.PonudaRazmeneService;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import rs.ac.bg.fon.dormswap.domain.OdgovorNaPonudu;
import rs.ac.bg.fon.dormswap.domain.FotografijaSobe;
import rs.ac.bg.fon.dormswap.dto.FotografijaPrikazResponse;
import rs.ac.bg.fon.dormswap.dto.PonudjenaSobaResponse;

import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:mysql://localhost:3306/dormswap_test",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
public class PonudaRazmeneMySqlTest {

    private static final String JANIN_EMAIL = "jana.test@example.com";
    private static final String ANIN_EMAIL = "ana.test@example.com";

    @PersistenceContext
    private EntityManager entityManager;

    @Autowired
    private TransactionTemplate transakcije;

    @Autowired
    private PonudaRazmeneService ponudaService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @MockitoBean
    private Cloudinary cloudinary;

    @Test
    void upisujeZamenuSobaIOtkazujeKonkurentskuPonudu() throws Exception {
        Scenario scenario = transakcije.execute(status -> pripremiPodatke());
        assertThat(scenario).isNotNull();

        proveriPristupPonudjenojSobi(scenario);

        assertThatThrownBy(() -> ponudaService.odgovorNaPonudu(
                scenario.ponudaId(),
                JANIN_EMAIL,
                new OdgovorNaPonuduRequest(true, 500L)
        )).isInstanceOfSatisfying(ResponseStatusException.class, greska -> {
            assertThat(greska.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
            assertThat(greska.getReason()).contains("doplatu");
        });

        transakcije.executeWithoutResult(status -> {
            PonudaRazmene ponuda = entityManager.find(PonudaRazmene.class, scenario.ponudaId());

            assertThat(ponuda.getUcesca())
                    .filteredOn(ucesce -> scenario.janaId().equals(
                            ucesce.getZahtev().getStudent().getId()
                    ))
                    .singleElement()
                    .satisfies(ucesce ->
                            assertThat(ucesce.getOdgovor()).isEqualTo(OdgovorNaPonudu.CEKA_ODGOVOR)
                    );
        });

        OdgovorNaPonuduRequest prihvatanje = new OdgovorNaPonuduRequest(true, 0L);

        ponudaService.odgovorNaPonudu(scenario.ponudaId(), JANIN_EMAIL, prihvatanje);

        transakcije.executeWithoutResult(status -> {
            assertThat(trenutnaSoba(scenario.janaId()))
                    .isEqualTo(scenario.janinaSobaId());
            assertThat(trenutnaSoba(scenario.anaId()))
                    .isEqualTo(scenario.aninaSobaId());
            assertThat(statusPonude(scenario.ponudaId()))
                    .isEqualTo(StatusPonude.NA_CEKANJU);
            assertThat(statusPonude(scenario.konkurentskaPonudaId()))
                    .isEqualTo(StatusPonude.NA_CEKANJU);
        });

        var prihvacenaPonuda = ponudaService.odgovorNaPonudu(
                scenario.ponudaId(),
                ANIN_EMAIL,
                new OdgovorNaPonuduRequest(true, 1_200L)
        );

        assertThat(prihvacenaPonuda.prelasci())
                .filteredOn(prelazak -> scenario.anaId().equals(prelazak.studentId()))
                .singleElement()
                .satisfies(prelazak -> {
                    assertThat(prelazak.potvrdjenaDoplata()).isEqualTo(1_200L);
                    assertThat(prelazak.polaznaSoba().brojSobe()).isEqualTo("102");
                    assertThat(prelazak.odredisnaSoba().brojSobe()).isEqualTo("101");
                });

        transakcije.executeWithoutResult(status -> {
            assertThat(trenutnaSoba(scenario.janaId()))
                    .isEqualTo(scenario.aninaSobaId());
            assertThat(trenutnaSoba(scenario.anaId()))
                    .isEqualTo(scenario.janinaSobaId());
            assertThat(statusPonude(scenario.ponudaId()))
                    .isEqualTo(StatusPonude.REALIZOVANA);
            assertThat(statusPonude(scenario.konkurentskaPonudaId()))
                    .isEqualTo(StatusPonude.OTKAZANA);
            assertThat(entityManager.find(ZahtevZaZamenu.class, scenario.janinZahtevId())
                    .getStatus()).isEqualTo(StatusZahteva.ZATVOREN);
            assertThat(entityManager.find(ZahtevZaZamenu.class, scenario.aninZahtevId())
                    .getStatus()).isEqualTo(StatusZahteva.ZATVOREN);

            PonudaRazmene ponuda = entityManager.find(PonudaRazmene.class, scenario.ponudaId());

            assertThat(ponuda.getUcesca())
                    .filteredOn(ucesce -> scenario.anaId().equals(
                            ucesce.getZahtev().getStudent().getId()
                    ))
                    .singleElement()
                    .satisfies(ucesce ->
                            assertThat(ucesce.getPotvrdjenaDoplata()).isEqualTo(1_200L)
                    );
        });
    }

    private void proveriPristupPonudjenojSobi(Scenario scenario) throws Exception {
        String cloudPublicId = "dormswap/test-anina-soba";
        String privremeniUrl = "https://example.com/test-anina-soba.jpg";

        transakcije.executeWithoutResult(status -> {
            Soba aninaSoba = entityManager.find(Soba.class, scenario.aninaSobaId());
            sacuvaj(new FotografijaSobe(aninaSoba, "image/jpeg", cloudPublicId));
        });

        assertThatThrownBy(() -> ponudaService.ucitajPonudjenuSobu(
                scenario.ponudaId(), "petar.test@example.com"
        )).isInstanceOfSatisfying(ResponseStatusException.class, greska ->
                assertThat(greska.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND)
        );
        assertThatThrownBy(() -> ponudaService.ucitajFotografijePonudjeneSobe(
                scenario.ponudaId(), "petar.test@example.com"
        )).isInstanceOfSatisfying(ResponseStatusException.class, greska ->
                assertThat(greska.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND)
        );

        PonudjenaSobaResponse podaciOSobi =
                ponudaService.ucitajPonudjenuSobu(scenario.ponudaId(), JANIN_EMAIL, false);
        assertThat(podaciOSobi.id()).isEqualTo(scenario.aninaSobaId());
        assertThat(podaciOSobi.fotografije()).isEmpty();
        verifyNoInteractions(cloudinary);

        when(cloudinary.privateDownload(eq(cloudPublicId), eq("jpg"), anyMap()))
                .thenReturn(privremeniUrl);

        PonudjenaSobaResponse ponudjenaSoba =
                ponudaService.ucitajPonudjenuSobu(scenario.ponudaId(), JANIN_EMAIL);

        assertThat(ponudjenaSoba.id()).isEqualTo(scenario.aninaSobaId());
        assertThat(ponudjenaSoba.fotografije())
                .extracting(FotografijaPrikazResponse::url)
                .containsExactly(privremeniUrl);
        assertThat(ponudaService.ucitajFotografijePonudjeneSobe(scenario.ponudaId(), JANIN_EMAIL))
                .extracting(FotografijaPrikazResponse::url)
                .containsExactly(privremeniUrl);
    }

    private Scenario pripremiPodatke() {
        Dom prviDom = sacuvaj(new Dom("Test dom A", "A", Dom.Kategorija.I));
        Dom drugiDom = sacuvaj(new Dom("Test dom B", "B", Dom.Kategorija.I));
        Dom treciDom = sacuvaj(new Dom("Test dom C", "C", Dom.Kategorija.I));

        Soba janinaSoba = sacuvaj(new Soba(prviDom, "101", 2, "Janina soba"));
        Soba aninaSoba = sacuvaj(new Soba(drugiDom, "102", 2, "Anina soba"));
        Soba petrovaSoba = sacuvaj(new Soba(treciDom, "103", 2, "Petrova soba"));

        Student jana = napraviStudenta("Jana", "101/2026", JANIN_EMAIL, janinaSoba);
        Student ana = napraviStudenta("Ana", "102/2026", ANIN_EMAIL, aninaSoba);
        Student petar = napraviStudenta(
                "Petar", "103/2026", "petar.test@example.com", petrovaSoba
        );

        ZahtevZaZamenu janaZaAnu = sacuvaj(new ZahtevZaZamenu(drugiDom, jana, 2, false));
        ZahtevZaZamenu anaZaJanu = sacuvaj(new ZahtevZaZamenu(prviDom, ana, 2, true));
        ZahtevZaZamenu janaZaPetra = sacuvaj(new ZahtevZaZamenu(treciDom, jana, 2, false));
        ZahtevZaZamenu petarZaJanu = sacuvaj(new ZahtevZaZamenu(prviDom, petar, 2, false));

        PonudaRazmene ponuda = sacuvaj(new PonudaRazmene(List.of(
                new UcesceUPonudi(janaZaAnu, janinaSoba, aninaSoba),
                new UcesceUPonudi(anaZaJanu, aninaSoba, janinaSoba)
        )));
        PonudaRazmene konkurentska = sacuvaj(new PonudaRazmene(List.of(
                new UcesceUPonudi(janaZaPetra, janinaSoba, petrovaSoba),
                new UcesceUPonudi(petarZaJanu, petrovaSoba, janinaSoba)
        )));

        entityManager.flush();

        return new Scenario(
                jana.getId(), ana.getId(), janinaSoba.getId(), aninaSoba.getId(),
                janaZaAnu.getId(), anaZaJanu.getId(), ponuda.getId(), konkurentska.getId()
        );
    }

    private Student napraviStudenta(String ime, String indeks, String email, Soba soba) {
        Student student = new Student(ime, "Test", indeks, email);
        student.postaviHashLozinke(passwordEncoder.encode("DormSwap-test-lozinka"));
        student.evidentirajSobu(soba);
        return sacuvaj(student);
    }

    private <T> T sacuvaj(T entitet) {
        entityManager.persist(entitet);
        return entitet;
    }

    private Long trenutnaSoba(Long studentId) {
        return entityManager.find(Student.class, studentId).getTrenutnaSoba().getId();
    }

    private StatusPonude statusPonude(Long ponudaId) {
        return entityManager.find(PonudaRazmene.class, ponudaId).getStatus();
    }

    private record Scenario(
            Long janaId,
            Long anaId,
            Long janinaSobaId,
            Long aninaSobaId,
            Long janinZahtevId,
            Long aninZahtevId,
            Long ponudaId,
            Long konkurentskaPonudaId
    ) {
    }
}
