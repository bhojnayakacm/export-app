package com.exportapp.api.ledger;

import com.exportapp.api.identity.OrganizationDirectory;
import com.exportapp.api.identity.OrganizationDirectory.PartnerAccountRef;
import com.exportapp.api.ledger.web.dto.LedgerEntryResponse;
import com.exportapp.api.ledger.web.dto.PartnerBalanceResponse;
import com.exportapp.api.ledger.web.dto.PartnerLedgerResponse;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class LedgerQueryService {

	private final LcLedgerRepository ledgerRepository;
	private final OrganizationDirectory organizationDirectory;

	LedgerQueryService(LcLedgerRepository ledgerRepository,
			OrganizationDirectory organizationDirectory) {
		this.ledgerRepository = ledgerRepository;
		this.organizationDirectory = organizationDirectory;
	}

	/** A partner's own statement: current balance + newest-first entries. */
	@Transactional(readOnly = true)
	public PartnerLedgerResponse partnerStatement(long deliveryPartnerId) {
		List<LcLedgerEntry> entries = ledgerRepository
				.findTop500ByDeliveryPartnerIdOrderByIdDesc(deliveryPartnerId);
		LcLedgerEntry latest = entries.isEmpty() ? null : entries.getFirst();
		return new PartnerLedgerResponse(
				latest == null ? 0 : latest.getBalanceSnapshotCents(),
				latest == null ? null : latest.getCurrency(),
				entries.stream().map(LedgerEntryResponse::from).toList());
	}

	/** Admin finance view: every delivery partner with their current balance. */
	@Transactional(readOnly = true)
	public List<PartnerBalanceResponse> partnerBalances() {
		Map<Long, LcLedgerEntry> latestByPartner = ledgerRepository.findLatestEntryPerPartner()
				.stream()
				.collect(Collectors.toMap(LcLedgerEntry::getDeliveryPartnerId, Function.identity()));
		return organizationDirectory.deliveryPartners().stream()
				.map(partner -> toBalanceResponse(partner, latestByPartner.get(partner.id())))
				.toList();
	}

	private static PartnerBalanceResponse toBalanceResponse(PartnerAccountRef partner,
			LcLedgerEntry latest) {
		return new PartnerBalanceResponse(
				partner.publicId(),
				partner.name(),
				partner.status(),
				latest == null ? 0 : latest.getBalanceSnapshotCents(),
				latest == null ? null : latest.getCurrency(),
				latest == null ? null : latest.getCreatedAt());
	}

}
