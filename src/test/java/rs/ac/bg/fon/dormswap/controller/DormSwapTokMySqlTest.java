package rs.ac.bg.fon.dormswap.controller;

import com.cloudinary.Cloudinary;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.support.TransactionTemplate;
import rs.ac.bg.fon.dormswap.domain.Dom;
import rs.ac.bg.fon.dormswap.domain.PonudaRazmene;
import rs.ac.bg.fon.dormswap.domain.Soba;
import rs.ac.bg.fon.dormswap.domain.Student;
import rs.ac.bg.fon.dormswap.domain.UcesceUPonudi;
import rs.ac.bg.fon.dormswap.domain.ZahtevZaZamenu;
import rs.ac.bg.fon.dormswap.repository.StudentRepository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:mysql://localhost:3306/dormswap_tok_test",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@AutoConfigureMockMvc
public class DormSwapTokMySqlTest {

    private static final String MOJA_SOBA = "/api/v1/studenti/me/soba";
    private static final String MOJE_PONUDE = "/api/v1/ponude/moje";
    private static final String LOZINKA = "DormSwap-tok-test-lozinka";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private TransactionTemplate transakcije;

    @Autowired
    private StudentRepository studentRepository;

    @PersistenceContext
    private EntityManager entityManager;

    @MockitoBean
    private Cloudinary cloudinary;

    @Test
    void automatskiKreiraPonuduIRealizujeRazmenuPosleObePotvrde() throws Exception {
        long prviDomId = transakcije.execute(status ->
                sacuvaj(new Dom("Razmena dom A", "A", Dom.Kategorija.I)).getId()
        );
        long drugiDomId = transakcije.execute(status ->
                sacuvaj(new Dom("Razmena dom B", "B", Dom.Kategorija.I)).getId()
        );

        MockHttpSession jana =
                registrujIPrijavi("Jana", "401/2026", "jana.razmena@example.com");
        MockHttpSession ana =
                registrujIPrijavi("Ana", "402/2026", "ana.razmena@example.com");

        long janinaSobaId = unesiSobu(jana, prviDomId, "101");
        long aninaSobaId = unesiSobu(ana, drugiDomId, "202");

        posaljiZahtev(jana, drugiDomId);

        mockMvc.perform(get(MOJE_PONUDE).session(jana))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        posaljiZahtev(ana, prviDomId);

        MvcResult ponude = mockMvc.perform(get(MOJE_PONUDE).session(jana))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].status").value("NA_CEKANJU"))
                .andReturn();

        long ponudaId = objectMapper.readTree(
                ponude.getResponse().getContentAsByteArray()
        ).get(0).path("id").asLong();
        assertThat(ponudaId).isPositive();

        mockMvc.perform(get(MOJE_PONUDE).session(ana))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(ponudaId));

        String rutaOdgovora = "/api/v1/ponude/" + ponudaId + "/odgovor";
        Map<String, ?> potvrda = Map.of("prihvata", true, "iznosDoplate", 0);

        posaljiJson(jana, rutaOdgovora, potvrda)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("NA_CEKANJU"));

        proveriTrenutnuSobu(jana, janinaSobaId);
        proveriTrenutnuSobu(ana, aninaSobaId);

        posaljiJson(ana, rutaOdgovora, potvrda)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REALIZOVANA"));

        proveriTrenutnuSobu(jana, aninaSobaId);
        proveriTrenutnuSobu(ana, janinaSobaId);
    }

    @Test
    void samoUcesniciPonudeMoguDaCitajuISaljuPoruke() throws Exception {
        String janinEmail = "jana.cet@example.com";
        String aninEmail = "ana.cet@example.com";

        MockHttpSession jana = registrujIPrijavi("Jana", "411/2026", janinEmail);
        MockHttpSession ana = registrujIPrijavi("Ana", "412/2026", aninEmail);
        MockHttpSession petar =
                registrujIPrijavi("Petar", "413/2026", "petar.cet@example.com");

        long ponudaId = pripremiPonuduZaCet(janinEmail, aninEmail);

        MvcResult rezultatCeta = mockMvc.perform(
                        post("/api/v1/ponude/{ponudaId}/chat", ponudaId)
                                .session(jana)
                                .with(csrf()))
                .andExpect(status().isOk())
                .andReturn();

        long chatId = procitajId(rezultatCeta, "chatId");
        String rutaPoruka = "/api/v1/chatovi/" + chatId + "/poruke";
        String tekst = "Zdravo, meni odgovara razmena.";

        posaljiJson(jana, rutaPoruka, Map.of("tekst", tekst))
                .andExpect(status().isCreated());

        mockMvc.perform(get(rutaPoruka).session(petar))
                .andExpect(status().isForbidden());

        posaljiJson(petar, rutaPoruka, Map.of("tekst", "Petrova test poruka"))
                .andExpect(status().isForbidden());

        mockMvc.perform(get(rutaPoruka).session(ana))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.poruke.length()").value(1))
                .andExpect(jsonPath("$.poruke[0].tekst").value(tekst));
    }

    private long pripremiPonuduZaCet(String janinEmail, String aninEmail) {
        return transakcije.execute(status -> {
            Student jana = studentRepository.findByEmail(janinEmail).orElseThrow();
            Student ana = studentRepository.findByEmail(aninEmail).orElseThrow();

            Dom prviDom = sacuvaj(new Dom("Cet dom A", "A", Dom.Kategorija.I));
            Dom drugiDom = sacuvaj(new Dom("Cet dom B", "B", Dom.Kategorija.I));
            Soba janinaSoba = sacuvaj(new Soba(prviDom, "111", 2, "Janina soba"));
            Soba aninaSoba = sacuvaj(new Soba(drugiDom, "222", 2, "Anina soba"));

            jana.evidentirajSobu(janinaSoba);
            ana.evidentirajSobu(aninaSoba);

            ZahtevZaZamenu janinZahtev =
                    sacuvaj(new ZahtevZaZamenu(drugiDom, jana, 2, false));
            ZahtevZaZamenu aninZahtev =
                    sacuvaj(new ZahtevZaZamenu(prviDom, ana, 2, false));

            PonudaRazmene ponuda = sacuvaj(new PonudaRazmene(List.of(
                    new UcesceUPonudi(janinZahtev, janinaSoba, aninaSoba),
                    new UcesceUPonudi(aninZahtev, aninaSoba, janinaSoba)
            )));
            return ponuda.getId();
        });
    }

    private MockHttpSession registrujIPrijavi(
            String ime, String brojIndeksa, String email
    ) throws Exception {
        String registracija = objectMapper.writeValueAsString(Map.of(
                "ime", ime,
                "prezime", "Test",
                "brojIndeksa", brojIndeksa,
                "email", email,
                "lozinka", LOZINKA
        ));

        mockMvc.perform(post("/api/v1/auth/registracija")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registracija))
                .andExpect(status().isCreated());

        MvcResult prijava = mockMvc.perform(formLogin().user(email).password(LOZINKA))
                .andExpect(status().is3xxRedirection())
                .andExpect(authenticated().withUsername(email))
                .andReturn();

        MockHttpSession sesija = (MockHttpSession) prijava.getRequest().getSession(false);
        assertThat(sesija).isNotNull();
        return sesija;
    }

    private long unesiSobu(MockHttpSession sesija, long domId, String brojSobe)
            throws Exception {
        MvcResult rezultat = posaljiJson(sesija, MOJA_SOBA, Map.of(
                "domId", domId,
                "brojSobe", brojSobe,
                "brojKreveta", 2,
                "opis", "Dvokrevetna test soba"
        )).andExpect(status().is2xxSuccessful()).andReturn();

        return procitajId(rezultat, "id");
    }

    private void posaljiZahtev(MockHttpSession sesija, long zeljeniDomId) throws Exception {
        posaljiJson(sesija, "/api/v1/zahtevi", Map.of(
                "zeljeniDomId", zeljeniDomId,
                "zeljeniBrojKreveta", 2,
                "spremanDaDoplati", false
        )).andExpect(status().isCreated());
    }

    private void proveriTrenutnuSobu(MockHttpSession sesija, long sobaId) throws Exception {
        mockMvc.perform(get(MOJA_SOBA).session(sesija))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(sobaId));
    }

    private ResultActions posaljiJson(
            MockHttpSession sesija, String ruta, Map<String, ?> podaci
    ) throws Exception {
        return mockMvc.perform(post(ruta)
                .session(sesija)
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(podaci)));
    }

    private long procitajId(MvcResult rezultat, String polje) throws Exception {
        long id = objectMapper.readTree(
                rezultat.getResponse().getContentAsByteArray()
        ).path(polje).asLong();
        assertThat(id).isPositive();
        return id;
    }

    private <T> T sacuvaj(T entitet) {
        entityManager.persist(entitet);
        return entitet;

    }
}