package rs.ac.bg.fon.dormswap.domain;


import jakarta.persistence.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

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
}
