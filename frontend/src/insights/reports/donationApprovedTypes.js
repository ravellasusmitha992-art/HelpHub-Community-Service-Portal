import { count, sum, average, percent, unique, median, validateReport } from "../engine.js";
import { label, status, email, validId, monthKey, ageBand, daysBetween, nonnegative, isRequestOpen, isDonationOpen, isTaskOpen, isTaskAssigned, isReceived, moneyCents, taskHours, elapsedHours, durationBand, campaignWindow, scheduleBand, text } from "../values.js";

export default validateReport({
  id: "donationApprovedTypes",
  title: "Approved donations by type",
  description: "Find approved donations awaiting collection or receipt.",
  source: "donations",
  roles: [
    "DONOR",
    "NGO",
    "ADMIN",
  ],
  dateField: "createdAt",
  groupTitle: "Donation type",
  group: row => label(row.donationType),
  include: row => status(row.status) === 'APPROVED',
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
      "unclaimed",
      "Unclaimed donations",
      row => !email(row.ngoEmail)
    ),
  ]
});
