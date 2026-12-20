package org.donorbase.service;

import org.donorbase.domain.Donor;

import java.math.BigDecimal;

/** One row of the donor directory: the record plus its derived lifetime giving. */
public record DonorRow(Donor donor, BigDecimal lifetimeTotal, long giftCount) {
}
