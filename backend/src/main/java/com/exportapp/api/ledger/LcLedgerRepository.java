package com.exportapp.api.ledger;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LcLedgerRepository extends JpaRepository<LcLedgerEntry, Long> {

	Optional<LcLedgerEntry> findTopByDeliveryPartnerIdOrderByIdDesc(long deliveryPartnerId);

	List<LcLedgerEntry> findAllByDeliveryPartnerIdOrderByIdAsc(long deliveryPartnerId);

}
