import { count, sum, average, percent, unique, median, validateReport } from "../engine.js";
import { label, status, email, validId, monthKey, ageBand, daysBetween, nonnegative, isRequestOpen, isDonationOpen, isTaskOpen, isTaskAssigned, isReceived, moneyCents, taskHours, elapsedHours, durationBand, campaignWindow, scheduleBand, text } from "../values.js";

export default validateReport({
  id: "campaignFuture",
  title: "Future campaign starts",
  description: "Inspect campaigns whose planned start date is in the future.",
  source: "campaigns",
  roles: [
    "DONOR",
    "NGO",
  ],
  dateField: "startDate",
  groupTitle: "Campaign start month",
  group: row => monthKey(row.startDate),
  include: (row, filters) => campaignWindow(row, filters.asOf) === 'Upcoming',
  metrics: [
    count(
      "records",
      "Campaigns"
    ),
    count(
      "upcoming",
      "Upcoming",
      row => status(row.status) === 'UPCOMING'
    ),
    average(
      "duration",
      "Mean campaign days (inclusive)",
      row => { const span = daysBetween(row.startDate, row.endDate); return span === null || span < 0 ? null : span + 1; }
    ),
  ]
});
