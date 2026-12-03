package com.ZzicGo.repository;
import com.ZzicGo.domain.cs.DailyCsDay;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
public interface DailyCsDayRepository extends JpaRepository<DailyCsDay, Long> {
    Optional<DailyCsDay> findByDate(LocalDate date);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select d from DailyCsDay d where d.date = :date")
    Optional<DailyCsDay> lockByDate(@Param("date") LocalDate date);

    @Query("""
            select d.date as studyDate, d.generationCompleted as completed
            from DailyCsDay d where d.date > :date order by d.date
            """)
    List<ImportSlot> findSlotsAfter(@Param("date") LocalDate date);

    interface ImportSlot {
        LocalDate getStudyDate();
        boolean getCompleted();
    }
}
