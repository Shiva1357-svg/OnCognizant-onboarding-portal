package com.onboardone.repository;
import com.onboardone.model.DocumentRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface DocumentRecordRepository extends JpaRepository<DocumentRecord,Long> {
    List<DocumentRecord> findByUsernameOrderByUploadedAtDesc(String username);
    List<DocumentRecord> findAllByOrderByUploadedAtDesc();
    void deleteByUsername(String username);
}
