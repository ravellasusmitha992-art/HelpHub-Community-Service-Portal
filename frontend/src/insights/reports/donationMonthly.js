import { count, sum, average, percent, unique, median, validateReport } from "../engine.js";
import { label, status, email, validId, monthKey, ageBand, daysBetween, nonnegative, isRequestOpen, isDonationOpen, isTaskOpen, isTaskAssigned, isReceived, moneyCents, taskHours, elapsedHours, durationBand, campaignWindow, scheduleBand, text } from "../values.js";

export default validateReport({
  id: "donationMonthly",
  title: "Donation intake by month",
  description: "Compare donations by creation month, not payment settlement date.",
  source: "donations",
  roles: [
    "DONOR",
    "NGO",
    "ADMIN",
  ],
  dateField: "createdAt",
  groupTitle: "Creation month",
  group: row => monthKey(row.createdAt),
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
      "money",
      "Monetary records",
      row => text(row.donationType).toLowerCase() === 'money'
    ),
    count(
      "campaign",
      "Campaign contributions",
      row => Boolean(validId(row.campaignId))
    ),
  ]
});
