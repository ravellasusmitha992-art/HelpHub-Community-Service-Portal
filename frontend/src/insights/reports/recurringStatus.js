import { count, sum, average, percent, unique, median, validateReport } from "../engine.js";
import { label, status, email, validId, monthKey, ageBand, daysBetween, nonnegative, isRequestOpen, isDonationOpen, isTaskOpen, isTaskAssigned, isReceived, moneyCents, taskHours, elapsedHours, durationBand, campaignWindow, scheduleBand, text } from "../values.js";

export default validateReport({
  id: "recurringStatus",
  title: "Recurring schedule lifecycle",
  description: "Review recurring donation schedule states. No payments are implied.",
  source: "recurring",
  roles: [
    "DONOR",
  ],
  dateField: "createdAt",
  groupTitle: "Status",
  group: row => status(row.status),
  include: null,
  metrics: [
    count(
      "records",
      "Schedules"
    ),
    count(
      "active",
      "Active",
      row => status(row.status) === 'ACTIVE'
    ),
    count(
      "paused",
      "Paused",
      row => status(row.status) === 'PAUSED'
    ),
    count(
      "cancelled",
      "Cancelled",
      row => status(row.status) === 'CANCELLED'
    ),
    count(
      "anonymous",
      "Anonymous schedules",
      row => row.anonymous === true
    ),
  ]
});
