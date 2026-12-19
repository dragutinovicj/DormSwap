package rs.ac.bg.fon.dormswap.domain;

import jakarta.persistence.*;

@Entity
@Table(name = "fotografija_sobe")
public class FotografijaSobe {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "soba_id", nullable = false)
    private Soba soba;

    @Column(nullable = false, length = 30)
    private String tipSadrzaja;

    @Column(name = "cloud_public_id", length = 255)
    private String cloudPublicId;

    protected FotografijaSobe() {
    }

    public FotografijaSobe(Soba soba, String tipSadrzaja, String cloudPublicId) {
        this.soba = soba;
        this.tipSadrzaja = tipSadrzaja;
        this.cloudPublicId = cloudPublicId;
    }

    public Long getId() {
        return id;
    }

    public String getTipSadrzaja() {
        return tipSadrzaja;
    }

    public String getCloudPublicId() {
        return cloudPublicId;
    }
}
