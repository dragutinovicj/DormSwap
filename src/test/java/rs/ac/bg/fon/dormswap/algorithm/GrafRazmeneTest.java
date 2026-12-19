package rs.ac.bg.fon.dormswap.algorithm;


import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import rs.ac.bg.fon.dormswap.domain.Dom;
import rs.ac.bg.fon.dormswap.domain.Soba;
import rs.ac.bg.fon.dormswap.domain.StatusZahteva;
import rs.ac.bg.fon.dormswap.domain.Student;
import rs.ac.bg.fon.dormswap.domain.ZahtevZaZamenu;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

public class GrafRazmeneTest {

    @Test
    void pronalaziDirektnuZamenuIDuzuRotacijuRedom() {
        Dom prviDom = napraviDom(101L);
        Dom drugiDom = napraviDom(102L);
        Dom treciDom = napraviDom(103L);

        Student jana = napraviStudenta(1L, prviDom);
        Student ana = napraviStudenta(2L, drugiDom);
        Student petar = napraviStudenta(3L, treciDom);

        GrafRazmene graf = new GrafRazmene(List.of(
                napraviZahtev(1L, jana, drugiDom),
                napraviZahtev(2L, ana, prviDom),
                napraviZahtev(3L, ana, treciDom),
                napraviZahtev(4L, petar, prviDom)
        ));

        List<List<Long>> rotacije = graf.pronadjiRotacije(10);

        assertThat(rotacije).extracting(List::size).containsExactly(2, 3);
        assertThat(rotacije.get(0)).containsExactlyInAnyOrder(1L, 2L);
        assertThat(rotacije.get(1)).containsExactlyInAnyOrder(1L, 2L, 3L);
    }

    @ParameterizedTest
    @CsvSource({"10, 1", "11, 0"})
    void postujeGranicuOdDesetUcesnika(
            int brojStudenata,
            int ocekivaniBrojRotacija
    ) {
        List<Dom> domovi = new ArrayList<>();
        for (int i = 0; i < brojStudenata; i++) {
            domovi.add(napraviDom(100L + i));
        }

        List<ZahtevZaZamenu> zahtevi = new ArrayList<>();
        for (int i = 0; i < brojStudenata; i++) {
            Student student = napraviStudenta(i + 1L, domovi.get(i));
            Dom zeljeniDom = domovi.get((i + 1) % brojStudenata);
            zahtevi.add(napraviZahtev(i + 1L, student, zeljeniDom));
        }

        List<List<Long>> rotacije = new GrafRazmene(zahtevi)
                .pronadjiRotacije(10);

        assertThat(rotacije).hasSize(ocekivaniBrojRotacija);
        assertThat(rotacije).allSatisfy(
                rotacija -> assertThat(rotacija).hasSize(brojStudenata)
        );
    }

    private Dom napraviDom(long id) {
        Dom dom = mock(Dom.class);
        when(dom.getId()).thenReturn(id);
        return dom;
    }

    private Student napraviStudenta(long id, Dom dom) {
        Soba soba = mock(Soba.class);
        when(soba.getId()).thenReturn(id);
        when(soba.getDom()).thenReturn(dom);
        when(soba.getBrojKreveta()).thenReturn(2);

        Student student = mock(Student.class);
        when(student.getId()).thenReturn(id);
        when(student.getTrenutnaSoba()).thenReturn(soba);
        return student;
    }

    private ZahtevZaZamenu napraviZahtev(long id, Student student, Dom zeljeniDom) {
        ZahtevZaZamenu zahtev = mock(ZahtevZaZamenu.class);
        when(zahtev.getId()).thenReturn(id);
        when(zahtev.getStudent()).thenReturn(student);
        when(zahtev.getZeljeniDom()).thenReturn(zeljeniDom);
        when(zahtev.getZeljeniBrojKreveta()).thenReturn(2);
        when(zahtev.getStatus()).thenReturn(StatusZahteva.AKTIVAN);
        return zahtev;
    }
}
