import { count, sum, average, percent, unique, median, validateReport } from "../engine.js";
import { label, status, email, validId, monthKey, ageBand, daysBetween, nonnegative, isRequestOpen, isDonationOpen, isTaskOpen, isTaskAssigned, isReceived, moneyCents, taskHours, elapsedHours, durationBand, campaignWindow, scheduleBand, text } from "../values.js";

export default validateReport({
  id: "notificationMonth",
  title: "Notification volume by month",
  description: "Compare notification creation cohorts.",
  source: "notifications",
  roles: [
    "NGO",
  ],
  dateField: "createdAt",
  groupTitle: "Creation month",
  group: row => monthKey(row.createdAt),
  include: null,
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
      "read",
      "Read",
      row => row.read === true
    ),
    count(
      "stale",
      "Unread 7+ days",
      (row, filters) => row.read === false && daysBetween(row.createdAt, filters.asOf) >= 7
    ),
  ]
});
