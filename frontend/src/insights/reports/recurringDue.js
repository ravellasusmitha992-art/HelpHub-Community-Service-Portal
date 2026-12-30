import { count, sum, average, percent, unique, median, validateReport } from "../engine.js";
import { label, status, email, validId, monthKey, ageBand, daysBetween, nonnegative, isRequestOpen, isDonationOpen, isTaskOpen, isTaskAssigned, isReceived, moneyCents, taskHours, elapsedHours, durationBand, campaignWindow, scheduleBand, text } from "../values.js";

export default validateReport({
  id: "recurringDue",
  title: "Recurring schedule due dates",
  description: "Only active schedules are counted in the due-date view.",
  source: "recurring",
  roles: [
    "DONOR",
  ],
  dateField: "nextScheduledDate",
  groupTitle: "Next scheduled date",
  group: (row, filters) => scheduleBand(row.nextScheduledDate, filters.asOf),
  include: row => status(row.status) === 'ACTIVE',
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
