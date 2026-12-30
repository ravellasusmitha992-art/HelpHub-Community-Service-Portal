import { count, sum, average, percent, unique, median, validateReport } from "../engine.js";
import { label, status, email, validId, monthKey, ageBand, daysBetween, nonnegative, isRequestOpen, isDonationOpen, isTaskOpen, isTaskAssigned, isReceived, moneyCents, taskHours, elapsedHours, durationBand, campaignWindow, scheduleBand, text } from "../values.js";

export default validateReport({
  id: "recurringFrequency",
  title: "Recurring donation frequency",
  description: "Compare weekly and monthly schedules.",
  source: "recurring",
  roles: [
    "DONOR",
  ],
  dateField: "createdAt",
  groupTitle: "Frequency",
  group: row => status(row.frequency),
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
      "due",
      "Active due today or earlier",
      (row, filters) => status(row.status) === 'ACTIVE' && ['Overdue','Today'].includes(scheduleBand(row.nextScheduledDate, filters.asOf))
    ),
  ]
});
