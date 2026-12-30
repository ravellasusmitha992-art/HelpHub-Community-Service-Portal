import { count, sum, average, percent, unique, median, validateReport } from "../engine.js";
import { label, status, email, validId, monthKey, ageBand, daysBetween, nonnegative, isRequestOpen, isDonationOpen, isTaskOpen, isTaskAssigned, isReceived, moneyCents, taskHours, elapsedHours, durationBand, campaignWindow, scheduleBand, text } from "../values.js";

export default validateReport({
  id: "campaignWindow",
  title: "Campaign date windows",
  description: "Compare actual calendar windows with recorded campaign status.",
  source: "campaigns",
  roles: [
    "DONOR",
    "NGO",
  ],
  dateField: "endDate",
  groupTitle: "Campaign date window",
  group: (row, filters) => campaignWindow(row, filters.asOf),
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
  ]
});
