package com.onboardone.repository;
import com.onboardone.model.OfferResponse;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface OfferResponseRepository extends JpaRepository<OfferResponse,Long> {
    List<OfferResponse> findAllByOrderBySubmittedAtDesc();
    List<OfferResponse> findByUsernameOrderBySubmittedAtDesc(String username);
    void deleteByUsername(String username);
}
