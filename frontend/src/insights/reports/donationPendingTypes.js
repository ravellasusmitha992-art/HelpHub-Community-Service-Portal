import { count, sum, average, percent, unique, median, validateReport } from "../engine.js";
import { label, status, email, validId, monthKey, ageBand, daysBetween, nonnegative, isRequestOpen, isDonationOpen, isTaskOpen, isTaskAssigned, isReceived, moneyCents, taskHours, elapsedHours, durationBand, campaignWindow, scheduleBand, text } from "../values.js";

export default validateReport({
  id: "donationPendingTypes",
  title: "Pending donations by type",
  description: "Inspect donations awaiting initial review.",
  source: "donations",
  roles: [
    "DONOR",
    "NGO",
    "ADMIN",
  ],
  dateField: "createdAt",
  groupTitle: "Donation type",
  group: row => label(row.donationType),
  include: row => status(row.status) === 'PENDING',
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
      "invalidAmount",
      "Money records without valid amount",
      row => text(row.donationType).toLowerCase() === 'money' && moneyCents(row) === null
    ),
    count(
      "unclaimed",
      "Unclaimed donations",
      row => !email(row.ngoEmail)
    ),
  ]
});
