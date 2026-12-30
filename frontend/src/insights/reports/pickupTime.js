import { count, sum, average, percent, unique, median, validateReport } from "../engine.js";
import { label, status, email, validId, monthKey, ageBand, daysBetween, nonnegative, isRequestOpen, isDonationOpen, isTaskOpen, isTaskAssigned, isReceived, moneyCents, taskHours, elapsedHours, durationBand, campaignWindow, scheduleBand, text } from "../values.js";

export default validateReport({
  id: "pickupTime",
  title: "Pickup appointment time",
  description: "Compare morning and afternoon appointment slots.",
  source: "pickups",
  roles: [
    "DONOR",
    "NGO",
  ],
  dateField: "preferredDate",
  groupTitle: "Pickup time period",
  group: row => { const hour = /^\d{2}:\d{2}/.test(text(row.preferredTime)) ? Number(row.preferredTime.slice(0,2)) : -1; return hour < 0 || hour > 23 ? 'Time unavailable' : hour < 12 ? 'AM' : 'PM'; },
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
      "overdue",
      "Overdue scheduled pickups",
      (row, filters) => status(row.status) === 'SCHEDULED' && scheduleBand(row.preferredDate, filters.asOf) === 'Overdue'
    ),
  ]
});
