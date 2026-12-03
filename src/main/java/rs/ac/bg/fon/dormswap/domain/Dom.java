package rs.ac.bg.fon.dormswap.domain;

import jakarta.persistence.*;

@Entity
@Table(name = "dom")
public class Dom {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String naziv;

    private String oznakaBloka;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Kategorija kategorija;

    protected Dom(){

    }

    public Dom(String naziv, String oznakaBloka, Kategorija kategorija) {
        this.naziv = naziv;
        this.oznakaBloka = oznakaBloka;
        this.kategorija = kategorija;
    }

    public Long getId() {
        return id;
    }

    public String getNaziv() {
        return naziv;
    }

    public String getOznakaBloka() {
        return oznakaBloka;
    }

    public Kategorija getKategorija() {
        return kategorija;
    }

    public enum Kategorija {
        I, II, III, IV
    }
}
