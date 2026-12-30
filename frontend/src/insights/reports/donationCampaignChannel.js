import { count, sum, average, percent, unique, median, validateReport } from "../engine.js";
import { label, status, email, validId, monthKey, ageBand, daysBetween, nonnegative, isRequestOpen, isDonationOpen, isTaskOpen, isTaskAssigned, isReceived, moneyCents, taskHours, elapsedHours, durationBand, campaignWindow, scheduleBand, text } from "../values.js";

export default validateReport({
  id: "donationCampaignChannel",
  title: "Campaign versus direct donations",
  description: "Compare campaign-linked and direct donation records.",
  source: "donations",
  roles: [
    "DONOR",
    "NGO",
    "ADMIN",
  ],
  dateField: "createdAt",
  groupTitle: "Contribution channel",
  group: row => validId(row.campaignId) ? 'Campaign-linked' : 'Direct donation',
  include: null,
  metrics: [
    count(
      "records",
      "Donations"
    ),
    count(
      "open",
      "Pending or approved",
      isDonationOpen
    ),
    count(
      "received",
      "Received or completed",
      isReceived
    ),
    count(
      "campaign",
      "Campaign contributions",
      row => Boolean(validId(row.campaignId))
    ),
  ]
});
