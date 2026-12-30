import { count, sum, average, percent, unique, median, validateReport } from "../engine.js";
import { label, status, email, validId, monthKey, ageBand, daysBetween, nonnegative, isRequestOpen, isDonationOpen, isTaskOpen, isTaskAssigned, isReceived, moneyCents, taskHours, elapsedHours, durationBand, campaignWindow, scheduleBand, text } from "../values.js";

export default validateReport({
  id: "notificationRead",
  title: "Notification read state",
  description: "Check current notification backlog and read rate.",
  source: "notifications",
  roles: [
    "NGO",
  ],
  dateField: "createdAt",
  groupTitle: "Read state",
  group: row => row.read === true ? 'Read' : row.read === false ? 'Unread' : 'Unknown',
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
    percent(
      "readRate",
      "Read rate (%)",
      row => row.read === true
    ),
  ]
});
