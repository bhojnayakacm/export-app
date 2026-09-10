package com.exportapp.api.ledger;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface LcLedgerRepository extends JpaRepository<LcLedgerEntry, Long> {

	Optional<LcLedgerEntry> findTopByDeliveryPartnerIdOrderByIdDesc(long deliveryPartnerId);

	List<LcLedgerEntry> findAllByDeliveryPartnerIdOrderByIdAsc(long deliveryPartnerId);

	List<LcLedgerEntry> findTop500ByDeliveryPartnerIdOrderByIdDesc(long deliveryPartnerId);

	Optional<LcLedgerEntry> findByOrderIdAndEntryKind(long orderId, LedgerEntryKind entryKind);

	boolean existsByReversalOfId(long reversalOfId);

	/** Newest entry per partner — the current balance of every ledger. */
	@Query("""
			select e from LcLedgerEntry e
			where e.id in (select max(e2.id) from LcLedgerEntry e2 group by e2.deliveryPartnerId)
			""")
	List<LcLedgerEntry> findLatestEntryPerPartner();

}
