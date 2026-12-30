import { count, sum, average, percent, unique, median, validateReport } from "../engine.js";
import { label, status, email, validId, monthKey, ageBand, daysBetween, nonnegative, isRequestOpen, isDonationOpen, isTaskOpen, isTaskAssigned, isReceived, moneyCents, taskHours, elapsedHours, durationBand, campaignWindow, scheduleBand, text } from "../values.js";

export default validateReport({
  id: "campaignStatus",
  title: "Campaign lifecycle",
  description: "Review the visible campaign lifecycle. Donors see only server-returned campaigns.",
  source: "campaigns",
  roles: [
    "DONOR",
    "NGO",
  ],
  dateField: "startDate",
  groupTitle: "Status",
  group: row => status(row.status),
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
