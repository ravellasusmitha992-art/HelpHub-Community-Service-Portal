import { count, sum, average, percent, unique, median, validateReport } from "../engine.js";
import { label, status, email, validId, monthKey, ageBand, daysBetween, nonnegative, isRequestOpen, isDonationOpen, isTaskOpen, isTaskAssigned, isReceived, moneyCents, taskHours, elapsedHours, durationBand, campaignWindow, scheduleBand, text } from "../values.js";

export default validateReport({
  id: "recurringPrivacy",
  title: "Recurring donor preferences",
  description: "Review anonymity options without exposing donor email.",
  source: "recurring",
  roles: [
    "DONOR",
  ],
  dateField: "createdAt",
  groupTitle: "Privacy preference",
  group: row => row.anonymous === true ? 'Anonymous' : 'Named',
  include: null,
  metrics: [
    count(
      "records",
      "Schedules"
    ),
    count(
      "active",
      "Active",
      row => status(row.status) === 'ACTIVE'
    ),
    count(
      "anonymous",
      "Anonymous schedules",
      row => row.anonymous === true
    ),
    count(
      "paused",
      "Paused",
      row => status(row.status) === 'PAUSED'
    ),
  ]
});
