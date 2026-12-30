import { count, sum, average, percent, unique, median, validateReport } from "../engine.js";
import { label, status, email, validId, monthKey, ageBand, daysBetween, nonnegative, isRequestOpen, isDonationOpen, isTaskOpen, isTaskAssigned, isReceived, moneyCents, taskHours, elapsedHours, durationBand, campaignWindow, scheduleBand, text } from "../values.js";

export default validateReport({
  id: "recurringType",
  title: "Recurring donation type",
  description: "Review what donation types are planned.",
  source: "recurring",
  roles: [
    "DONOR",
  ],
  dateField: "createdAt",
  groupTitle: "Donation type",
  group: row => label(row.donationType),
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
      "due",
      "Active due today or earlier",
      (row, filters) => status(row.status) === 'ACTIVE' && ['Overdue','Today'].includes(scheduleBand(row.nextScheduledDate, filters.asOf))
    ),
    count(
      "nextWeek",
      "Active due in next 7 days",
      (row, filters) => status(row.status) === 'ACTIVE' && scheduleBand(row.nextScheduledDate, filters.asOf) === 'Next 7 days'
    ),
  ]
});
