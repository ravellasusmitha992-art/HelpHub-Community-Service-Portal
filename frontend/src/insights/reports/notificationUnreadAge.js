import { count, sum, average, percent, unique, median, validateReport } from "../engine.js";
import { label, status, email, validId, monthKey, ageBand, daysBetween, nonnegative, isRequestOpen, isDonationOpen, isTaskOpen, isTaskAssigned, isReceived, moneyCents, taskHours, elapsedHours, durationBand, campaignWindow, scheduleBand, text } from "../values.js";

export default validateReport({
  id: "notificationUnreadAge",
  title: "Unread notification aging",
  description: "Find unread notifications by age.",
  source: "notifications",
  roles: [
    "NGO",
  ],
  dateField: "createdAt",
  groupTitle: "Notification age",
  group: (row, filters) => ageBand(daysBetween(row.createdAt, filters.asOf)),
  include: row => row.read === false,
  metrics: [
    count(
      "records",
      "Notifications"
    ),
    count(
      "unread",
      "Unread",
      row => row.read === false
    ),
    count(
      "stale",
      "Unread 7+ days",
      (row, filters) => row.read === false && daysBetween(row.createdAt, filters.asOf) >= 7
    ),
  ]
});
