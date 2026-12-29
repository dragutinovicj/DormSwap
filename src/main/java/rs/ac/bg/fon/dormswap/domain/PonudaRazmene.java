package rs.ac.bg.fon.dormswap.domain;


import jakarta.persistence.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

@Entity
@Table(name= "ponuda_razmene")
public class PonudaRazmene {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private LocalDateTime datumKreiranja = LocalDateTime.now();

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatusPonude status = StatusPonude.NA_CEKANJU;

    @OneToMany(mappedBy = "ponuda", cascade = CascadeType.PERSIST)
    private List<UcesceUPonudi> ucesca = new ArrayList<>();

    protected PonudaRazmene(){

    }

    public PonudaRazmene(List<UcesceUPonudi> ucesca) {
        if (ucesca.size() < 2) {
            throw new IllegalArgumentException(
                    "Ponuda mora imati najmanje dva učešća.");
        }

        for (UcesceUPonudi ucesce : ucesca) {
            ucesce.poveziSaPonudom(this);
            this.ucesca.add(ucesce);
        }
    }

    public Long getId() {
        return id;
    }

    public StatusPonude getStatus() {
        return status;
    }

    public List<UcesceUPonudi> getUcesca() {
        return ucesca;
    }

    public void potvrdiAkoSuSviPrihvatili() {
        boolean sviSuPrihvatili = ucesca.stream()
                .allMatch(ucesce ->
                        ucesce.getOdgovor() == OdgovorNaPonudu.PRIHVACENO);

        if (sviSuPrihvatili) {
            status = StatusPonude.POTVRDJENA;
        }
    }

    public void odbij() {
        status = StatusPonude.ODBIJENA;
    }

    public void otkazi() {
        if (status == StatusPonude.NA_CEKANJU || status == StatusPonude.POTVRDJENA) {
            status = StatusPonude.OTKAZANA;
        }
    }

    public void realizuj() {
        if (status != StatusPonude.POTVRDJENA) {
            throw new IllegalStateException("Samo potvrđena ponuda može da se realizuje.");
        }

        status = StatusPonude.REALIZOVANA;
    }
}
