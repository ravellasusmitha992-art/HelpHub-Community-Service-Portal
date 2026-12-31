import React from 'react';
import {DONATION_STATUSES, donationStatusSummary} from './donationHistory.js';

const formatLabel = status => status.charAt(0) + status.slice(1).toLowerCase();

export default function DonationStatusSummary({donations}) {
  const {total, counts, other} = donationStatusSummary(donations);
  return (
    <div className="donation-status-summary" role="region" aria-label="Donation status summary">
      <div className="summary-chip total"><span>Total</span><b>{total}</b></div>
      {DONATION_STATUSES.map(status => (
        <div key={status} className={`summary-chip ${status.toLowerCase()}`}>
          <span>{formatLabel(status)}</span><b>{counts[status]}</b>
        </div>
      ))}
      {other > 0 && <div className="summary-chip other"><span>Other</span><b>{other}</b></div>}
    </div>
  );
}
