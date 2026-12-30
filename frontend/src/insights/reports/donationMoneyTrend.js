import { count, sum, average, percent, unique, median, validateReport } from "../engine.js";
import { label, status, email, validId, monthKey, ageBand, daysBetween, nonnegative, isRequestOpen, isDonationOpen, isTaskOpen, isTaskAssigned, isReceived, moneyCents, taskHours, elapsedHours, durationBand, campaignWindow, scheduleBand, text } from "../values.js";

export default validateReport({
  id: "donationMoneyTrend",
  title: "Monetary contribution cohorts",
  description: "Recorded monetary values by creation month. Do not combine currencies if legacy records differ.",
  source: "donations",
  roles: [
    "DONOR",
    "NGO",
    "ADMIN",
  ],
  dateField: "createdAt",
  groupTitle: "Creation month",
  group: row => monthKey(row.createdAt),
  include: row => text(row.donationType).toLowerCase() === 'money',
  metrics: [
    count(
      "records",
      "Donations"
    ),
    average(
      "avgAmount",
      "Mean valid monetary amount",
      moneyCents,
      100
    ),
    sum(
      "pendingAmount",
      "Pending amount (recorded units)",
      row => isDonationOpen(row) ? moneyCents(row) : null,
      100
    ),
    sum(
      "receivedAmount",
      "Received amount (recorded units)",
      row => isReceived(row) ? moneyCents(row) : null,
      100
    ),
    count(
      "invalidAmount",
      "Money records without valid amount",
      row => text(row.donationType).toLowerCase() === 'money' && moneyCents(row) === null
    ),
  ]
});
