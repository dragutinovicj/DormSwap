package rs.ac.bg.fon.dormswap.service.impl;

import com.cloudinary.Cloudinary;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Map;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.support.TransactionTemplate;
import rs.ac.bg.fon.dormswap.controller.StudentskaSobaController;
import rs.ac.bg.fon.dormswap.domain.Dom;
import rs.ac.bg.fon.dormswap.domain.FotografijaSobe;
import rs.ac.bg.fon.dormswap.domain.Soba;
import rs.ac.bg.fon.dormswap.domain.Student;
import rs.ac.bg.fon.dormswap.repository.FotografijaSobeRepository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:mysql://localhost:3306/dormswap_cloud_test",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
public class FotografijaSobeCloudinaryIT {

    private static final String EMAIL = "cloudinary.test@example.com";
    private static final String RUTA = "/api/v1/studenti/me/soba/fotografije";
    private static final int VELICINA_SLIKE = 16;

    @Autowired
    private StudentskaSobaController controller;

    @Autowired
    private Cloudinary cloudinary;

    @Autowired
    private FotografijaSobeRepository fotografijaRepository;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private TransactionTemplate transakcije;

    @PersistenceContext
    private EntityManager entityManager;

    private Long testSobaId;

    @Test
    void otpremaFotografijuIPreuzimaJePrekoCloudinaryLinka() throws Exception {
        testSobaId = transakcije.execute(status -> pripremiStudentaISobu());
        MockMvc mockMvc = MockMvcBuilders.standaloneSetup(controller).build();

        MockMultipartFile fajl = new MockMultipartFile(
                "fajl", "test-soba.png", "image/png", napraviPng()
        );

        byte[] odgovorOtpremanja = mockMvc.perform(
                        multipart(RUTA).file(fajl).principal(() -> EMAIL)
                )
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsByteArray();

        long fotografijaId = objectMapper.readTree(odgovorOtpremanja)
                .path("id").asLong();
        assertThat(fotografijaId).isPositive();

        byte[] odgovorPregleda = mockMvc.perform(get(RUTA).principal(() -> EMAIL))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsByteArray();

        JsonNode fotografije = objectMapper.readTree(odgovorPregleda);
        assertThat(fotografije.isArray()).isTrue();
        assertThat(fotografije.size()).isEqualTo(1);

        JsonNode fotografija = fotografije.get(0);
        assertThat(fotografija.path("id").asLong()).isEqualTo(fotografijaId);

        String url = fotografija.path("url").asText();
        assertThat(url).startsWith("https://");

        HttpRequest zahtev = HttpRequest.newBuilder(URI.create(url))
                .timeout(Duration.ofSeconds(20))
                .GET()
                .build();

        HttpClient klijent = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();

        HttpResponse<byte[]> odgovor = klijent.send(
                zahtev, HttpResponse.BodyHandlers.ofByteArray()
        );

        assertThat(odgovor.statusCode())
                .as("Cloudinary treba da vrati sliku preko privremenog linka")
                .isEqualTo(200);

        BufferedImage slika = ImageIO.read(new ByteArrayInputStream(odgovor.body()));
        assertThat(slika).isNotNull();
        assertThat(slika.getWidth()).isEqualTo(VELICINA_SLIKE);
        assertThat(slika.getHeight()).isEqualTo(VELICINA_SLIKE);
    }

    @AfterEach
    void obrisiTestnuFotografijuSaCloudinaryja() throws IOException {
        if (testSobaId == null) {
            return;
        }

        for (FotografijaSobe fotografija : fotografijaRepository
                .findBySoba_IdAndCloudPublicIdIsNotNullOrderByIdAsc(testSobaId)) {
            Map<?, ?> odgovor = cloudinary.uploader().destroy(
                    fotografija.getCloudPublicId(),
                    Map.of("resource_type", "image", "type", "authenticated")
            );
            assertThat(odgovor.get("result")).isIn("ok", "not found");
        }
    }

    private Long pripremiStudentaISobu() {
        Dom dom = new Dom("Cloudinary test dom", "A", Dom.Kategorija.I);
        entityManager.persist(dom);

        Soba soba = new Soba(dom, "101", 2, "Testna soba za proveru fotografija");
        entityManager.persist(soba);

        Student student = new Student("Ana", "Test", "101/2026", EMAIL);
        student.postaviHashLozinke(passwordEncoder.encode("DormSwap-test-lozinka"));
        student.evidentirajSobu(soba);
        entityManager.persist(student);

        return soba.getId();
    }

    private byte[] napraviPng() throws IOException {
        BufferedImage slika = new BufferedImage(
                VELICINA_SLIKE, VELICINA_SLIKE, BufferedImage.TYPE_INT_RGB
        );

        try (ByteArrayOutputStream izlaz = new ByteArrayOutputStream()) {
            ImageIO.write(slika, "png", izlaz);
            return izlaz.toByteArray();
        }
    }
}