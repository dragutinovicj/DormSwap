package rs.ac.bg.fon.dormswap.service.impl;

import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import rs.ac.bg.fon.dormswap.domain.OdgovorNaPonudu;
import rs.ac.bg.fon.dormswap.domain.PonudaRazmene;
import rs.ac.bg.fon.dormswap.domain.Soba;
import rs.ac.bg.fon.dormswap.domain.StatusPonude;
import rs.ac.bg.fon.dormswap.domain.StatusZahteva;
import rs.ac.bg.fon.dormswap.domain.Student;
import rs.ac.bg.fon.dormswap.domain.UcesceUPonudi;
import rs.ac.bg.fon.dormswap.domain.ZahtevZaZamenu;
import rs.ac.bg.fon.dormswap.dto.OdgovorNaPonuduRequest;
import rs.ac.bg.fon.dormswap.mapper.PonudaRazmeneMapper;
import rs.ac.bg.fon.dormswap.repository.PonudaRazmeneRepository;
import rs.ac.bg.fon.dormswap.repository.StudentRepository;
import rs.ac.bg.fon.dormswap.repository.ZahtevZaZamenuRepository;
import rs.ac.bg.fon.dormswap.service.FotografijaSobeService;
import rs.ac.bg.fon.dormswap.service.PonudaRazmeneServiceImpl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class PonudaRazmeneServiceImplTest {

    private static final Long PONUDA_ID = 42L;
    private static final String JANIN_EMAIL = "jana@example.com";
    private static final String ANIN_EMAIL = "ana@example.com";

    @Mock
    private ZahtevZaZamenuRepository zahtevRepository;

    @Mock
    private PonudaRazmeneRepository ponudaRepository;

    @Mock
    private StudentRepository studentRepository;

    @Mock
    private PonudaRazmeneMapper ponudaRazmeneMapper;

    @Mock
    private FotografijaSobeService fotografijaSobeService;

    @InjectMocks
    private PonudaRazmeneServiceImpl servis;

    @Test
    void realizujeRazmenuTekKadaObeUcesnicePrihvate() {
        Soba janinaSoba = mock(Soba.class);
        Soba aninaSoba = mock(Soba.class);
        when(janinaSoba.getId()).thenReturn(101L);
        when(aninaSoba.getId()).thenReturn(102L);

        Student jana = studentUSobi(1L, janinaSoba);
        Student ana = studentUSobi(2L, aninaSoba);

        ZahtevZaZamenu janinZahtev = aktivanZahtev(jana);
        ZahtevZaZamenu aninZahtev = aktivanZahtev(ana);

        UcesceUPonudi janinoUcesce =
                new UcesceUPonudi(janinZahtev, janinaSoba, aninaSoba);
        UcesceUPonudi aninoUcesce =
                new UcesceUPonudi(aninZahtev, aninaSoba, janinaSoba);

        PonudaRazmene ponuda = spy(
                new PonudaRazmene(List.of(janinoUcesce, aninoUcesce))
        );
        doReturn(PONUDA_ID).when(ponuda).getId();

        when(studentRepository.findIdByEmail(JANIN_EMAIL))
                .thenReturn(Optional.of(1L));
        when(studentRepository.findIdByEmail(ANIN_EMAIL))
                .thenReturn(Optional.of(2L));
        when(zahtevRepository.zakljucajZahtevePonude(PONUDA_ID))
                .thenReturn(List.of(janinZahtev, aninZahtev));
        when(ponudaRepository.findByIdForUpdate(PONUDA_ID))
                .thenReturn(Optional.of(ponuda));

        OdgovorNaPonuduRequest prihvatanje = new OdgovorNaPonuduRequest(true, 0L);

        servis.odgovorNaPonudu(PONUDA_ID, JANIN_EMAIL, prihvatanje);

        assertThat(janinoUcesce.getOdgovor()).isEqualTo(OdgovorNaPonudu.PRIHVACENO);
        assertThat(aninoUcesce.getOdgovor()).isEqualTo(OdgovorNaPonudu.CEKA_ODGOVOR);
        assertThat(ponuda.getStatus()).isEqualTo(StatusPonude.NA_CEKANJU);

        verify(jana, never()).evidentirajSobu(any(Soba.class));
        verify(ana, never()).evidentirajSobu(any(Soba.class));
        verify(janinZahtev, never()).zatvori();
        verify(aninZahtev, never()).zatvori();
        verify(ponudaRepository, never())
                .otkaziDrugePonudeUcesnika(any(), anyList(), anyList(), any());

        servis.odgovorNaPonudu(PONUDA_ID, ANIN_EMAIL, prihvatanje);

        assertThat(aninoUcesce.getOdgovor()).isEqualTo(OdgovorNaPonudu.PRIHVACENO);
        assertThat(ponuda.getStatus()).isEqualTo(StatusPonude.REALIZOVANA);

        verify(jana).evidentirajSobu(aninaSoba);
        verify(ana).evidentirajSobu(janinaSoba);
        verify(janinZahtev).zatvori();
        verify(aninZahtev).zatvori();
        verify(ponudaRepository).otkaziDrugePonudeUcesnika(
                PONUDA_ID,
                List.of(1L, 2L),
                List.of(StatusPonude.NA_CEKANJU, StatusPonude.POTVRDJENA),
                StatusPonude.OTKAZANA
        );
    }

    private Student studentUSobi(long id, Soba soba) {
        Student student = mock(Student.class);
        when(student.getId()).thenReturn(id);
        when(student.getTrenutnaSoba()).thenReturn(soba);
        return student;
    }

    private ZahtevZaZamenu aktivanZahtev(Student student) {
        ZahtevZaZamenu zahtev = mock(ZahtevZaZamenu.class);
        when(zahtev.getStudent()).thenReturn(student);
        when(zahtev.getStatus()).thenReturn(StatusZahteva.AKTIVAN);
        return zahtev;
    }
}