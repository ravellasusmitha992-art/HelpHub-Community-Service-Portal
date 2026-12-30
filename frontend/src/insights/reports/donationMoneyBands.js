import { count, sum, average, percent, unique, median, validateReport } from "../engine.js";
import { label, status, email, validId, monthKey, ageBand, daysBetween, nonnegative, isRequestOpen, isDonationOpen, isTaskOpen, isTaskAssigned, isReceived, moneyCents, taskHours, elapsedHours, durationBand, campaignWindow, scheduleBand, text } from "../values.js";

export default validateReport({
  id: "donationMoneyBands",
  title: "Monetary amount distribution",
  description: "Amounts are recorded numeric units; currency is not separately tracked. Avoid combining mixed currencies.",
  source: "donations",
  roles: [
    "DONOR",
    "NGO",
    "ADMIN",
  ],
  dateField: "createdAt",
  groupTitle: "Recorded amount band",
  group: row => { const cents = moneyCents(row); return cents === null ? 'Not a valid money record' : cents < 10000 ? 'Under 100' : cents < 50000 ? '100–499.99' : '500+'; },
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
    count(
      "invalidAmount",
      "Money records without valid amount",
      row => text(row.donationType).toLowerCase() === 'money' && moneyCents(row) === null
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
  ]
});
