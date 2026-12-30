import { count, sum, average, percent, unique, median, validateReport } from "../engine.js";
import { label, status, email, validId, monthKey, ageBand, daysBetween, nonnegative, isRequestOpen, isDonationOpen, isTaskOpen, isTaskAssigned, isReceived, moneyCents, taskHours, elapsedHours, durationBand, campaignWindow, scheduleBand, text } from "../values.js";

export default validateReport({
  id: "requestLifecycle",
  title: "Request lifecycle",
  description: "Review the current lifecycle distribution for visible help requests.",
  source: "requests",
  roles: [
    "USER",
    "NGO",
    "ADMIN",
  ],
  dateField: "createdAt",
  groupTitle: "Status",
  group: row => status(row.status),
  include: null,
  metrics: [
    count(
      "records",
      "Requests"
    ),
    count(
      "open",
      "Open requests",
      isRequestOpen
    ),
    count(
      "completed",
      "Completed",
      row => status(row.status) === 'COMPLETED'
    ),
    count(
      "rejected",
      "Rejected",
      row => status(row.status) === 'REJECTED'
    ),
    percent(
      "completion",
      "Completion rate (%)",
      row => status(row.status) === 'COMPLETED'
    ),
  ]
});
