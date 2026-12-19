package rs.ac.bg.fon.dormswap.repository;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import rs.ac.bg.fon.dormswap.domain.PonudaRazmene;
import rs.ac.bg.fon.dormswap.domain.Soba;
import rs.ac.bg.fon.dormswap.domain.StatusPonude;
import java.util.Collection;
import java.util.Optional;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import rs.ac.bg.fon.dormswap.domain.StatusPonude;
import java.util.List;
import java.util.Optional;

public interface PonudaRazmeneRepository extends JpaRepository<PonudaRazmene, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from PonudaRazmene p where p.id = :ponudaId")
    Optional<PonudaRazmene> findByIdForUpdate(@Param("ponudaId") Long ponudaId);

    @EntityGraph(attributePaths = {
            "ucesca",
            "ucesca.zahtev",
            "ucesca.zahtev.student",
            "ucesca.polaznaSoba",
            "ucesca.odredisnaSoba"
    })
    List<PonudaRazmene> findByStatusInOrderByIdAsc(List<StatusPonude> statusi);

    @EntityGraph(attributePaths = {
            "ucesca",
            "ucesca.zahtev",
            "ucesca.zahtev.student",
            "ucesca.polaznaSoba",
            "ucesca.odredisnaSoba"
    })
    @Query("""
       select p
       from PonudaRazmene p
       where exists (
           select u.id
           from UcesceUPonudi u
           where u.ponuda = p
             and u.zahtev.student.id = :studentId
       )
       """)
    List<PonudaRazmene> findZaStudenta(@Param("studentId") Long studentId);

    @Modifying
    @Query("""
       update PonudaRazmene p
       set p.status = :noviStatus
       where p.status in :otvoreniStatusi
         and exists (
             select u.id
             from UcesceUPonudi u
             where u.ponuda = p
               and u.zahtev.id = :zahtevId
         )
       """)
    int otkaziPonudeZaZahtev(
            @Param("zahtevId") Long zahtevId,
            @Param("otvoreniStatusi") List<StatusPonude> otvoreniStatusi,
            @Param("noviStatus") StatusPonude noviStatus);


    @Modifying(flushAutomatically = true)
    @Query("""
       update PonudaRazmene p
       set p.status = :noviStatus
       where p.id <> :realizovanaPonudaId
         and p.status in :otvoreniStatusi
         and exists (
             select u.id
             from UcesceUPonudi u
             where u.ponuda = p
               and u.zahtev.student.id in :studentIds
         )
       """)
    int otkaziDrugePonudeUcesnika(
            @Param("realizovanaPonudaId") Long realizovanaPonudaId,
            @Param("studentIds") List<Long> studentIds,
            @Param("otvoreniStatusi") List<StatusPonude> otvoreniStatusi,
            @Param("noviStatus") StatusPonude noviStatus);

    @Query("""
        select u.odredisnaSoba
        from PonudaRazmene p
        join p.ucesca u
        where p.id = :ponudaId
          and u.zahtev.student.email = :email
          and p.status in (:statusi)
        """)
    Optional<Soba> findIdOdredisnuSobuZaUcesnika(
            @Param("ponudaId") Long ponudaId,
            @Param("email") String email,
            @Param("statusi") Collection<StatusPonude> statusi
    );
}
