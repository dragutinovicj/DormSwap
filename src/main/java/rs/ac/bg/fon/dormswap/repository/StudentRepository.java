package rs.ac.bg.fon.dormswap.repository;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import rs.ac.bg.fon.dormswap.domain.Student;

import java.util.List;
import java.util.Optional;

public interface StudentRepository extends JpaRepository<Student, Long> {

    Optional<Student> findByEmail(String email);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from Student s where s.email = :email")
    Optional<Student> findByEmailForUpdate(@Param("email") String email);

    @Query("select s.id from Student s where s.email = :email")
    Optional<Long> findIdByEmail(@Param("email") String email);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
       select s
       from Student s
       where exists (
           select u.id
           from UcesceUPonudi u
           where u.ponuda.id = :ponudaId
             and u.zahtev.student = s
       )
       order by s.id
       """)
    List<Student> zakljucajUcesnikePonude(@Param("ponudaId") Long ponudaId);

    boolean existsByTrenutnaSoba_IdAndIdNot(Long sobaId, Long studentId);

}
