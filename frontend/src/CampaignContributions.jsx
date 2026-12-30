import React from 'react';
export default function CampaignContributions({summary}) {
  if(!summary)return null;
  return <dl className="campaign-contributions">
    <div><dt>Contributions</dt><dd>{summary.contributionCount}</dd></div>
    <div><dt>Pending receipts</dt><dd>{Number(summary.pendingAmount).toFixed(2)}</dd></div>
    <div><dt>Received</dt><dd>{Number(summary.receivedAmount).toFixed(2)}</dd></div>
  </dl>;
}
