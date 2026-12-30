import { count, sum, average, percent, unique, median, validateReport } from "../engine.js";
import { label, status, email, validId, monthKey, ageBand, daysBetween, nonnegative, isRequestOpen, isDonationOpen, isTaskOpen, isTaskAssigned, isReceived, moneyCents, taskHours, elapsedHours, durationBand, campaignWindow, scheduleBand, text } from "../values.js";

export default validateReport({
  id: "campaignEnd",
  title: "Campaign end calendar",
  description: "Review planned ending periods for current campaigns.",
  source: "campaigns",
  roles: [
    "DONOR",
    "NGO",
  ],
  dateField: "endDate",
  groupTitle: "Campaign end month",
  group: row => monthKey(row.endDate),
  include: null,
  metrics: [
    count(
      "records",
      "Campaigns"
    ),
    count(
      "active",
      "Active",
      row => status(row.status) === 'ACTIVE'
    ),
    count(
      "complete",
      "Completed",
      row => status(row.status) === 'COMPLETED'
    ),
    count(
      "ended",
      "Past end date, not completed",
      (row, filters) => campaignWindow(row, filters.asOf) === 'Past end date'
    ),
    average(
      "duration",
      "Mean campaign days (inclusive)",
      row => { const span = daysBetween(row.startDate, row.endDate); return span === null || span < 0 ? null : span + 1; }
    ),
  ]
});
