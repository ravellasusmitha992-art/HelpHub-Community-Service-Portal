import { count, sum, average, percent, unique, median, validateReport } from "../engine.js";
import { label, status, email, validId, monthKey, ageBand, daysBetween, nonnegative, isRequestOpen, isDonationOpen, isTaskOpen, isTaskAssigned, isReceived, moneyCents, taskHours, elapsedHours, durationBand, campaignWindow, scheduleBand, text } from "../values.js";

export default validateReport({
  id: "pickupIntake",
  title: "Pickup booking cohorts",
  description: "Review pickup booking creation months and current outcomes.",
  source: "pickups",
  roles: [
    "DONOR",
    "NGO",
  ],
  dateField: "createdAt",
  groupTitle: "Creation month",
  group: row => monthKey(row.createdAt),
  include: null,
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
      "collected",
      "Collected",
      row => status(row.status) === 'COLLECTED'
    ),
    count(
      "cancelled",
      "Cancelled",
      row => status(row.status) === 'CANCELLED'
    ),
  ]
});
