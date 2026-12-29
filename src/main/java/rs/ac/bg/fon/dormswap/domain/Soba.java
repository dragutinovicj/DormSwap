package rs.ac.bg.fon.dormswap.domain;


import jakarta.persistence.*;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name="soba", uniqueConstraints = {
        @UniqueConstraint(columnNames = {"dom_id", "broj_sobe"})
})
public class Soba {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "dom_id", nullable = false)
    private Dom dom;

    @Column(name="broj_sobe", nullable = false)
    private String brojSobe;

    @Column(nullable = false)
    private int brojKreveta;

    @Column(length = 1000)
    private String opis;

    @ElementCollection
    @CollectionTable(
            name = "soba_fotografija",
            joinColumns = @JoinColumn(name= "soba_id")
    )
    @Column(name="putanja", nullable = false)
    private List<String> fotografije= new ArrayList<>();

    protected Soba() {
    }

    public Long getId() {
        return id;
    }

    public Dom getDom() {
        return dom;
    }

    public int getBrojKreveta() {
        return brojKreveta;
    }

    public String getBrojSobe() {
        return brojSobe;
    }

    public String getOpis() {
        return opis;
    }

    public Soba(Dom dom, String brojSobe, int brojKreveta, String opis) {
        this.dom = dom;
        this.brojSobe = brojSobe;
        this.brojKreveta = brojKreveta;
        this.opis = opis;
    }

    public void ispraviPodatke(int brojKreveta, String opis) {
        this.brojKreveta = brojKreveta;
        this.opis = opis;
    }
}
