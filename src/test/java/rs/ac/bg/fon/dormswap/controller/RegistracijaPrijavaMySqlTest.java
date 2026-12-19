package rs.ac.bg.fon.dormswap.controller;

import com.cloudinary.Cloudinary;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.web.servlet.MockMvcPrint;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:mysql://localhost:3306/dormswap_auth_test",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@AutoConfigureMockMvc(print = MockMvcPrint.SYSTEM_OUT)
class RegistracijaPrijavaMySqlTest {

    private static final String EMAIL = "registracija.test@example.com";
    private static final String LOZINKA = "DormSwap-test-lozinka-2026";
    private static final String PROFIL = "/api/v1/studenti/me";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private Cloudinary cloudinary;

    @Test
    void registrujeStudentaIPrikazujeProfilPoslePrijave() throws Exception {
        mockMvc.perform(get(PROFIL).accept(MediaType.TEXT_HTML))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/login"))
                .andExpect(unauthenticated());

        String podaciZaRegistraciju = """
                {
                    "ime": "Ana",
                    "prezime": "Petrović",
                    "brojIndeksa": "301/2026",
                    "email": "%s",
                    "lozinka": "%s"
                }
                """.formatted(EMAIL, LOZINKA);

        mockMvc.perform(post("/api/v1/auth/registracija")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(podaciZaRegistraciju))
                .andExpect(status().isCreated());

        mockMvc.perform(formLogin()
                        .user(EMAIL)
                        .password("pogresna-test-lozinka"))
                .andExpect(status().is3xxRedirection())
                .andExpect(unauthenticated());

        MvcResult prijava = mockMvc.perform(formLogin()
                        .user(EMAIL)
                        .password(LOZINKA))
                .andExpect(status().is3xxRedirection())
                .andExpect(authenticated().withUsername(EMAIL))
                .andReturn();

        MockHttpSession sesija =
                (MockHttpSession) prijava.getRequest().getSession(false);

        assertThat(sesija).as("Prijava treba da otvori sesiju").isNotNull();

        mockMvc.perform(get(PROFIL).session(sesija))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.ime").value("Ana"))
                .andExpect(jsonPath("$.prezime").value("Petrović"))
                .andExpect(jsonPath("$.brojIndeksa").value("301/2026"))
                .andExpect(jsonPath("$.email").value(EMAIL))
                .andExpect(jsonPath("$.lozinka").doesNotHaveJsonPath())
                .andExpect(jsonPath("$.lozinkaHash").doesNotHaveJsonPath());
    }
}