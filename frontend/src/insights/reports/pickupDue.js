import { count, sum, average, percent, unique, median, validateReport } from "../engine.js";
import { label, status, email, validId, monthKey, ageBand, daysBetween, nonnegative, isRequestOpen, isDonationOpen, isTaskOpen, isTaskAssigned, isReceived, moneyCents, taskHours, elapsedHours, durationBand, campaignWindow, scheduleBand, text } from "../values.js";

export default validateReport({
  id: "pickupDue",
  title: "Scheduled pickup urgency",
  description: "Compare due and upcoming scheduled pickups.",
  source: "pickups",
  roles: [
    "DONOR",
    "NGO",
  ],
  dateField: "preferredDate",
  groupTitle: "Pickup date band",
  group: (row, filters) => scheduleBand(row.preferredDate, filters.asOf),
  include: row => status(row.status) === 'SCHEDULED',
  metrics: [
    count(
      "records",
      "Pickups"
    ),
    count(
      "scheduled",
      "Scheduled",
      row => status(row.status) === 'SCHEDULED'
    ),
    count(
      "overdue",
      "Overdue scheduled pickups",
      (row, filters) => status(row.status) === 'SCHEDULED' && scheduleBand(row.preferredDate, filters.asOf) === 'Overdue'
    ),
    count(
      "today",
      "Scheduled today",
      (row, filters) => status(row.status) === 'SCHEDULED' && scheduleBand(row.preferredDate, filters.asOf) === 'Today'
    ),
  ]
});
