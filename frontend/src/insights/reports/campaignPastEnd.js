import { count, sum, average, percent, unique, median, validateReport } from "../engine.js";
import { label, status, email, validId, monthKey, ageBand, daysBetween, nonnegative, isRequestOpen, isDonationOpen, isTaskOpen, isTaskAssigned, isReceived, moneyCents, taskHours, elapsedHours, durationBand, campaignWindow, scheduleBand, text } from "../values.js";

export default validateReport({
  id: "campaignPastEnd",
  title: "Unclosed expired campaigns",
  description: "Identify campaigns past their end date that have not been marked completed.",
  source: "campaigns",
  roles: [
    "DONOR",
    "NGO",
  ],
  dateField: "endDate",
  groupTitle: "Location",
  group: row => label(row.location),
  include: (row, filters) => campaignWindow(row, filters.asOf) === 'Past end date',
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
