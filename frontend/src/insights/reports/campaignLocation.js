import { count, sum, average, percent, unique, median, validateReport } from "../engine.js";
import { label, status, email, validId, monthKey, ageBand, daysBetween, nonnegative, isRequestOpen, isDonationOpen, isTaskOpen, isTaskAssigned, isReceived, moneyCents, taskHours, elapsedHours, durationBand, campaignWindow, scheduleBand, text } from "../values.js";

export default validateReport({
  id: "campaignLocation",
  title: "Campaigns by location",
  description: "Locate ongoing and upcoming campaign activity.",
  source: "campaigns",
  roles: [
    "DONOR",
    "NGO",
  ],
  dateField: "startDate",
  groupTitle: "Location",
  group: row => label(row.location),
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
