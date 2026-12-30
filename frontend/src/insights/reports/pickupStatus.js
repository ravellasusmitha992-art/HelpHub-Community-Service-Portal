import { count, sum, average, percent, unique, median, validateReport } from "../engine.js";
import { label, status, email, validId, monthKey, ageBand, daysBetween, nonnegative, isRequestOpen, isDonationOpen, isTaskOpen, isTaskAssigned, isReceived, moneyCents, taskHours, elapsedHours, durationBand, campaignWindow, scheduleBand, text } from "../values.js";

export default validateReport({
  id: "pickupStatus",
  title: "Donation pickup lifecycle",
  description: "Track pickup outcomes by recorded status.",
  source: "pickups",
  roles: [
    "DONOR",
    "NGO",
  ],
  dateField: "preferredDate",
  groupTitle: "Status",
  group: row => status(row.status),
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
    percent(
      "collectionRate",
      "Collection rate (%)",
      row => status(row.status) === 'COLLECTED'
    ),
  ]
});
