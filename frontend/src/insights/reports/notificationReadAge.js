import { count, sum, average, percent, unique, median, validateReport } from "../engine.js";
import { label, status, email, validId, monthKey, ageBand, daysBetween, nonnegative, isRequestOpen, isDonationOpen, isTaskOpen, isTaskAssigned, isReceived, moneyCents, taskHours, elapsedHours, durationBand, campaignWindow, scheduleBand, text } from "../values.js";

export default validateReport({
  id: "notificationReadAge",
  title: "Read notification age",
  description: "Review age distribution of already-read messages.",
  source: "notifications",
  roles: [
    "NGO",
  ],
  dateField: "createdAt",
  groupTitle: "Notification age",
  group: (row, filters) => ageBand(daysBetween(row.createdAt, filters.asOf)),
  include: row => row.read === true,
  metrics: [
    count(
      "records",
      "Notifications"
    ),
    count(
      "read",
      "Read",
      row => row.read === true
    ),
  ]
});
