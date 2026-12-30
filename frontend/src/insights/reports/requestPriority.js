import { count, sum, average, percent, unique, median, validateReport } from "../engine.js";
import { label, status, email, validId, monthKey, ageBand, daysBetween, nonnegative, isRequestOpen, isDonationOpen, isTaskOpen, isTaskAssigned, isReceived, moneyCents, taskHours, elapsedHours, durationBand, campaignWindow, scheduleBand, text } from "../values.js";

export default validateReport({
  id: "requestPriority",
  title: "Request priority mix",
  description: "Track the priority mix and long-open cases without changing priorities.",
  source: "requests",
  roles: [
    "USER",
    "NGO",
    "ADMIN",
  ],
  dateField: "createdAt",
  groupTitle: "Priority",
  group: row => status(row.priority),
  include: null,
  metrics: [
    count(
      "records",
      "Requests"
    ),
    count(
      "pending",
      "Pending review",
      row => status(row.status) === 'PENDING'
    ),
    count(
      "approved",
      "Approved",
      row => status(row.status) === 'APPROVED'
    ),
    count(
      "completed",
      "Completed",
      row => status(row.status) === 'COMPLETED'
    ),
    count(
      "old",
      "Open 7+ days",
      (row, filters) => isRequestOpen(row) && daysBetween(row.createdAt, filters.asOf) >= 7
    ),
  ]
});
