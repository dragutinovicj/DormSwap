package rs.ac.bg.fon.dormswap.controller;

import com.cloudinary.Cloudinary;
import com.cloudinary.Uploader;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Random;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.support.TransactionTemplate;
import rs.ac.bg.fon.dormswap.domain.Dom;
import rs.ac.bg.fon.dormswap.domain.FotografijaSobe;
import rs.ac.bg.fon.dormswap.domain.PonudaRazmene;
import rs.ac.bg.fon.dormswap.domain.Soba;
import rs.ac.bg.fon.dormswap.domain.Student;
import rs.ac.bg.fon.dormswap.domain.UcesceUPonudi;
import rs.ac.bg.fon.dormswap.domain.ZahtevZaZamenu;
import rs.ac.bg.fon.dormswap.repository.StudentRepository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:mysql://localhost:3306/dormswap_tok_test",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@AutoConfigureMockMvc
@ActiveProfiles("local")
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
                .andExpect(jsonPath("$.status").value("NA_CEKANJU"))
                .andExpect(jsonPath("$.prelasci[?(@.ime == 'Jana')].odgovor", hasItem("PRIHVACENO")))
                .andExpect(jsonPath("$.prelasci[?(@.ime == 'Ana')].prezime", hasItem("Test")));

        proveriTrenutnuSobu(jana, janinaSobaId);
        proveriTrenutnuSobu(ana, aninaSobaId);

        posaljiJson(ana, rutaOdgovora, potvrda)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REALIZOVANA"));

        proveriTrenutnuSobu(jana, aninaSobaId);
        proveriTrenutnuSobu(ana, janinaSobaId);
    }

    @Test
    void odbijenaPonudaSeNeVracaIPovlacenjeOtkazujeNovuPonudu() throws Exception {
        List<Long> domovi = transakcije.execute(status -> List.of(
                sacuvaj(new Dom("Povlačenje dom A", "A", Dom.Kategorija.I)).getId(),
                sacuvaj(new Dom("Povlačenje dom B", "B", Dom.Kategorija.I)).getId()));
        MockHttpSession jana = registrujIPrijavi("Jana", "421/2026", "jana.povlacenje@example.com");
        MockHttpSession ana = registrujIPrijavi("Ana", "422/2026", "ana.povlacenje@example.com");
        unesiSobu(jana, domovi.get(0), "121");
        unesiSobu(ana, domovi.get(1), "221");
        long zahtevId = posaljiZahtev(jana, domovi.get(1));
        posaljiZahtev(ana, domovi.get(0));

        MvcResult ponude = mockMvc.perform(get(MOJE_PONUDE).session(jana))
                .andExpect(jsonPath("$.length()").value(1))
                .andReturn();
        long odbijenaPonudaId = objectMapper.readTree(
                ponude.getResponse().getContentAsByteArray()).get(0).path("id").asLong();

        posaljiJson(jana, "/api/v1/ponude/" + odbijenaPonudaId + "/odgovor", Map.of("prihvata", false))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ODBIJENA"));
        mockMvc.perform(post("/api/v1/ponude/generisi").session(jana).with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        mockMvc.perform(delete("/api/v1/zahtevi/{zahtevId}", zahtevId).session(jana).with(csrf()))
                .andExpect(status().isNoContent());
        long ponovljeniZahtevId = posaljiZahtev(jana, domovi.get(1));
        mockMvc.perform(get(MOJE_PONUDE).session(jana))
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].status").value("ODBIJENA"))
                .andExpect(jsonPath("$[1].status").value("NA_CEKANJU"));

        mockMvc.perform(delete("/api/v1/zahtevi/{zahtevId}", ponovljeniZahtevId).session(jana).with(csrf()))
                .andExpect(status().isNoContent());
        mockMvc.perform(get(MOJE_PONUDE).session(ana))
                .andExpect(jsonPath("$[1].status").value("OTKAZANA"));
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
        String dogadjaji = "/api/v1/chatovi/dogadjaji";

        MvcResult prijem = mockMvc.perform(get(dogadjaji).session(ana).accept(MediaType.TEXT_EVENT_STREAM))
                .andExpect(status().isOk())
                .andExpect(request().asyncStarted())
                .andReturn();
        MvcResult drugiNalog = mockMvc.perform(get(dogadjaji).session(petar).accept(MediaType.TEXT_EVENT_STREAM))
                .andExpect(status().isOk())
                .andExpect(request().asyncStarted())
                .andReturn();

        posaljiJson(jana, rutaPoruka, Map.of("tekst", tekst))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.posiljalacIme").value("Jana"))
                .andExpect(jsonPath("$.posiljalacPrezime").value("Test"));

        assertTimeoutPreemptively(Duration.ofSeconds(3), () -> {
            while (!prijem.getResponse().getContentAsString(StandardCharsets.UTF_8).contains(tekst)) {
                Thread.sleep(10);
            }
        });
        assertThat(prijem.getResponse().getContentAsString(StandardCharsets.UTF_8))
                .contains("event:spreman", "event:poruka", "\"chatId\":" + chatId, "\"ponudaId\":" + ponudaId);
        assertThat(drugiNalog.getResponse().getContentAsString(StandardCharsets.UTF_8))
                .contains("event:spreman")
                .doesNotContain("event:poruka", tekst);
        prijem.getRequest().getAsyncContext().complete();
        drugiNalog.getRequest().getAsyncContext().complete();

        mockMvc.perform(get(rutaPoruka).session(petar))
                .andExpect(status().isForbidden());

        posaljiJson(petar, rutaPoruka, Map.of("tekst", "Petrova test poruka"))
                .andExpect(status().isForbidden());

        mockMvc.perform(get(rutaPoruka).session(ana))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.poruke.length()").value(1))
                .andExpect(jsonPath("$.poruke[0].tekst").value(tekst))
                .andExpect(jsonPath("$.poruke[0].posiljalacIme").value("Jana"))
                .andExpect(jsonPath("$.poruke[0].posiljalacPrezime").value("Test"));
    }

    @Test
    void otpremaFotografijuOdPrekoJednogMegabajtaSaVelikomRezolucijom() throws Exception {
        MockHttpSession student = registrujIPrijavi("Iva", "431/2026", "iva.fotografija@example.com");
        long domId = transakcije.execute(status ->
                sacuvaj(new Dom("Foto dom", "A", Dom.Kategorija.I)).getId());
        unesiSobu(student, domId, "130");

        var slika = new BufferedImage(4000, 3200, BufferedImage.TYPE_INT_RGB);
        var slucajniPikseli = new Random(2026);
        for (int y = 0; y < 100; y++) {
            for (int x = 0; x < slika.getWidth(); x++) {
                slika.setRGB(x, y, slucajniPikseli.nextInt(0x1000000));
            }
        }
        var izlaz = new ByteArrayOutputStream();
        ImageIO.write(slika, "png", izlaz);
        slika.flush();
        assertThat(izlaz.size()).isBetween(1024 * 1024 + 1, 2 * 1024 * 1024);

        Uploader uploader = mock(Uploader.class);
        when(cloudinary.uploader()).thenReturn(uploader);
        when(uploader.upload(any(byte[].class), anyMap())).thenAnswer(poziv -> {
            byte[] bajtovi = poziv.getArgument(0);
            assertThat(bajtovi.length).isLessThanOrEqualTo(2 * 1024 * 1024);
            var obradjena = ImageIO.read(new ByteArrayInputStream(bajtovi));
            assertThat(obradjena.getWidth()).isLessThanOrEqualTo(2400);
            assertThat(obradjena.getHeight()).isLessThanOrEqualTo(2400);
            assertThat(poziv.<Map<?, ?>>getArgument(1).get("type")).isEqualTo("authenticated");
            assertThat(poziv.<Map<?, ?>>getArgument(1).get("return_error")).isEqualTo(true);
            return Map.of();
        });

        mockMvc.perform(multipart(MOJA_SOBA + "/fotografije")
                        .file(new MockMultipartFile("fajl", "soba.png", "image/png", izlaz.toByteArray()))
                        .session(student)
                        .with(csrf()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber());

        doReturn(Map.of("error", Map.of("http_code", 401, "message", "Testna greška servisa")))
                .when(uploader).upload(any(byte[].class), anyMap());
        mockMvc.perform(multipart(MOJA_SOBA + "/fotografije")
                        .file(new MockMultipartFile("fajl", "soba.png", "image/png", izlaz.toByteArray()))
                        .session(student)
                        .with(csrf()))
                .andExpect(status().isBadGateway());
    }

    @Test
    void briseSamoFotografijuTrenutneSobeICuvaJeAkoCloudinaryOdbijeBrisanje() throws Exception {
        MockHttpSession iva = registrujIPrijavi("Iva", "441/2026", "iva.brisanje@example.com");
        MockHttpSession petar = registrujIPrijavi("Petar", "442/2026", "petar.brisanje@example.com");
        long domId = transakcije.execute(status ->
                sacuvaj(new Dom("Dom za proveru brisanja", "B", Dom.Kategorija.I)).getId());
        long ivinaSobaId = unesiSobu(iva, domId, "141");
        unesiSobu(petar, domId, "142");

        String publicId = "dormswap/test-brisanje";
        long fotografijaId = transakcije.execute(status -> sacuvaj(new FotografijaSobe(
                entityManager.getReference(Soba.class, ivinaSobaId), "image/jpeg", publicId)).getId());
        String putanja = MOJA_SOBA + "/fotografije/" + fotografijaId;

        mockMvc.perform(delete(putanja).session(iva))
                .andExpect(status().isForbidden());
        mockMvc.perform(delete(putanja).session(petar).with(csrf()))
                .andExpect(status().isNotFound());
        verifyNoInteractions(cloudinary);

        Uploader uploader = mock(Uploader.class);
        when(cloudinary.uploader()).thenReturn(uploader);
        when(cloudinary.privateDownload(eq(publicId), eq("jpg"), anyMap()))
                .thenReturn("https://example.com/probna-soba.jpg");
        when(uploader.destroy(eq(publicId), anyMap()))
                .thenReturn(Map.of("error", Map.of("http_code", 503)), Map.of("result", "ok"));

        mockMvc.perform(delete(putanja).session(iva).with(csrf()))
                .andExpect(status().isBadGateway());
        mockMvc.perform(get(MOJA_SOBA + "/fotografije").session(iva))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(fotografijaId));

        mockMvc.perform(delete(putanja).session(iva).with(csrf()))
                .andExpect(status().isNoContent());
        mockMvc.perform(get(MOJA_SOBA + "/fotografije").session(iva))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
        mockMvc.perform(delete(putanja).session(iva).with(csrf()))
                .andExpect(status().isNotFound());
        verify(uploader, times(2)).destroy(publicId, Map.of(
                "resource_type", "image", "type", "authenticated",
                "invalidate", true, "return_error", true, "timeout", 15));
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

    private long posaljiZahtev(MockHttpSession sesija, long zeljeniDomId) throws Exception {
        MvcResult rezultat = posaljiJson(sesija, "/api/v1/zahtevi", Map.of(
                "zeljeniDomId", zeljeniDomId,
                "zeljeniBrojKreveta", 2,
                "spremanDaDoplati", false
        )).andExpect(status().isCreated()).andReturn();
        return procitajId(rezultat, "id");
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
