import { count, sum, average, percent, unique, median, validateReport } from "../engine.js";
import { label, status, email, validId, monthKey, ageBand, daysBetween, nonnegative, isRequestOpen, isDonationOpen, isTaskOpen, isTaskAssigned, isReceived, moneyCents, taskHours, elapsedHours, durationBand, campaignWindow, scheduleBand, text } from "../values.js";

export default validateReport({
  id: "pickupCalendar",
  title: "Monthly pickup calendar",
  description: "Review scheduled pickup months and outcomes.",
  source: "pickups",
  roles: [
    "DONOR",
    "NGO",
  ],
  dateField: "preferredDate",
  groupTitle: "Pickup month",
  group: row => monthKey(row.preferredDate),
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
