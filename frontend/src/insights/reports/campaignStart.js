import { count, sum, average, percent, unique, median, validateReport } from "../engine.js";
import { label, status, email, validId, monthKey, ageBand, daysBetween, nonnegative, isRequestOpen, isDonationOpen, isTaskOpen, isTaskAssigned, isReceived, moneyCents, taskHours, elapsedHours, durationBand, campaignWindow, scheduleBand, text } from "../values.js";

export default validateReport({
  id: "campaignStart",
  title: "Campaign start calendar",
  description: "Review campaign start cohorts and mean planned duration.",
  source: "campaigns",
  roles: [
    "DONOR",
    "NGO",
  ],
  dateField: "startDate",
  groupTitle: "Campaign start month",
  group: row => monthKey(row.startDate),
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
