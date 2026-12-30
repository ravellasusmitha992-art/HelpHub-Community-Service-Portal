import { count, sum, average, percent, unique, median, validateReport } from "../engine.js";
import { label, status, email, validId, monthKey, ageBand, daysBetween, nonnegative, isRequestOpen, isDonationOpen, isTaskOpen, isTaskAssigned, isReceived, moneyCents, taskHours, elapsedHours, durationBand, campaignWindow, scheduleBand, text } from "../values.js";

export default validateReport({
  id: "donationReceivedTypes",
  title: "Received donation types",
  description: "Review recorded donations already received or completed.",
  source: "donations",
  roles: [
    "DONOR",
    "NGO",
    "ADMIN",
  ],
  dateField: "createdAt",
  groupTitle: "Donation type",
  group: row => label(row.donationType),
  include: isReceived,
  metrics: [
    count(
      "records",
      "Donations"
    ),
    count(
      "money",
      "Monetary records",
      row => text(row.donationType).toLowerCase() === 'money'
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
